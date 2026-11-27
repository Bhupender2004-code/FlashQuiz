package com.bhupendra.flashquiz

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.bhupendra.flashquiz.data.preferences.AppThemeMode
import com.bhupendra.flashquiz.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ThemePreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createDataStore(file: File, scope: CoroutineScope): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file }
        )
    }

    @Test
    fun themeModeFlow_defaultsToSystemWhenUnset() = runTest {
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val file = File(tempFolder.newFolder(), "settings_default.preferences_pb")
            val repository = ThemePreferencesRepository(createDataStore(file, dsScope))

            assertEquals(AppThemeMode.SYSTEM, repository.themeModeFlow.first())
        } finally {
            dsScope.cancel()
        }
    }

    @Test
    fun setThemeMode_updatesFlowAndPersistsAcrossNewRepositoryInstance() = runTest {
        val file = File(tempFolder.newFolder(), "settings_persist.preferences_pb")

        // First app session writes DARK
        val session1Scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val repo1 = ThemePreferencesRepository(createDataStore(file, session1Scope))
            val saveDark = repo1.setThemeMode(AppThemeMode.DARK)
            assertTrue(saveDark.isSuccess)
            assertEquals(AppThemeMode.DARK, repo1.themeModeFlow.first())
        } finally {
            session1Scope.cancel()
        }

        // Wait briefly for DataStore scope cancellation before opening a second instance on the same file
        val session2Scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val repo2 = ThemePreferencesRepository(createDataStore(file, session2Scope))
            assertEquals(AppThemeMode.DARK, repo2.themeModeFlow.first())

            val saveLight = repo2.setThemeMode(AppThemeMode.LIGHT)
            assertTrue(saveLight.isSuccess)
            assertEquals(AppThemeMode.LIGHT, repo2.themeModeFlow.first())
        } finally {
            session2Scope.cancel()
        }
    }

    @Test
    fun themeModeFlow_fallsBackToSystemOnUnknownStoredValue() = runTest {
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val file = File(tempFolder.newFolder(), "settings_unknown.preferences_pb")
            val dataStore = createDataStore(file, dsScope)
            dataStore.edit { prefs ->
                prefs[stringPreferencesKey("app_theme_mode")] = "INVALID_THEME"
            }

            val repository = ThemePreferencesRepository(dataStore)
            assertEquals(AppThemeMode.SYSTEM, repository.themeModeFlow.first())
        } finally {
            dsScope.cancel()
        }
    }
}
