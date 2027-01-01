package com.martin.fitness.ui.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.martin.fitness.widget.MartinWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_theme_preferences"
)

@Serializable
enum class DarkMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

@Serializable
data class ThemeSettings(
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val keepScreenAwake: Boolean = false
)

class ThemePreferences(private val context: Context) {

    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
    }

    val themeSettingsFlow: Flow<ThemeSettings> = context.themeDataStore.data.map { prefs ->
        // Any legacy "ui_style" key ("MATERIAL_YOU" / "STEALTH_GYM") is safely ignored.
        parseThemeSettings(
            darkModeRaw = prefs[Keys.DARK_MODE],
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: false
        )
    }

    suspend fun setDarkMode(darkMode: DarkMode) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = darkMode.name
        }
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.AMOLED_BLACK] = enabled
        }
        MartinWidgetUpdater.refresh(context)
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_AWAKE] = enabled
        }
    }

    suspend fun applySettings(settings: ThemeSettings) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = settings.darkMode.name
            prefs[Keys.AMOLED_BLACK] = settings.amoledBlack
            prefs[Keys.KEEP_SCREEN_AWAKE] = settings.keepScreenAwake
        }
        MartinWidgetUpdater.refresh(context)
    }

    companion object {
        /**
         * Safely parses persisted theme fields; any legacy/unknown `ui_style` or invalid
         * `dark_mode` string falls back to [DarkMode.SYSTEM] without throwing.
         */
        fun parseThemeSettings(
            darkModeRaw: String?,
            amoledBlack: Boolean = false,
            keepScreenAwake: Boolean = false,
            @Suppress("UNUSED_PARAMETER") legacyUiStyleRaw: String? = null
        ): ThemeSettings {
            val darkMode = darkModeRaw?.let { raw ->
                runCatching { DarkMode.valueOf(raw) }.getOrNull()
            } ?: DarkMode.SYSTEM
            return ThemeSettings(
                darkMode = darkMode,
                amoledBlack = amoledBlack,
                keepScreenAwake = keepScreenAwake
            )
        }
    }
}
