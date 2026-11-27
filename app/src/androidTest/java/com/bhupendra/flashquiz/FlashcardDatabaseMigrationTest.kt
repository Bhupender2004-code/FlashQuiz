package com.bhupendra.flashquiz

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bhupendra.flashquiz.data.local.FlashcardDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlashcardDatabaseMigrationTest {

    @Test
    fun migrate1To3_preservesLegacyFlashcardsWithoutDataLoss() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_v3.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS flashcards (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                question TEXT NOT NULL,
                                answer TEXT NOT NULL,
                                isCompleted INTEGER NOT NULL DEFAULT 0
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO flashcards (id, question, answer, isCompleted) VALUES (1, 'Legacy Q', 'Legacy A', 1)"
                        )
                        db.execSQL(
                            "INSERT INTO flashcards (id, question, answer, isCompleted) VALUES (2, 'Second Q', 'Second A', 0)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, FlashcardDatabase::class.java, dbName)
            .addMigrations(FlashcardDatabase.MIGRATION_1_2, FlashcardDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val cards = roomDb.flashcardDao().getAllOnce()
            assertEquals(2, cards.size)

            val first = cards.first { it.id == 1L }
            assertEquals("Legacy Q", first.question)
            assertEquals("Legacy A", first.answer)
            assertEquals("General", first.category)
            assertTrue(first.completed)

            val second = cards.first { it.id == 2L }
            assertEquals("Second Q", second.question)
            assertFalse(second.completed)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
