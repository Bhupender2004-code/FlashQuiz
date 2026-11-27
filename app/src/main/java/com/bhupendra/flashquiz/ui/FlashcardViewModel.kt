package com.bhupendra.flashquiz.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.FlashcardRepository
import com.bhupendra.flashquiz.data.SaveFlashcardResult
import com.bhupendra.flashquiz.data.local.FlashcardDatabase
import com.bhupendra.flashquiz.data.local.FlashcardEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    DASHBOARD,
    LEARN,
    PROGRESS,
    MANAGE,
    SETTINGS
}

data class CategoryProgress(
    val category: String,
    val totalCount: Int,
    val completedCount: Int
) {
    val fraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    val percent: Int
        get() = (fraction * 100).toInt()
}

data class FlashcardEditorState(
    val editingCardId: Long? = null,
    val question: String = "",
    val answer: String = "",
    val category: String = "",
    val questionErrorResId: Int? = null,
    val answerErrorResId: Int? = null,
    val categoryErrorResId: Int? = null,
    val isSaving: Boolean = false
)

data class SnackbarEvent(
    val messageResId: Int,
    val isError: Boolean = false
)

private sealed interface StreamState {
    data object Loading : StreamState
    data class Success(val cards: List<FlashcardEntity>) : StreamState
    data class Error(val message: String) : StreamState
}

private data class NavAndFilterState(
    val currentTab: AppTab = AppTab.DASHBOARD,
    val searchQuery: String = "",
    val manageCategory: String = FlashcardViewModel.ALL_CATEGORIES,
    val studyCategory: String = FlashcardViewModel.ALL_CATEGORIES,
    val currentStudyIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val isSessionCompleted: Boolean = false
)

private data class DialogState(
    val editor: FlashcardEditorState? = null,
    val pendingDeleteCard: FlashcardEntity? = null,
    val showResetDialog: Boolean = false
)

data class FlashcardUiState(
    val isLoaded: Boolean = false,
    val loadError: String? = null,
    val currentTab: AppTab = AppTab.DASHBOARD,
    val allCards: List<FlashcardEntity> = emptyList(),
    val recentCards: List<FlashcardEntity> = emptyList(),
    val categories: List<String> = emptyList(),
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val categoryProgress: List<CategoryProgress> = emptyList(),
    val pendingReviewCards: List<FlashcardEntity> = emptyList(),
    val searchQuery: String = "",
    val manageCategory: String = FlashcardViewModel.ALL_CATEGORIES,
    val filteredManageCards: List<FlashcardEntity> = emptyList(),
    val studyCategory: String = FlashcardViewModel.ALL_CATEGORIES,
    val studyDeck: List<FlashcardEntity> = emptyList(),
    val currentStudyIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val isSessionCompleted: Boolean = false,
    val editorState: FlashcardEditorState? = null,
    val pendingDeleteCard: FlashcardEntity? = null,
    val showResetDialog: Boolean = false
) {
    val currentStudyCard: FlashcardEntity?
        get() = studyDeck.getOrNull(currentStudyIndex)

    val progressFraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    val remainingCount: Int
        get() = (totalCount - completedCount).coerceAtLeast(0)
}

@OptIn(ExperimentalCoroutinesApi::class)
class FlashcardViewModel(
    private val repository: FlashcardRepository
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val navAndFilter = MutableStateFlow(NavAndFilterState())
    private val dialogState = MutableStateFlow(DialogState())

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>()
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    private val streamState: StateFlow<StreamState> = retryTrigger
        .flatMapLatest {
            repository.observeFlashcards()
                .map<List<FlashcardEntity>, StreamState> { StreamState.Success(it) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    runCatching { Log.e(TAG, "Error observing flashcards", error) }
                    emit(StreamState.Error(error.localizedMessage ?: "Failed to load flashcards"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = StreamState.Loading
        )

    val uiState: StateFlow<FlashcardUiState> = combine(
        streamState,
        navAndFilter,
        dialogState
    ) { stream, nav, dialogs ->
        val cards = (stream as? StreamState.Success)?.cards.orEmpty()
        val isLoaded = stream is StreamState.Success
        val loadError = (stream as? StreamState.Error)?.message

        val categories = cards
            .map { it.category.trim().ifEmpty { FlashcardRepository.DEFAULT_CATEGORY } }
            .distinct()
            .sorted()

        val categoryProgress = cards
            .groupBy { it.category.trim().ifEmpty { FlashcardRepository.DEFAULT_CATEGORY } }
            .map { (category, groupCards) ->
                CategoryProgress(
                    category = category,
                    totalCount = groupCards.size,
                    completedCount = groupCards.count { it.completed }
                )
            }
            .sortedWith(
                compareBy<CategoryProgress> { it.fraction }
                    .thenByDescending { it.totalCount }
                    .thenBy { it.category }
            )

        val pendingReviewCards = cards.filter { !it.completed }.take(6)

        val validManageCategory = if (
            nav.manageCategory != ALL_CATEGORIES &&
            nav.manageCategory !in categories
        ) {
            ALL_CATEGORIES
        } else {
            nav.manageCategory
        }

        val validStudyCategory = if (
            nav.studyCategory != ALL_CATEGORIES &&
            nav.studyCategory !in categories
        ) {
            ALL_CATEGORIES
        } else {
            nav.studyCategory
        }

        val query = nav.searchQuery.trim()
        val filteredManage = cards.filter { card ->
            val matchesCategory = validManageCategory == ALL_CATEGORIES ||
                card.category.equals(validManageCategory, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                card.question.contains(query, ignoreCase = true) ||
                card.answer.contains(query, ignoreCase = true) ||
                card.category.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }

        val studyDeck = cards.filter { card ->
            validStudyCategory == ALL_CATEGORIES ||
                card.category.equals(validStudyCategory, ignoreCase = true)
        }

        val safeIndex = if (studyDeck.isEmpty()) {
            0
        } else {
            nav.currentStudyIndex.coerceIn(0, studyDeck.lastIndex)
        }

        val safeCompleted = nav.isSessionCompleted && studyDeck.isNotEmpty()
        val safeFlipped = if (studyDeck.isEmpty() || safeCompleted) false else nav.isCardFlipped

        FlashcardUiState(
            isLoaded = isLoaded,
            loadError = loadError,
            currentTab = nav.currentTab,
            allCards = cards,
            recentCards = cards.take(4),
            categories = categories,
            totalCount = cards.size,
            completedCount = cards.count { it.completed },
            categoryProgress = categoryProgress,
            pendingReviewCards = pendingReviewCards,
            searchQuery = nav.searchQuery,
            manageCategory = validManageCategory,
            filteredManageCards = filteredManage,
            studyCategory = validStudyCategory,
            studyDeck = studyDeck,
            currentStudyIndex = safeIndex,
            isCardFlipped = safeFlipped,
            isSessionCompleted = safeCompleted,
            editorState = dialogs.editor,
            pendingDeleteCard = dialogs.pendingDeleteCard,
            showResetDialog = dialogs.showResetDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FlashcardUiState()
    )

    init {
        viewModelScope.launch {
            val result = repository.ensureSeededOnFirstLaunch()
            if (result.isFailure) {
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_operation_failed, isError = true))
            }
        }
    }

    fun retryLoad() {
        retryTrigger.update { it + 1 }
        viewModelScope.launch {
            repository.ensureSeededOnFirstLaunch()
        }
    }

    fun selectTab(tab: AppTab) {
        navAndFilter.update {
            it.copy(
                currentTab = tab,
                isCardFlipped = if (tab == AppTab.LEARN) false else it.isCardFlipped
            )
        }
    }

    fun startLearning(cardId: Long? = null) {
        val state = uiState.value
        if (state.allCards.isEmpty()) {
            viewModelScope.launch {
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_no_cards_to_study, isError = true))
            }
            return
        }

        val targetIndex = if (cardId != null) {
            state.allCards.indexOfFirst { it.id == cardId }.coerceAtLeast(0)
        } else {
            0
        }

        navAndFilter.update {
            it.copy(
                currentTab = AppTab.LEARN,
                studyCategory = ALL_CATEGORIES,
                currentStudyIndex = targetIndex,
                isCardFlipped = false,
                isSessionCompleted = false
            )
        }
    }

    fun startLearningCategory(category: String) {
        val state = uiState.value
        if (state.allCards.isEmpty()) {
            viewModelScope.launch {
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_no_cards_to_study, isError = true))
            }
            return
        }

        navAndFilter.update {
            it.copy(
                currentTab = AppTab.LEARN,
                studyCategory = category,
                currentStudyIndex = 0,
                isCardFlipped = false,
                isSessionCompleted = false
            )
        }
    }

    fun setStudyCategory(category: String) {
        navAndFilter.update {
            it.copy(
                studyCategory = category,
                currentStudyIndex = 0,
                isCardFlipped = false,
                isSessionCompleted = false
            )
        }
    }

    /**
     * Flipping a flashcard only reveals the answer or returns to the question.
     * Completion status is updated strictly via explicit user action.
     */
    fun toggleCardFlip() {
        if (uiState.value.currentStudyCard == null) return
        navAndFilter.update {
            it.copy(isCardFlipped = !it.isCardFlipped)
        }
    }

    fun toggleCurrentCardCompleted() {
        val activeCard = uiState.value.currentStudyCard ?: return
        toggleCardCompleted(activeCard)
    }

    fun toggleCardCompleted(card: FlashcardEntity) {
        val nextCompleted = !card.completed
        viewModelScope.launch {
            val result = repository.setCompleted(card.id, nextCompleted)
            if (result.isSuccess) {
                _snackbarEvents.emit(
                    SnackbarEvent(
                        if (nextCompleted) {
                            R.string.msg_card_marked_completed
                        } else {
                            R.string.msg_card_marked_uncompleted
                        }
                    )
                )
            } else {
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_operation_failed, isError = true))
            }
        }
    }

    fun nextStudyCard() {
        val currentState = uiState.value
        val deckSize = currentState.studyDeck.size
        if (deckSize == 0) return

        val currentIdx = currentState.currentStudyIndex
        if (currentIdx >= deckSize - 1) {
            navAndFilter.update {
                it.copy(
                    isCardFlipped = false,
                    isSessionCompleted = true
                )
            }
        } else {
            navAndFilter.update {
                it.copy(
                    currentStudyIndex = currentIdx + 1,
                    isCardFlipped = false,
                    isSessionCompleted = false
                )
            }
        }
    }

    fun previousStudyCard() {
        val currentState = uiState.value
        if (currentState.studyDeck.isEmpty()) return

        if (currentState.isSessionCompleted) {
            navAndFilter.update {
                it.copy(
                    currentStudyIndex = currentState.studyDeck.lastIndex,
                    isCardFlipped = false,
                    isSessionCompleted = false
                )
            }
            return
        }

        val currentIdx = currentState.currentStudyIndex
        if (currentIdx > 0) {
            navAndFilter.update {
                it.copy(
                    currentStudyIndex = currentIdx - 1,
                    isCardFlipped = false
                )
            }
        }
    }

    fun restartStudySession() {
        navAndFilter.update {
            it.copy(
                currentStudyIndex = 0,
                isCardFlipped = false,
                isSessionCompleted = false
            )
        }
    }

    fun updateSearchQuery(query: String) {
        navAndFilter.update { it.copy(searchQuery = query) }
    }

    fun setManageCategory(category: String) {
        navAndFilter.update { it.copy(manageCategory = category) }
    }

    fun clearManageFilters() {
        navAndFilter.update {
            it.copy(
                searchQuery = "",
                manageCategory = ALL_CATEGORIES
            )
        }
    }

    fun openAddEditor() {
        dialogState.update {
            it.copy(editor = FlashcardEditorState())
        }
    }

    fun openEditEditor(card: FlashcardEntity) {
        dialogState.update {
            it.copy(
                editor = FlashcardEditorState(
                    editingCardId = card.id,
                    question = card.question,
                    answer = card.answer,
                    category = card.category
                )
            )
        }
    }

    fun closeEditor() {
        dialogState.update { it.copy(editor = null) }
    }

    fun updateEditorQuestion(value: String) {
        dialogState.update { state ->
            state.copy(
                editor = state.editor?.copy(
                    question = value,
                    questionErrorResId = null
                )
            )
        }
    }

    fun updateEditorAnswer(value: String) {
        dialogState.update { state ->
            state.copy(
                editor = state.editor?.copy(
                    answer = value,
                    answerErrorResId = null
                )
            )
        }
    }

    fun updateEditorCategory(value: String) {
        dialogState.update { state ->
            state.copy(
                editor = state.editor?.copy(
                    category = value,
                    categoryErrorResId = null
                )
            )
        }
    }

    fun saveEditorCard() {
        val editor = dialogState.value.editor ?: return
        if (editor.isSaving) return

        dialogState.update { it.copy(editor = editor.copy(isSaving = true)) }

        viewModelScope.launch {
            when (
                val result = repository.saveFlashcard(
                    editingId = editor.editingCardId,
                    rawQuestion = editor.question,
                    rawAnswer = editor.answer,
                    rawCategory = editor.category
                )
            ) {
                is SaveFlashcardResult.EmptyQuestion -> {
                    dialogState.update { state ->
                        state.copy(
                            editor = state.editor?.copy(
                                questionErrorResId = R.string.error_empty_question,
                                isSaving = false
                            )
                        )
                    }
                }

                is SaveFlashcardResult.QuestionTooLong -> {
                    dialogState.update { state ->
                        state.copy(
                            editor = state.editor?.copy(
                                questionErrorResId = R.string.error_question_too_long,
                                isSaving = false
                            )
                        )
                    }
                }

                is SaveFlashcardResult.EmptyAnswer -> {
                    dialogState.update { state ->
                        state.copy(
                            editor = state.editor?.copy(
                                answerErrorResId = R.string.error_empty_answer,
                                isSaving = false
                            )
                        )
                    }
                }

                is SaveFlashcardResult.AnswerTooLong -> {
                    dialogState.update { state ->
                        state.copy(
                            editor = state.editor?.copy(
                                answerErrorResId = R.string.error_answer_too_long,
                                isSaving = false
                            )
                        )
                    }
                }

                is SaveFlashcardResult.CategoryTooLong -> {
                    dialogState.update { state ->
                        state.copy(
                            editor = state.editor?.copy(
                                categoryErrorResId = R.string.error_category_too_long,
                                isSaving = false
                            )
                        )
                    }
                }

                is SaveFlashcardResult.DuplicateQuestion -> {
                    dialogState.update { state ->
                        state.copy(
                            editor = state.editor?.copy(
                                questionErrorResId = R.string.error_duplicate_question,
                                isSaving = false
                            )
                        )
                    }
                    _snackbarEvents.emit(
                        SnackbarEvent(R.string.error_duplicate_question, isError = true)
                    )
                }

                is SaveFlashcardResult.CardNotFound -> {
                    dialogState.update { it.copy(editor = null) }
                    _snackbarEvents.emit(
                        SnackbarEvent(R.string.error_card_not_found, isError = true)
                    )
                }

                is SaveFlashcardResult.Error -> {
                    dialogState.update { state ->
                        state.copy(editor = state.editor?.copy(isSaving = false))
                    }
                    _snackbarEvents.emit(SnackbarEvent(R.string.msg_operation_failed, isError = true))
                }

                is SaveFlashcardResult.Success -> {
                    dialogState.update { it.copy(editor = null) }
                    _snackbarEvents.emit(
                        SnackbarEvent(
                            if (result.isUpdate) R.string.msg_card_updated else R.string.msg_card_added
                        )
                    )
                }
            }
        }
    }

    fun requestDeleteCard(card: FlashcardEntity) {
        dialogState.update { it.copy(pendingDeleteCard = card) }
    }

    fun dismissDeleteDialog() {
        dialogState.update { it.copy(pendingDeleteCard = null) }
    }

    fun confirmDeleteCard() {
        val target = dialogState.value.pendingDeleteCard ?: return
        dialogState.update { it.copy(pendingDeleteCard = null) }

        val currentStudyCards = uiState.value.studyDeck
        val deletedIdx = currentStudyCards.indexOfFirst { it.id == target.id }

        viewModelScope.launch {
            val result = repository.deleteFlashcard(target.id)
            if (result.isSuccess) {
                if (deletedIdx >= 0) {
                    navAndFilter.update { nav ->
                        val newMaxIdx = (currentStudyCards.size - 2).coerceAtLeast(0)
                        val adjustedIdx = when {
                            deletedIdx < nav.currentStudyIndex -> (nav.currentStudyIndex - 1).coerceAtLeast(0)
                            deletedIdx == nav.currentStudyIndex -> nav.currentStudyIndex.coerceAtMost(newMaxIdx)
                            else -> nav.currentStudyIndex
                        }
                        nav.copy(
                            currentStudyIndex = adjustedIdx,
                            isCardFlipped = false,
                            isSessionCompleted = if (currentStudyCards.size <= 1) false else nav.isSessionCompleted
                        )
                    }
                }
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_card_deleted))
            } else {
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_operation_failed, isError = true))
            }
        }
    }

    fun requestResetSamples() {
        dialogState.update { it.copy(showResetDialog = true) }
    }

    fun dismissResetDialog() {
        dialogState.update { it.copy(showResetDialog = false) }
    }

    fun confirmResetSamples() {
        dialogState.update { it.copy(showResetDialog = false) }
        viewModelScope.launch {
            val result = repository.resetToSampleFlashcards()
            if (result.isSuccess) {
                navAndFilter.update {
                    it.copy(
                        searchQuery = "",
                        manageCategory = ALL_CATEGORIES,
                        studyCategory = ALL_CATEGORIES,
                        currentStudyIndex = 0,
                        isCardFlipped = false,
                        isSessionCompleted = false
                    )
                }
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_samples_restored))
            } else {
                _snackbarEvents.emit(SnackbarEvent(R.string.msg_operation_failed, isError = true))
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val dao = FlashcardDatabase.getInstance(application).flashcardDao()
            val repository = FlashcardRepository(dao, application)
            return FlashcardViewModel(repository) as T
        }
    }

    companion object {
        private const val TAG = "FlashcardViewModel"
        const val ALL_CATEGORIES = "All"
    }
}
