package com.martin.fitness.ui.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "martin_theme_preferences"
)

@Serializable
enum class UiStyle(
    val displayName: String,
    val subtitle: String
) {
    COLOR_OS_FLUID(
        displayName = "ColorOS Fluid",
        subtitle = "Living Flow: 26dp Liquid Acrylic, glass island, elastic glow"
    ),
    MATERIAL_YOU(
        displayName = "Material You",
        subtitle = "Dynamic wallpaper palette, 16dp tonal cards"
    ),
    STEALTH_GYM(
        displayName = "Stealth Gym",
        subtitle = "Obsidian & emerald, 12dp sharp gym focus"
    )
}

@Serializable
enum class DarkMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

@Serializable
data class ThemeSettings(
    val uiStyle: UiStyle = UiStyle.COLOR_OS_FLUID,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val keepScreenAwake: Boolean = false
)

class ThemePreferences(private val context: Context) {

    private object Keys {
        val UI_STYLE = stringPreferencesKey("ui_style")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
    }

    val themeSettingsFlow: Flow<ThemeSettings> = context.themeDataStore.data.map { prefs ->
        val uiStyle = prefs[Keys.UI_STYLE]?.let { raw ->
            runCatching { UiStyle.valueOf(raw) }.getOrNull()
        } ?: UiStyle.COLOR_OS_FLUID

        val darkMode = prefs[Keys.DARK_MODE]?.let { raw ->
            runCatching { DarkMode.valueOf(raw) }.getOrNull()
        } ?: DarkMode.SYSTEM

        val amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false
        val keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: false

        ThemeSettings(
            uiStyle = uiStyle,
            darkMode = darkMode,
            amoledBlack = amoledBlack,
            keepScreenAwake = keepScreenAwake
        )
    }

    suspend fun setUiStyle(uiStyle: UiStyle) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.UI_STYLE] = uiStyle.name
        }
    }

    suspend fun setDarkMode(darkMode: DarkMode) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = darkMode.name
        }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.AMOLED_BLACK] = enabled
        }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_AWAKE] = enabled
        }
    }

    suspend fun applySettings(settings: ThemeSettings) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.UI_STYLE] = settings.uiStyle.name
            prefs[Keys.DARK_MODE] = settings.darkMode.name
            prefs[Keys.AMOLED_BLACK] = settings.amoledBlack
            prefs[Keys.KEEP_SCREEN_AWAKE] = settings.keepScreenAwake
        }
    }
}
