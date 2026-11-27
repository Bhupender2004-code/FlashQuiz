package com.bhupendra.flashquiz

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.bhupendra.flashquiz.data.preferences.AppThemeMode
import com.bhupendra.flashquiz.data.preferences.ThemePreferencesRepository
import com.bhupendra.flashquiz.ui.SettingsViewModel
import com.bhupendra.flashquiz.ui.SnackbarEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun selectThemeMode_switchesBetweenLightDarkAndSystemImmediately() = runTest {
        val file = File(tempFolder.newFolder(), "vm_theme.preferences_pb")
        val dsScope = CoroutineScope(SupervisorJob() + mainDispatcherRule.dispatcher)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = dsScope,
                produceFile = { file }
            )
            val repository = ThemePreferencesRepository(dataStore)
            val viewModel = SettingsViewModel(repository)
            advanceUntilIdle()

            assertEquals(AppThemeMode.SYSTEM, viewModel.themeMode.value)

            viewModel.selectThemeMode(AppThemeMode.DARK)
            advanceUntilIdle()
            assertEquals(AppThemeMode.DARK, viewModel.themeMode.value)
            assertEquals(AppThemeMode.DARK, repository.themeModeFlow.first())

            viewModel.selectThemeMode(AppThemeMode.LIGHT)
            advanceUntilIdle()
            assertEquals(AppThemeMode.LIGHT, viewModel.themeMode.value)
            assertEquals(AppThemeMode.LIGHT, repository.themeModeFlow.first())

            viewModel.selectThemeMode(AppThemeMode.SYSTEM)
            advanceUntilIdle()
            assertEquals(AppThemeMode.SYSTEM, viewModel.themeMode.value)
        } finally {
            dsScope.cancel()
        }
    }

    @Test
    fun selectThemeMode_whenStorageFails_emitsErrorSnackbar() = runTest {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = MutableStateFlow(
                androidx.datastore.preferences.core.emptyPreferences()
            )

            override suspend fun updateData(
                transform: suspend (t: Preferences) -> Preferences
            ): Preferences {
                throw IOException("Disk full")
            }
        }
        val repository = ThemePreferencesRepository(failingDataStore)
        val viewModel = SettingsViewModel(repository)
        val events = mutableListOf<SnackbarEvent>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.snackbarEvents.collect { events.add(it) }
        }

        viewModel.selectThemeMode(AppThemeMode.DARK)
        advanceUntilIdle()

        assertEquals(R.string.error_theme_save_failed, events.single().messageResId)
        assertTrue(events.single().isError)
        job.cancel()
    }

    @Test
    fun onBrowserLaunchFailed_emitsNoBrowserSnackbarEvent() = runTest {
        val file = File(tempFolder.newFolder(), "vm_browser.preferences_pb")
        val dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = dsScope,
                produceFile = { file }
            )
            val viewModel = SettingsViewModel(ThemePreferencesRepository(dataStore))
            val events = mutableListOf<SnackbarEvent>()
            val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.snackbarEvents.collect { events.add(it) }
            }

            viewModel.onBrowserLaunchFailed()
            advanceUntilIdle()

            assertEquals(R.string.error_no_browser_available, events.single().messageResId)
            assertTrue(events.single().isError)
            job.cancel()
        } finally {
            dsScope.cancel()
        }
    }
}
