package com.martin.fitness.data.catalog

import android.content.Context
import com.martin.fitness.domain.CatalogExercise
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.SmartSwapRanker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Singleton

/**
 * Lazy, Dispatchers.IO-backed offline exercise catalog repository backed by
 * `assets/exercises_catalog.json` (RepDB Free entries + minimal split-parity entries).
 *
 * Guarantees zero main-thread disk I/O or Regex indexing during cold start,
 * rethrows coroutine cancellation cleanly, and indexes canonical names before aliases.
 */
@Singleton
class ExerciseCatalogRepository(
    private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val loadMutex = Mutex()

    private val _catalogFlow = MutableStateFlow<List<CatalogExercise>>(emptyList())
    val catalogFlow: StateFlow<List<CatalogExercise>> = _catalogFlow.asStateFlow()

    @Volatile
    private var loaded: Boolean = false

    @Volatile
    private var byIdMap: Map<String, CatalogExercise> = emptyMap()

    @Volatile
    private var byNormalizedKeyMap: Map<String, CatalogExercise> = emptyMap()

    suspend fun ensureLoaded(): List<CatalogExercise> {
        if (loaded) return _catalogFlow.value
        return loadMutex.withLock {
            if (loaded) return@withLock _catalogFlow.value
            val result = withContext(Dispatchers.IO) {
                val parsed = try {
                    context.assets.open(ASSET_FILENAME).bufferedReader().use { reader ->
                        json.decodeFromString<List<CatalogExercise>>(reader.readText())
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
                if (parsed.isEmpty()) return@withContext null

                val idMap = HashMap<String, CatalogExercise>(parsed.size)
                val normMap = HashMap<String, CatalogExercise>(parsed.size * 2)

                // Pass 1: warm search fields & index canonical ids and names first (never shadowed by aliases)
                parsed.forEach { entry ->
                    idMap[entry.id] = entry
                    normMap.putIfAbsent(entry.normalizedId, entry)
                    normMap.putIfAbsent(entry.normalizedName, entry)
                    // Pre-warm search haystack & token set on IO thread so UI keystrokes do zero Regex work
                    entry.searchHaystack
                    entry.nameAndAliasTokens
                }
                // Pass 2: index aliases only when no canonical name already claimed the normalized key
                parsed.forEach { entry ->
                    entry.normalizedAliases.forEach { norm ->
                        if (norm.isNotEmpty()) {
                            normMap.putIfAbsent(norm, entry)
                        }
                    }
                }
                Triple(parsed, idMap, normMap)
            }
            if (result != null) {
                val (parsed, idMap, normMap) = result
                byIdMap = idMap
                byNormalizedKeyMap = normMap
                _catalogFlow.value = parsed
                loaded = true
                parsed
            } else {
                emptyList()
            }
        }
    }

    fun observeCatalog(): Flow<List<CatalogExercise>> = catalogFlow

    fun findById(id: String): CatalogExercise? = byIdMap[id]

    fun resolveCached(name: String, fallbackMuscle: MuscleGroup? = null): CatalogExercise? {
        if (name.isBlank()) return null
        val norm = SmartSwapRanker.normalize(name)
        byNormalizedKeyMap[norm]?.let { return it }
        val list = _catalogFlow.value
        if (list.isEmpty()) return null
        return SmartSwapRanker.resolveExercise(name, fallbackMuscle, list)
    }

    companion object {
        const val ASSET_FILENAME = "exercises_catalog.json"
    }
}
