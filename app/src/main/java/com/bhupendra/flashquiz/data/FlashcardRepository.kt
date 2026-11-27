package com.bhupendra.flashquiz.data

import android.content.Context
import android.content.SharedPreferences
import com.bhupendra.flashquiz.data.local.FlashcardDao
import com.bhupendra.flashquiz.data.local.FlashcardEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

sealed interface SaveFlashcardResult {
    data class Success(val isUpdate: Boolean) : SaveFlashcardResult
    data object EmptyQuestion : SaveFlashcardResult
    data object EmptyAnswer : SaveFlashcardResult
    data object QuestionTooLong : SaveFlashcardResult
    data object AnswerTooLong : SaveFlashcardResult
    data object CategoryTooLong : SaveFlashcardResult
    data object DuplicateQuestion : SaveFlashcardResult
    data object CardNotFound : SaveFlashcardResult
    data class Error(val message: String) : SaveFlashcardResult
}

interface SeedStateStore {
    var hasSeededSamples: Boolean
}

class SharedPrefsSeedStateStore(
    private val prefs: SharedPreferences
) : SeedStateStore {
    override var hasSeededSamples: Boolean
        get() = prefs.getBoolean(KEY_SEEDED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SEEDED, value).apply()
        }

    companion object {
        private const val KEY_SEEDED = "has_seeded_samples_v1"
    }
}

class FlashcardRepository(
    private val dao: FlashcardDao,
    private val seedStore: SeedStateStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    constructor(
        dao: FlashcardDao,
        context: Context
    ) : this(
        dao = dao,
        seedStore = SharedPrefsSeedStateStore(
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        )
    )

    fun observeFlashcards(): Flow<List<FlashcardEntity>> = dao.observeAll()

    suspend fun ensureSeededOnFirstLaunch(): Result<Unit> {
        return try {
            withContext(ioDispatcher) {
                if (!seedStore.hasSeededSamples) {
                    if (dao.getAllOnce().isEmpty()) {
                        dao.insertAll(buildSeedEntities(clock()))
                    }
                    seedStore.hasSeededSamples = true
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveFlashcard(
        editingId: Long?,
        rawQuestion: String,
        rawAnswer: String,
        rawCategory: String
    ): SaveFlashcardResult {
        val question = rawQuestion.trim()
        val answer = rawAnswer.trim()
        val category = rawCategory.trim().ifEmpty { DEFAULT_CATEGORY }

        if (question.isEmpty()) return SaveFlashcardResult.EmptyQuestion
        if (question.length > MAX_QUESTION_LENGTH) return SaveFlashcardResult.QuestionTooLong
        if (answer.isEmpty()) return SaveFlashcardResult.EmptyAnswer
        if (answer.length > MAX_ANSWER_LENGTH) return SaveFlashcardResult.AnswerTooLong
        if (category.length > MAX_CATEGORY_LENGTH) return SaveFlashcardResult.CategoryTooLong

        return try {
            withContext(ioDispatcher) {
                val normalizedQuestion = normalizeQuestion(question)
                val existingCards = dao.getAllOnce()
                val duplicate = existingCards.firstOrNull { card ->
                    normalizeQuestion(card.question) == normalizedQuestion && card.id != editingId
                }
                if (duplicate != null) {
                    return@withContext SaveFlashcardResult.DuplicateQuestion
                }

                val now = clock()
                if (editingId != null) {
                    val existing = dao.getById(editingId)
                        ?: return@withContext SaveFlashcardResult.CardNotFound
                    val updatedRows = dao.update(
                        existing.copy(
                            question = question,
                            answer = answer,
                            category = category,
                            updatedAt = now
                        )
                    )
                    if (updatedRows == 0) {
                        return@withContext SaveFlashcardResult.CardNotFound
                    }
                    return@withContext SaveFlashcardResult.Success(isUpdate = true)
                }

                dao.insert(
                    FlashcardEntity(
                        question = question,
                        answer = answer,
                        category = category,
                        completed = false,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                SaveFlashcardResult.Success(isUpdate = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SaveFlashcardResult.Error(e.localizedMessage ?: "Failed to save flashcard")
        }
    }

    suspend fun setCompleted(cardId: Long, completed: Boolean): Result<Unit> {
        return try {
            withContext(ioDispatcher) {
                val updatedRows = dao.setCompleted(
                    id = cardId,
                    completed = completed,
                    updatedAt = clock()
                )
                if (updatedRows == 0) {
                    throw NoSuchElementException("Flashcard $cardId not found")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteFlashcard(cardId: Long): Result<Unit> {
        return try {
            withContext(ioDispatcher) {
                val deletedRows = dao.deleteById(cardId)
                if (deletedRows == 0) {
                    throw NoSuchElementException("Flashcard $cardId not found")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetToSampleFlashcards(): Result<Unit> {
        return try {
            withContext(ioDispatcher) {
                dao.replaceAll(buildSeedEntities(clock()))
                seedStore.hasSeededSamples = true
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildSeedEntities(now: Long): List<FlashcardEntity> {
        return SampleFlashcards.defaults.mapIndexed { index, seed ->
            val timestamp = now - index * 1_000L
            FlashcardEntity(
                question = seed.question,
                answer = seed.answer,
                category = seed.category,
                completed = false,
                createdAt = timestamp,
                updatedAt = timestamp
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "flashcard_quiz_prefs"

        const val DEFAULT_CATEGORY = "General"
        const val MAX_QUESTION_LENGTH = 300
        const val MAX_ANSWER_LENGTH = 1000
        const val MAX_CATEGORY_LENGTH = 40

        private val MULTISPACE_REGEX = Regex("\\s+")

        fun normalizeQuestion(raw: String): String {
            return raw.trim().replace(MULTISPACE_REGEX, " ").lowercase()
        }
    }
}
