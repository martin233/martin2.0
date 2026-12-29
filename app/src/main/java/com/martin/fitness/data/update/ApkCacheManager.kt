package com.martin.fitness.data.update

import java.io.File

/**
 * Pure JVM helper managing version-keyed APK caching, reuse, and cleanup inside cacheDir/updates/.
 */
object ApkCacheManager {

    private const val FILE_PREFIX = "martin2-update-"
    private const val APK_EXT = ".apk"
    private const val PART_EXT = ".part"

    fun sanitizeTag(tagName: String): String {
        val cleaned = tagName.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
        return cleaned.ifEmpty { "latest" }
    }

    fun apkFileForTag(updatesDir: File, tagName: String): File =
        File(updatesDir, "$FILE_PREFIX${sanitizeTag(tagName)}$APK_EXT")

    fun partFileForTag(updatesDir: File, tagName: String): File =
        File(updatesDir, "$FILE_PREFIX${sanitizeTag(tagName)}$APK_EXT$PART_EXT")

    /**
     * Returns an already-downloaded APK for [tagName] if it exists, is non-empty,
     * and matches [expectedSizeBytes] (when positive).
     */
    fun findReusableCachedApk(
        updatesDir: File,
        tagName: String,
        expectedSizeBytes: Long
    ): File? {
        if (!updatesDir.exists() || !updatesDir.isDirectory) return null
        val candidate = apkFileForTag(updatesDir, tagName)
        if (!candidate.exists() || !candidate.isFile) return null
        val size = candidate.length()
        if (size <= 0L) return null
        if (expectedSizeBytes > 0L && size != expectedSizeBytes) return null
        return candidate
    }

    /**
     * Deletes stale cached APK and partial-download files in [updatesDir],
     * optionally preserving [keepFileName] (for example, the active verified APK).
     * Pass [keepFileName] = null on STATUS_SUCCESS or MY_PACKAGE_REPLACED to wipe all cached APKs.
     */
    fun cleanupStaleApks(updatesDir: File, keepFileName: String? = null): Int {
        if (!updatesDir.exists() || !updatesDir.isDirectory) return 0
        var deleted = 0
        updatesDir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val isManaged = file.name.endsWith(APK_EXT, ignoreCase = true) ||
                file.name.endsWith(PART_EXT, ignoreCase = true)
            if (!isManaged) return@forEach
            if (keepFileName != null && file.name == keepFileName) return@forEach
            if (runCatching { file.delete() }.getOrDefault(false)) {
                deleted++
            }
        }
        return deleted
    }
}
