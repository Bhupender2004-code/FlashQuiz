package com.bhupendra.flashquiz

import com.bhupendra.flashquiz.data.FlashcardRepository
import com.bhupendra.flashquiz.data.SampleFlashcards
import com.bhupendra.flashquiz.data.SaveFlashcardResult
import com.bhupendra.flashquiz.data.SeedStateStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FlashcardRepositoryTest {

    private class InMemorySeedStore(
        override var hasSeededSamples: Boolean = false
    ) : SeedStateStore

    private lateinit var dao: FakeFlashcardDao
    private lateinit var seedStore: InMemorySeedStore
    private lateinit var repository: FlashcardRepository
    private var fakeTime = 1_000_000L

    @Before
    fun setup() {
        dao = FakeFlashcardDao()
        seedStore = InMemorySeedStore()
        repository = FlashcardRepository(
            dao = dao,
            seedStore = seedStore,
            ioDispatcher = UnconfinedTestDispatcher(),
            clock = {
                fakeTime += 100L
                fakeTime
            }
        )
    }

    @Test
    fun ensureSeededOnFirstLaunch_seedsSamplesOnceAndDoesNotReseedWhenDeleted() = runTest {
        val firstResult = repository.ensureSeededOnFirstLaunch()
        assertTrue(firstResult.isSuccess)
        assertTrue(seedStore.hasSeededSamples)
        assertEquals(SampleFlashcards.defaults.size, dao.getAllOnce().size)

        // Delete every card; second launch must respect seed flag and stay empty
        dao.deleteAll()
        val secondResult = repository.ensureSeededOnFirstLaunch()
        assertTrue(secondResult.isSuccess)
        assertEquals(0, dao.getAllOnce().size)
    }

    @Test
    fun saveFlashcard_trimsFieldsAndDefaultsBlankCategoryToGeneral() = runTest {
        val result = repository.saveFlashcard(
            editingId = null,
            rawQuestion = "  What is Room?  ",
            rawAnswer = "  SQLite abstraction layer  ",
            rawCategory = "   "
        )

        assertEquals(SaveFlashcardResult.Success(isUpdate = false), result)
        val saved = dao.getAllOnce().single()
        assertEquals("What is Room?", saved.question)
        assertEquals("SQLite abstraction layer", saved.answer)
        assertEquals(FlashcardRepository.DEFAULT_CATEGORY, saved.category)
        assertFalse(saved.completed)
    }

    @Test
    fun saveFlashcard_validatesEmptyAndMaxLengths() = runTest {
        assertEquals(
            SaveFlashcardResult.EmptyQuestion,
            repository.saveFlashcard(null, "   ", "Answer", "General")
        )
        assertEquals(
            SaveFlashcardResult.EmptyAnswer,
            repository.saveFlashcard(null, "Question", "   ", "General")
        )
        assertEquals(
            SaveFlashcardResult.QuestionTooLong,
            repository.saveFlashcard(
                null,
                "q".repeat(FlashcardRepository.MAX_QUESTION_LENGTH + 1),
                "Answer",
                "General"
            )
        )
        assertEquals(
            SaveFlashcardResult.AnswerTooLong,
            repository.saveFlashcard(
                null,
                "Question",
                "a".repeat(FlashcardRepository.MAX_ANSWER_LENGTH + 1),
                "General"
            )
        )
        assertEquals(
            SaveFlashcardResult.CategoryTooLong,
            repository.saveFlashcard(
                null,
                "Question",
                "Answer",
                "c".repeat(FlashcardRepository.MAX_CATEGORY_LENGTH + 1)
            )
        )
    }

    @Test
    fun saveFlashcard_rejectsNormalizedDuplicatesUnlessUpdatingSameCard() = runTest {
        repository.saveFlashcard(null, "What is   Kotlin?", "A modern JVM language", "Android")
        val existingId = dao.getAllOnce().single().id

        val duplicateResult = repository.saveFlashcard(
            editingId = null,
            rawQuestion = "  what is kotlin? ",
            rawAnswer = "Different answer",
            rawCategory = "Android"
        )
        assertEquals(SaveFlashcardResult.DuplicateQuestion, duplicateResult)

        val selfUpdateResult = repository.saveFlashcard(
            editingId = existingId,
            rawQuestion = "what is kotlin?",
            rawAnswer = "Updated answer",
            rawCategory = "Kotlin"
        )
        assertEquals(SaveFlashcardResult.Success(isUpdate = true), selfUpdateResult)
        assertEquals("Updated answer", dao.getById(existingId)?.answer)
        assertEquals("Kotlin", dao.getById(existingId)?.category)
    }

    @Test
    fun saveFlashcard_returnsCardNotFoundWhenEditingMissingId() = runTest {
        val result = repository.saveFlashcard(
            editingId = 999L,
            rawQuestion = "Valid question",
            rawAnswer = "Valid answer",
            rawCategory = "General"
        )

        assertEquals(SaveFlashcardResult.CardNotFound, result)
        assertTrue(dao.getAllOnce().isEmpty())
    }

    @Test
    fun setCompleted_updatesCardAndFailsForMissingId() = runTest {
        repository.saveFlashcard(null, "Q1", "A1", "General")
        val cardId = dao.getAllOnce().single().id

        assertTrue(repository.setCompleted(cardId, true).isSuccess)
        assertTrue(dao.getById(cardId)?.completed == true)

        assertTrue(repository.setCompleted(cardId, false).isSuccess)
        assertFalse(dao.getById(cardId)?.completed == true)

        assertTrue(repository.setCompleted(999L, true).isFailure)
    }

    @Test
    fun deleteFlashcard_deletesExistingAndFailsForMissingId() = runTest {
        repository.saveFlashcard(null, "Q1", "A1", "General")
        val cardId = dao.getAllOnce().single().id

        assertTrue(repository.deleteFlashcard(cardId).isSuccess)
        assertTrue(dao.getAllOnce().isEmpty())
        assertTrue(repository.deleteFlashcard(cardId).isFailure)
    }

    @Test
    fun resetToSampleFlashcards_replacesCustomDeckWithStarterSamples() = runTest {
        repository.saveFlashcard(null, "Custom Q", "Custom A", "Custom")
        assertEquals(1, dao.getAllOnce().size)

        val resetResult = repository.resetToSampleFlashcards()
        assertTrue(resetResult.isSuccess)
        assertEquals(SampleFlashcards.defaults.size, dao.getAllOnce().size)
        assertFalse(dao.getAllOnce().any { it.question == "Custom Q" })
    }
}
