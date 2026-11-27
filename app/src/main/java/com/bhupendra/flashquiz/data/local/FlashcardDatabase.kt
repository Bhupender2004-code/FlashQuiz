package com.bhupendra.flashquiz.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FlashcardEntity::class],
    version = 3,
    exportSchema = true
)
abstract class FlashcardDatabase : RoomDatabase() {
    abstract fun flashcardDao(): FlashcardDao

    companion object {
        @Volatile
        private var INSTANCE: FlashcardDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = mutableSetOf<String>()
                db.query("PRAGMA table_info(flashcards)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0) {
                            columns.add(cursor.getString(nameIndex))
                        }
                    }
                }

                if ("completed" !in columns || "category" !in columns || "createdAt" !in columns || "updatedAt" !in columns) {
                    val completedSource = if ("isCompleted" in columns) "isCompleted" else if ("completed" in columns) "completed" else "0"
                    val categorySource = if ("category" in columns) "COALESCE(NULLIF(TRIM(category), ''), 'General')" else "'General'"
                    val createdSource = if ("createdAt" in columns) "createdAt" else "0"
                    val updatedSource = if ("updatedAt" in columns) "updatedAt" else createdSource

                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS flashcards_new (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            question TEXT NOT NULL,
                            answer TEXT NOT NULL,
                            category TEXT NOT NULL,
                            completed INTEGER NOT NULL,
                            createdAt INTEGER NOT NULL,
                            updatedAt INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO flashcards_new (id, question, answer, category, completed, createdAt, updatedAt)
                        SELECT id, COALESCE(question, ''), COALESCE(answer, ''), $categorySource, $completedSource, $createdSource, $updatedSource
                        FROM flashcards
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE flashcards")
                    db.execSQL("ALTER TABLE flashcards_new RENAME TO flashcards")
                }
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_flashcards_createdAt ON flashcards(createdAt)"
                )
            }
        }

        fun getInstance(context: Context): FlashcardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FlashcardDatabase::class.java,
                    "flashcard_quiz_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
