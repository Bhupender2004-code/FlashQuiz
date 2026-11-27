package com.bhupendra.flashquiz

import com.bhupendra.flashquiz.data.FlashcardRepository
import com.bhupendra.flashquiz.data.SampleFlashcards
import com.bhupendra.flashquiz.data.SeedStateStore
import com.bhupendra.flashquiz.ui.AppTab
import com.bhupendra.flashquiz.ui.FlashcardViewModel
import com.bhupendra.flashquiz.ui.SnackbarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class FlashcardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class InMemorySeedStore(
        override var hasSeededSamples: Boolean = false
    ) : SeedStateStore

    private fun createSubject(
        preSeeded: Boolean = false
    ): Triple<FlashcardViewModel, FakeFlashcardDao, FlashcardRepository> {
        val dao = FakeFlashcardDao()
        var now = 5_000_000L
        val repository = FlashcardRepository(
            dao = dao,
            seedStore = InMemorySeedStore(hasSeededSamples = preSeeded),
            ioDispatcher = mainDispatcherRule.dispatcher,
            clock = {
                now += 1_000L
                now
            }
        )
        val viewModel = FlashcardViewModel(repository)
        return Triple(viewModel, dao, repository)
    }

    @Test
    fun initialLoad_populatesStarterSampleFlashcards() = runTest {
        val (viewModel, _, _) = createSubject()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isLoaded)
        assertNull(state.loadError)
        assertEquals(SampleFlashcards.defaults.size, state.totalCount)
        assertEquals(0, state.completedCount)
        assertEquals(4, state.recentCards.size)
        collectJob.cancel()
    }

    @Test
    fun toggleCardFlip_neverMarksCardCompleted_untilUserExplicitlyTogglesCompleted() = runTest {
        val (viewModel, _, _) = createSubject()
        val events = mutableListOf<SnackbarEvent>()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.snackbarEvents.collect { events.add(it) }
        }
        advanceUntilIdle()

        viewModel.startLearning()
        assertFalse(viewModel.uiState.value.isCardFlipped)
        assertEquals(0, viewModel.uiState.value.completedCount)

        // Flip to answer and back to question
        viewModel.toggleCardFlip()
        assertTrue(viewModel.uiState.value.isCardFlipped)
        assertFalse(viewModel.uiState.value.currentStudyCard!!.completed)
        assertEquals(0, viewModel.uiState.value.completedCount)

        viewModel.toggleCardFlip()
        assertFalse(viewModel.uiState.value.isCardFlipped)
        assertEquals(0, viewModel.uiState.value.completedCount)

        // Explicit completion action updates completion & emits feedback
        viewModel.toggleCurrentCardCompleted()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.currentStudyCard!!.completed)
        assertEquals(1, viewModel.uiState.value.completedCount)
        assertEquals(R.string.msg_card_marked_completed, events.last().messageResId)

        // Explicit uncomplete action
        viewModel.toggleCurrentCardCompleted()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.currentStudyCard!!.completed)
        assertEquals(0, viewModel.uiState.value.completedCount)
        assertEquals(R.string.msg_card_marked_uncompleted, events.last().messageResId)

        stateJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun manageSearch_matchesQuestionAnswerAndCategory_andClearFiltersResetsBoth() = runTest {
        val (viewModel, _, _) = createSubject()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        // Match by answer content
        viewModel.updateSearchQuery("HyperText Markup Language")
        assertEquals(1, viewModel.uiState.value.filteredManageCards.size)

        // Match by category name
        viewModel.updateSearchQuery("Computer Science")
        assertEquals(1, viewModel.uiState.value.filteredManageCards.size)
        assertEquals("Computer Science", viewModel.uiState.value.filteredManageCards.single().category)

        // Filter chip + search combination
        viewModel.setManageCategory("Android")
        assertTrue(viewModel.uiState.value.filteredManageCards.isEmpty())

        viewModel.clearManageFilters()
        assertEquals("", viewModel.uiState.value.searchQuery)
        assertEquals(FlashcardViewModel.ALL_CATEGORIES, viewModel.uiState.value.manageCategory)
        assertEquals(SampleFlashcards.defaults.size, viewModel.uiState.value.filteredManageCards.size)

        stateJob.cancel()
    }

    @Test
    fun saveEditorCard_addsEditsAndPreventsDoubleSubmit() = runTest {
        val (viewModel, dao, _) = createSubject()
        val events = mutableListOf<SnackbarEvent>()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.snackbarEvents.collect { events.add(it) }
        }
        advanceUntilIdle()

        val initialCount = viewModel.uiState.value.totalCount
        dao.delayBeforeInsertMs = 500L

        viewModel.openAddEditor()
        viewModel.updateEditorQuestion("What is Coroutines Flow?")
        viewModel.updateEditorAnswer("A cold asynchronous data stream")
        viewModel.updateEditorCategory("Android")

        // Rapid double click while save is in flight
        viewModel.saveEditorCard()
        viewModel.saveEditorCard()
        runCurrent()
        assertTrue(viewModel.uiState.value.editorState?.isSaving == true)

        advanceTimeBy(600L)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.editorState)
        assertEquals(initialCount + 1, viewModel.uiState.value.totalCount)
        assertEquals(R.string.msg_card_added, events.last().messageResId)

        // Edit newly created card
        val addedCard = viewModel.uiState.value.allCards.first { it.question == "What is Coroutines Flow?" }
        viewModel.openEditEditor(addedCard)
        viewModel.updateEditorAnswer("An asynchronous stream built on Kotlin Coroutines")
        viewModel.saveEditorCard()
        advanceUntilIdle()

        val updated = viewModel.uiState.value.allCards.first { it.id == addedCard.id }
        assertEquals("An asynchronous stream built on Kotlin Coroutines", updated.answer)
        assertEquals(R.string.msg_card_updated, events.last().messageResId)

        stateJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun saveEditorCard_whenCardDeletedBeforeEditSave_closesEditorAndEmitsNotFoundSnackbar() = runTest {
        val (viewModel, dao, _) = createSubject()
        val events = mutableListOf<SnackbarEvent>()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.snackbarEvents.collect { events.add(it) }
        }
        advanceUntilIdle()

        val target = viewModel.uiState.value.allCards.first()
        viewModel.openEditEditor(target)
        dao.deleteById(target.id)
        advanceUntilIdle()

        viewModel.updateEditorAnswer("Edited after deletion")
        viewModel.saveEditorCard()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.editorState)
        assertEquals(R.string.error_card_not_found, events.last().messageResId)
        assertTrue(events.last().isError)

        stateJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun studySession_advancesThroughDeckCompletesAndRestartsCleanly() = runTest {
        val (viewModel, _, _) = createSubject()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        viewModel.startLearningCategory("HTML & CSS")
        assertEquals(AppTab.LEARN, viewModel.uiState.value.currentTab)
        assertEquals(2, viewModel.uiState.value.studyDeck.size)
        assertEquals(0, viewModel.uiState.value.currentStudyIndex)
        assertFalse(viewModel.uiState.value.isSessionCompleted)

        viewModel.toggleCardFlip()
        assertTrue(viewModel.uiState.value.isCardFlipped)

        // Advancing resets flip state
        viewModel.nextStudyCard()
        assertEquals(1, viewModel.uiState.value.currentStudyIndex)
        assertFalse(viewModel.uiState.value.isCardFlipped)

        // Going back works
        viewModel.previousStudyCard()
        assertEquals(0, viewModel.uiState.value.currentStudyIndex)

        // Next to last card, then finish
        viewModel.nextStudyCard()
        viewModel.nextStudyCard()
        assertTrue(viewModel.uiState.value.isSessionCompleted)

        // Previous from completed screen goes back to last card
        viewModel.previousStudyCard()
        assertFalse(viewModel.uiState.value.isSessionCompleted)
        assertEquals(1, viewModel.uiState.value.currentStudyIndex)

        // Finish and restart
        viewModel.nextStudyCard()
        assertTrue(viewModel.uiState.value.isSessionCompleted)
        viewModel.restartStudySession()
        assertFalse(viewModel.uiState.value.isSessionCompleted)
        assertEquals(0, viewModel.uiState.value.currentStudyIndex)

        stateJob.cancel()
    }

    @Test
    fun confirmDeleteCard_clampsStudyIndexSafelyAndProgressUpdates() = runTest {
        val (viewModel, _, _) = createSubject()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        viewModel.startLearning()
        val deckSize = viewModel.uiState.value.studyDeck.size
        // Move to last card
        repeat(deckSize - 1) { viewModel.nextStudyCard() }
        assertEquals(deckSize - 1, viewModel.uiState.value.currentStudyIndex)

        val lastCard = viewModel.uiState.value.currentStudyCard!!
        viewModel.requestDeleteCard(lastCard)
        assertNotNull(viewModel.uiState.value.pendingDeleteCard)
        viewModel.confirmDeleteCard()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingDeleteCard)
        assertEquals(deckSize - 1, viewModel.uiState.value.totalCount)
        assertEquals(deckSize - 2, viewModel.uiState.value.currentStudyIndex)

        stateJob.cancel()
    }

    @Test
    fun confirmResetSamples_restoresSamplesAndClearsFilters() = runTest {
        val (viewModel, _, _) = createSubject()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        val firstCard = viewModel.uiState.value.allCards.first()
        viewModel.toggleCardCompleted(firstCard)
        viewModel.updateSearchQuery("HTML")
        viewModel.setManageCategory("Android")
        advanceUntilIdle()

        viewModel.requestResetSamples()
        assertTrue(viewModel.uiState.value.showResetDialog)
        viewModel.confirmResetSamples()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showResetDialog)
        assertEquals(SampleFlashcards.defaults.size, viewModel.uiState.value.totalCount)
        assertEquals(0, viewModel.uiState.value.completedCount)
        assertEquals("", viewModel.uiState.value.searchQuery)
        assertEquals(FlashcardViewModel.ALL_CATEGORIES, viewModel.uiState.value.manageCategory)

        stateJob.cancel()
    }

    @Test
    fun startLearning_resetsCategoryFilterToAllCards() = runTest {
        val (viewModel, _, _) = createSubject()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        viewModel.startLearningCategory("Android")
        assertEquals("Android", viewModel.uiState.value.studyCategory)
        assertEquals(2, viewModel.uiState.value.studyDeck.size)

        viewModel.selectTab(AppTab.DASHBOARD)
        viewModel.startLearning()
        assertEquals(FlashcardViewModel.ALL_CATEGORIES, viewModel.uiState.value.studyCategory)
        assertEquals(SampleFlashcards.defaults.size, viewModel.uiState.value.studyDeck.size)

        stateJob.cancel()
    }

    @Test
    fun toggleCurrentCardCompleted_whenWriteFails_emitsErrorSnackbarAndKeepsCompletedUnchanged() = runTest {
        val (viewModel, dao, _) = createSubject()
        val events = mutableListOf<SnackbarEvent>()
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        val eventJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.snackbarEvents.collect { events.add(it) }
        }
        advanceUntilIdle()

        viewModel.startLearning()
        dao.failNextWrite = true
        viewModel.toggleCurrentCardCompleted()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.currentStudyCard!!.completed)
        assertEquals(0, viewModel.uiState.value.completedCount)
        assertEquals(R.string.msg_operation_failed, events.last().messageResId)
        assertTrue(events.last().isError)

        stateJob.cancel()
        eventJob.cancel()
    }

    @Test
    fun loadError_andRetryLoad_recoversCleanly() = runTest {
        val dao = FakeFlashcardDao()
        dao.failNextObserve = true
        val repository = FlashcardRepository(
            dao = dao,
            seedStore = InMemorySeedStore(hasSeededSamples = false),
            ioDispatcher = mainDispatcherRule.dispatcher
        )
        val viewModel = FlashcardViewModel(repository)
        val stateJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoaded)
        assertNotNull(viewModel.uiState.value.loadError)

        viewModel.retryLoad()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoaded)
        assertNull(viewModel.uiState.value.loadError)
        assertEquals(SampleFlashcards.defaults.size, viewModel.uiState.value.totalCount)

        stateJob.cancel()
    }
}
