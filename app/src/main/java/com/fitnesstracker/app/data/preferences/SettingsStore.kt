package com.fitnesstracker.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.fitnesstracker.app.domain.model.AppTab
import com.fitnesstracker.app.domain.model.ThemeMode
import com.fitnesstracker.app.domain.model.UnitSystem
import com.fitnesstracker.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val settings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserSettings(
                startTab = AppTab.fromRouteKey(prefs[KEY_START_TAB]),
                themeMode = ThemeMode.fromName(prefs[KEY_THEME_MODE]),
                unitSystem = UnitSystem.fromName(prefs[KEY_UNIT_SYSTEM]),
                defaultRestSeconds = (prefs[KEY_DEFAULT_REST_SECONDS] ?: UserSettings.DEFAULT_REST_SECONDS)
                    .coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS)
            )
        }

    suspend fun setStartTab(tab: AppTab) {
        dataStore.edit { prefs ->
            prefs[KEY_START_TAB] = tab.routeKey
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        dataStore.edit { prefs ->
            prefs[KEY_UNIT_SYSTEM] = unitSystem.name
        }
    }

    suspend fun setDefaultRestSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS)
        dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_REST_SECONDS] = clamped
        }
    }

    companion object {
        const val MIN_REST_SECONDS = 15
        const val MAX_REST_SECONDS = 600

        private val KEY_START_TAB = stringPreferencesKey("start_tab")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_UNIT_SYSTEM = stringPreferencesKey("unit_system")
        private val KEY_DEFAULT_REST_SECONDS = intPreferencesKey("default_rest_seconds")
    }
}
