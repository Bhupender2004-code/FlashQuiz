package com.bhupendra.flashquiz

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bhupendra.flashquiz.data.FlashcardRepository
import com.bhupendra.flashquiz.data.SeedStateStore
import com.bhupendra.flashquiz.data.local.FlashcardDatabase
import com.bhupendra.flashquiz.ui.FlashcardQuizApp
import com.bhupendra.flashquiz.ui.FlashcardViewModel
import com.bhupendra.flashquiz.ui.theme.FlashcardQuizTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlashcardResponsiveUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: FlashcardDatabase
    private lateinit var viewModel: FlashcardViewModel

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
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun compactPhone_usesBottomNavAndBottomSheetEditor_andFlipDoesNotComplete() {
        composeRule.setContent {
            FlashcardQuizTheme {
                Box(modifier = Modifier.size(width = 390.dp, height = 844.dp)) {
                    FlashcardQuizApp(viewModel = viewModel)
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

        // Verify Progress and Manage screens render cleanly
        composeRule.onNodeWithTag("nav_progress").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("progress_overall_card").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_manage").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_input").performTextInput("HTML")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manage_card_count").assertIsDisplayed()
    }

    @Test
    fun tabletViewport_usesNavigationRailAndCenteredModalDialog() {
        composeRule.setContent {
            FlashcardQuizTheme {
                Box(modifier = Modifier.size(width = 960.dp, height = 640.dp)) {
                    FlashcardQuizApp(viewModel = viewModel)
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
                        FlashcardQuizApp(viewModel = viewModel)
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
    }
}
