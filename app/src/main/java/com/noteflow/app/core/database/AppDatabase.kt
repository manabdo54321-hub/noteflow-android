package com.noteflow.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.noteflow.app.features.notes.data.local.NoteDao
import com.noteflow.app.features.notes.data.local.NoteEntity
import com.noteflow.app.features.notes.data.local.NoteLinkEntity
import com.noteflow.app.features.notes.domain.NoteLinkExtractor
import com.noteflow.app.features.tasks.data.local.TaskDao
import com.noteflow.app.features.tasks.data.local.TaskEntity
import com.noteflow.app.features.timer.data.local.SessionDao
import com.noteflow.app.features.timer.data.local.SessionEntity
import com.noteflow.app.features.ai.data.local.AiChatDao
import com.noteflow.app.features.ai.data.local.AiChatEntity
import com.noteflow.app.features.tags.data.local.TagEntity
import com.noteflow.app.features.tags.data.local.NoteTagCrossRef
import com.noteflow.app.features.tags.data.local.TaskTagCrossRef
import com.noteflow.app.features.tags.data.local.GoalTagCrossRef
import com.noteflow.app.features.tags.data.local.TagDao
import com.noteflow.app.features.goals.data.local.GoalDao
import com.noteflow.app.features.goals.data.local.GoalEntity

@Database(
    entities = [
        NoteEntity::class,
        NoteLinkEntity::class,
        TaskEntity::class,
        SessionEntity::class,
        AiChatEntity::class,
        TagEntity::class,
        NoteTagCrossRef::class,
        TaskTagCrossRef::class,
        GoalTagCrossRef::class,
        GoalEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun sessionDao(): SessionDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun tagDao(): TagDao
    abstract fun goalDao(): GoalDao

    companion object {

        private const val CREATE_NOTE_LINKS = """
            CREATE TABLE IF NOT EXISTS note_links (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                sourceNoteId INTEGER NOT NULL,
                targetTitle TEXT NOT NULL,
                FOREIGN KEY(sourceNoteId) REFERENCES notes(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE notes ADD COLUMN dailyDate TEXT")
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_notes_dailyDate ON notes(dailyDate)"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(CREATE_NOTE_LINKS)
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_note_links_sourceNoteId ON note_links(sourceNoteId)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_note_links_sourceNoteId_targetTitle " +
                        "ON note_links(sourceNoteId, targetTitle)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_note_links_targetTitle ON note_links(targetTitle)"
                )
                backfillLinks(database)
            }

            /**
             * الملاحظات القديمة ملهاش صفوف في note_links، فبنستخرج الروابط من نصها مرة واحدة
             * وقت الـ migration بنفس المنطق اللي بيستخدمه الحفظ بعد كده.
             */
            private fun backfillLinks(database: SupportSQLiteDatabase) {
                val statement = database.compileStatement(
                    "INSERT OR IGNORE INTO note_links(sourceNoteId, targetTitle) VALUES (?, ?)"
                )
                database.query("SELECT id, content FROM notes").use { cursor ->
                    while (cursor.moveToNext()) {
                        val noteId = cursor.getLong(0)
                        val content = cursor.getString(1) ?: ""
                        for (title in NoteLinkExtractor.extract(content)) {
                            statement.bindLong(1, noteId)
                            statement.bindString(2, title.lowercase())
                            statement.executeInsert()
                        }
                    }
                }
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS tags (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        normalizedName TEXT NOT NULL,
                        color TEXT NOT NULL DEFAULT '#8A70FF',
                        usageCount INTEGER NOT NULL DEFAULT 0,
                        lastUsedAt INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL
                    )
                """)
                database.execSQL("""
                    CREATE UNIQUE INDEX IF NOT EXISTS index_tags_normalizedName
                    ON tags(normalizedName)
                """)
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS note_tag_cross_ref (
                        noteId INTEGER NOT NULL,
                        tagId INTEGER NOT NULL,
                        PRIMARY KEY(noteId, tagId)
                    )
                """)
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS task_tag_cross_ref (
                        taskId INTEGER NOT NULL,
                        tagId INTEGER NOT NULL,
                        PRIMARY KEY(taskId, tagId)
                    )
                """)
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS goal_tag_cross_ref (
                        goalId INTEGER NOT NULL,
                        tagId INTEGER NOT NULL,
                        PRIMARY KEY(goalId, tagId)
                    )
                """)
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        isCompleted INTEGER NOT NULL DEFAULT 0,
                        progress INTEGER NOT NULL DEFAULT 0,
                        targetDate INTEGER,
                        createdAt INTEGER NOT NULL
                    )
                """)
            }
        }
    }
}
