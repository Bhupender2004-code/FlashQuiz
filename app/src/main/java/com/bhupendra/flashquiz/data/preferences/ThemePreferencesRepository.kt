package com.bhupendra.flashquiz.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class AppThemeMode {
    LIGHT,
    DARK,
    SYSTEM;

    companion object {
        fun fromStoredValue(raw: String?): AppThemeMode {
            return entries.firstOrNull { it.name == raw } ?: SYSTEM
        }
    }
}

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "flashquiz_settings"
)

class ThemePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.settingsDataStore)

    val themeModeFlow: Flow<AppThemeMode> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            AppThemeMode.fromStoredValue(preferences[KEY_THEME_MODE])
        }

    suspend fun setThemeMode(mode: AppThemeMode): Result<Unit> {
        return try {
            dataStore.edit { preferences ->
                preferences[KEY_THEME_MODE] = mode.name
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        internal val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")
    }
}
