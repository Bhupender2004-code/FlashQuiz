package com.bhupendra.flashquiz

import com.bhupendra.flashquiz.data.FlashcardRepository
import com.bhupendra.flashquiz.data.local.FlashcardDao
import com.bhupendra.flashquiz.data.local.FlashcardEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeFlashcardDao : FlashcardDao {
    private val cardsFlow = MutableStateFlow<List<FlashcardEntity>>(emptyList())
    private var nextId = 1L

    var failNextRead: Boolean = false
    var failNextObserve: Boolean = false
    var failNextWrite: Boolean = false
    var failUpdateReturningZero: Boolean = false
    var delayBeforeInsertMs: Long = 0L

    override fun observeAll(): Flow<List<FlashcardEntity>> {
        return cardsFlow.map { list ->
            if (failNextObserve) {
                failNextObserve = false
                throw IllegalStateException("Simulated stream failure")
            }
            list.sortedWith(
                compareByDescending<FlashcardEntity> { it.createdAt }
                    .thenByDescending { it.id }
            )
        }
    }

    override suspend fun getAllOnce(): List<FlashcardEntity> {
        if (failNextRead) {
            failNextRead = false
            throw IllegalStateException("Simulated read failure")
        }
        return cardsFlow.value.sortedWith(
            compareByDescending<FlashcardEntity> { it.createdAt }
                .thenByDescending { it.id }
        )
    }

    override suspend fun getById(id: Long): FlashcardEntity? {
        return cardsFlow.value.firstOrNull { it.id == id }
    }

    override suspend fun findByQuestionIgnoreCase(question: String): FlashcardEntity? {
        val target = FlashcardRepository.normalizeQuestion(question)
        return cardsFlow.value.firstOrNull {
            FlashcardRepository.normalizeQuestion(it.question) == target
        }
    }

    override suspend fun insert(card: FlashcardEntity): Long {
        if (delayBeforeInsertMs > 0L) {
            kotlinx.coroutines.delay(delayBeforeInsertMs)
        }
        if (failNextWrite) {
            failNextWrite = false
            throw IllegalStateException("Simulated write failure")
        }
        val assignedId = if (card.id > 0L) {
            if (cardsFlow.value.any { it.id == card.id }) {
                throw IllegalStateException("Duplicate primary key ${card.id}")
            }
            nextId = maxOf(nextId, card.id + 1)
            card.id
        } else {
            nextId++
        }
        val inserted = card.copy(id = assignedId)
        cardsFlow.update { it + inserted }
        return assignedId
    }

    override suspend fun insertAll(cards: List<FlashcardEntity>) {
        cards.forEach { insert(it) }
    }

    override suspend fun update(card: FlashcardEntity): Int {
        if (failNextWrite) {
            failNextWrite = false
            throw IllegalStateException("Simulated update failure")
        }
        if (failUpdateReturningZero) {
            failUpdateReturningZero = false
            return 0
        }
        var updatedCount = 0
        cardsFlow.update { list ->
            list.map { existing ->
                if (existing.id == card.id) {
                    updatedCount = 1
                    card
                } else {
                    existing
                }
            }
        }
        return updatedCount
    }

    override suspend fun deleteById(id: Long): Int {
        if (failNextWrite) {
            failNextWrite = false
            throw IllegalStateException("Simulated delete failure")
        }
        var deletedCount = 0
        cardsFlow.update { list ->
            val filtered = list.filterNot { it.id == id }
            deletedCount = list.size - filtered.size
            filtered
        }
        return deletedCount
    }

    override suspend fun deleteAll() {
        if (failNextWrite) {
            failNextWrite = false
            throw IllegalStateException("Simulated deleteAll failure")
        }
        cardsFlow.value = emptyList()
    }

    override suspend fun setCompleted(id: Long, completed: Boolean, updatedAt: Long): Int {
        if (failNextWrite) {
            failNextWrite = false
            throw IllegalStateException("Simulated setCompleted failure")
        }
        var updatedCount = 0
        cardsFlow.update { list ->
            list.map { existing ->
                if (existing.id == id) {
                    updatedCount = 1
                    existing.copy(completed = completed, updatedAt = updatedAt)
                } else {
                    existing
                }
            }
        }
        return updatedCount
    }

    override suspend fun replaceAll(cards: List<FlashcardEntity>) {
        if (failNextWrite) {
            failNextWrite = false
            throw IllegalStateException("Simulated replaceAll failure")
        }
        val snapshot = cardsFlow.value
        try {
            deleteAll()
            insertAll(cards)
        } catch (e: Exception) {
            cardsFlow.value = snapshot
            throw e
        }
    }
}
