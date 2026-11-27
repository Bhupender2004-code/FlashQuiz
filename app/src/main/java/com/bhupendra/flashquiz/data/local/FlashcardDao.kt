package com.bhupendra.flashquiz.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards ORDER BY createdAt DESC, id DESC")
    suspend fun getAllOnce(): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FlashcardEntity?

    @Query("SELECT * FROM flashcards WHERE LOWER(TRIM(question)) = LOWER(TRIM(:question)) LIMIT 1")
    suspend fun findByQuestionIgnoreCase(question: String): FlashcardEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(card: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(cards: List<FlashcardEntity>)

    @Update
    suspend fun update(card: FlashcardEntity): Int

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("DELETE FROM flashcards")
    suspend fun deleteAll()

    @Query("UPDATE flashcards SET completed = :completed, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, updatedAt: Long): Int

    @Transaction
    suspend fun replaceAll(cards: List<FlashcardEntity>) {
        deleteAll()
        if (cards.isNotEmpty()) {
            insertAll(cards)
        }
    }
}
