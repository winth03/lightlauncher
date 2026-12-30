package com.lightlauncher.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_settings")

class SettingsRepository(private val context: Context) {

    private val gson = Gson()

    private object Keys {
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val SHORTCUT_COLUMNS = androidx.datastore.preferences.core.intPreferencesKey("shortcut_columns")
        val SHORTCUT_ROWS = androidx.datastore.preferences.core.intPreferencesKey("shortcut_rows")
        val HOME_WIDGETS_JSON = stringPreferencesKey("home_widgets_json")
        val SHORTCUTS_JSON = stringPreferencesKey("shortcuts_json")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val RADIO_PACKAGE = stringPreferencesKey("radio_package")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

        // Legacy keys kept only for one-way migration
        val LEGACY_WIDGET_LAYOUT_JSON = stringPreferencesKey("widget_layout_json")
        val LEGACY_SHOW_CLOCK = booleanPreferencesKey("show_clock")
        val LEGACY_SHOW_NOW_PLAYING = booleanPreferencesKey("show_now_playing")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> readSettings(prefs) }

    private fun readSettings(prefs: Preferences): AppSettings {
        val defaults = AppSettings()

        val shortcuts = prefs[Keys.SHORTCUTS_JSON]?.let { json ->
            runCatching {
                gson.fromJson<List<ShortcutConfig>>(
                    json,
                    object : TypeToken<List<ShortcutConfig>>() {}.type
                )
            }.getOrNull()
        }?.let(::normalizedShortcuts) ?: defaults.shortcuts

        val widgets = readWidgets(prefs) ?: defaults.homeWidgets

        return AppSettings(
            shortcutColumns = prefs[Keys.SHORTCUT_COLUMNS] ?: 0,
            shortcutRows = prefs[Keys.SHORTCUT_ROWS] ?: 0,
            clockStyle = prefs[Keys.CLOCK_STYLE]?.let { value ->
                runCatching { ClockStyle.valueOf(value) }.getOrNull()
            } ?: defaults.clockStyle,
            homeWidgets = widgets,
            shortcuts = shortcuts,
            wallpaperPreset = prefs[Keys.WALLPAPER_PRESET] ?: defaults.wallpaperPreset,
            wallpaperUri = prefs[Keys.WALLPAPER_URI] ?: defaults.wallpaperUri,
            radioPackage = prefs[Keys.RADIO_PACKAGE] ?: defaults.radioPackage,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: defaults.onboardingCompleted
        )
    }

    private fun readWidgets(prefs: Preferences): List<HomeWidget>? {
        prefs[Keys.HOME_WIDGETS_JSON]?.let { json ->
            return decodeHomeWidgets(json)
        }

        // First run with the new layout format: migrate the old 3×2 pages once.
        val legacyJson = prefs[Keys.LEGACY_WIDGET_LAYOUT_JSON] ?: return null
        val legacy = runCatching {
            gson.fromJson<List<LegacyWidgetConfig>>(
                legacyJson,
                object : TypeToken<List<LegacyWidgetConfig>>() {}.type
            )
        }.getOrNull() ?: return emptyList()

        return migrateLegacyLayout(
            legacy = legacy,
            showClock = prefs[Keys.LEGACY_SHOW_CLOCK] ?: true,
            showNowPlaying = prefs[Keys.LEGACY_SHOW_NOW_PLAYING] ?: true
        )
    }

    /**
     * Atomic read-modify-write. DataStore serializes edit blocks, so concurrent
     * updates can't overwrite each other (unlike transforming a stale snapshot).
     */
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs -> writeSettings(prefs, transform(readSettings(prefs))) }
    }

    private fun writeSettings(prefs: MutablePreferences, s: AppSettings) {
        prefs[Keys.CLOCK_STYLE] = s.clockStyle.name
        prefs[Keys.SHORTCUT_COLUMNS] = s.shortcutColumns
        prefs[Keys.SHORTCUT_ROWS] = s.shortcutRows
        prefs[Keys.HOME_WIDGETS_JSON] = gson.toJson(s.homeWidgets)
        prefs[Keys.SHORTCUTS_JSON] = gson.toJson(normalizedShortcuts(s.shortcuts))
        prefs[Keys.WALLPAPER_PRESET] = s.wallpaperPreset
        prefs[Keys.WALLPAPER_URI] = s.wallpaperUri
        prefs[Keys.RADIO_PACKAGE] = s.radioPackage
        prefs[Keys.ONBOARDING_COMPLETED] = s.onboardingCompleted
    }

    suspend fun resetToDefaults() {
        context.dataStore.edit { it.clear() }
    }
}
