package com.bhupendra.flashquiz

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bhupendra.flashquiz.data.FlashcardRepository
import com.bhupendra.flashquiz.data.SeedStateStore
import com.bhupendra.flashquiz.data.local.FlashcardDatabase
import com.bhupendra.flashquiz.data.preferences.AppThemeMode
import com.bhupendra.flashquiz.data.preferences.ThemePreferencesRepository
import com.bhupendra.flashquiz.ui.FlashcardQuizApp
import com.bhupendra.flashquiz.ui.FlashcardViewModel
import com.bhupendra.flashquiz.ui.SettingsViewModel
import com.bhupendra.flashquiz.ui.theme.FlashcardQuizTheme
import com.bhupendra.flashquiz.ui.util.ExternalLinkLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FlashcardResponsiveUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var database: FlashcardDatabase
    private lateinit var viewModel: FlashcardViewModel
    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var dsScope: CoroutineScope

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, FlashcardDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = FlashcardRepository(
            dao = database.flashcardDao(),
            seedStore = object : SeedStateStore {
                override var hasSeededSamples: Boolean = false
            }
        )
        viewModel = FlashcardViewModel(repository)

        dsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dsScope,
            produceFile = { File(tempFolder.newFolder(), "ui_settings.preferences_pb") }
        )
        settingsViewModel = SettingsViewModel(ThemePreferencesRepository(dataStore))
    }

    @After
    fun tearDown() {
        database.close()
        dsScope.cancel()
    }

    @Test
    fun compactPhone_usesBottomNavAndBottomSheetEditor_andFlipDoesNotComplete() {
        composeRule.setContent {
            val mode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val dark = when (mode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            FlashcardQuizTheme(darkTheme = dark) {
                Box(modifier = Modifier.size(width = 390.dp, height = 844.dp)) {
                    FlashcardQuizApp(
                        viewModel = viewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("bottom_navigation_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("side_navigation_rail").assertDoesNotExist()
        composeRule.onNodeWithTag("total_count_card").assertIsDisplayed()

        // Open editor on compact phone -> renders as bottom sheet
        composeRule.onNodeWithTag("dashboard_add_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flashcard_editor_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_cancel_button").performClick()
        composeRule.waitForIdle()

        // Go to Learn screen, flip card, ensure completion stays false until explicit toggle
        composeRule.onNodeWithTag("nav_learn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("show_answer_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_completed_chip").assertTextContains("Mark Completed")

        composeRule.onNodeWithTag("toggle_completed_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_completed_chip").assertTextContains("Completed")

        // Verify Progress, Manage, and Settings screens render cleanly
        composeRule.onNodeWithTag("nav_progress").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("progress_overall_card").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_manage").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_input").performTextInput("HTML")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manage_card_count").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_appearance_card").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_segmented_row").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_switchesThemeModesAndDisplaysDeveloperAndAboutInfo() {
        composeRule.setContent {
            val mode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val dark = when (mode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            FlashcardQuizTheme(darkTheme = dark) {
                Box(modifier = Modifier.size(width = 412.dp, height = 892.dp)) {
                    FlashcardQuizApp(
                        viewModel = viewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("theme_option_dark").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_active_theme_badge").assertTextContains("Dark Mode", substring = true)

        composeRule.onNodeWithTag("theme_option_light").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_active_theme_badge").assertTextContains("Light Mode", substring = true)

        composeRule.onNodeWithTag("theme_option_system").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_active_theme_badge").assertTextContains("System Default", substring = true)

        composeRule.onNodeWithText("Bhupender Singh").assertIsDisplayed()
        composeRule.onNodeWithText(BuildConfig.VERSION_NAME).assertIsDisplayed()
        composeRule.onNodeWithText("Copyright 2026 Bhupender Singh (MIT License)").assertIsDisplayed()
    }

    @Test
    fun tabletViewport_usesNavigationRailAndCenteredModalDialog_andSettingsWorks() {
        composeRule.setContent {
            FlashcardQuizTheme {
                Box(modifier = Modifier.size(width = 960.dp, height = 640.dp)) {
                    FlashcardQuizApp(
                        viewModel = viewModel,
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("side_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_navigation_bar").assertDoesNotExist()

        composeRule.onNodeWithTag("dashboard_add_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flashcard_editor_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Add New Flashcard").assertIsDisplayed()
        composeRule.onNodeWithTag("editor_cancel_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()
    }

    @Test
    fun landscapeLargeFont_keepsControlsAccessible() {
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.4f)
            ) {
                FlashcardQuizTheme {
                    Box(modifier = Modifier.size(width = 760.dp, height = 380.dp)) {
                        FlashcardQuizApp(
                            viewModel = viewModel,
                            settingsViewModel = settingsViewModel
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("side_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_learn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("study_flashcard").assertIsDisplayed()
        composeRule.onNodeWithTag("show_answer_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_segmented_row").assertIsDisplayed()
    }

    @Test
    fun externalLinkLauncher_buildsActionViewIntentAndHandlesMissingBrowser() {
        val url = "https://github.com/Bhupender2004-code/FlashQuiz"
        val intent = ExternalLinkLauncher.createBrowserViewIntent(url)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(url, intent.dataString)

        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val noBrowserContext = object : ContextWrapper(baseContext) {
            override fun startActivity(intent: Intent?) {
                throw ActivityNotFoundException("No browser installed")
            }
        }

        var fallbackCalled = false
        val launched = ExternalLinkLauncher.openUrl(
            context = noBrowserContext,
            url = url,
            onNoBrowserAvailable = { fallbackCalled = true }
        )
        assertFalse(launched)
        assertTrue(fallbackCalled)
    }
}
