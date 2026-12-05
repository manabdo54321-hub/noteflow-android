package com.noteflow.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.noteflow.app.features.notes.data.local.NoteDao
import com.noteflow.app.features.notes.data.local.NoteEntity
import com.noteflow.app.features.notes.data.local.NoteLinkEntity
import com.noteflow.app.features.notes.domain.NoteLinkExtractor
import com.noteflow.app.features.habits.data.local.HabitDao
import com.noteflow.app.features.habits.data.local.HabitEntity
import com.noteflow.app.features.habits.data.local.HabitLogEntity
import com.noteflow.app.features.canvas.data.local.CanvasDao
import com.noteflow.app.features.canvas.data.local.CanvasEdgeEntity
import com.noteflow.app.features.canvas.data.local.CanvasEntity
import com.noteflow.app.features.canvas.data.local.CanvasItemEntity
import com.noteflow.app.features.templates.data.local.TemplateDao
import com.noteflow.app.features.templates.data.local.TemplateEntity
import com.noteflow.app.features.tasks.data.local.SubtaskDao
import com.noteflow.app.features.tasks.data.local.SubtaskEntity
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
import com.noteflow.app.features.expenses.data.local.ExpenseDao
import com.noteflow.app.features.expenses.data.local.ExpenseEntity

@Database(
    entities = [
        NoteEntity::class,
        NoteLinkEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        CanvasEntity::class,
        CanvasItemEntity::class,
        CanvasEdgeEntity::class,
        TemplateEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        SessionEntity::class,
        AiChatEntity::class,
        TagEntity::class,
        NoteTagCrossRef::class,
        TaskTagCrossRef::class,
        GoalTagCrossRef::class,
        GoalEntity::class,
        ExpenseEntity::class
    ],
    version = 15,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun sessionDao(): SessionDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun tagDao(): TagDao
    abstract fun goalDao(): GoalDao
    abstract fun habitDao(): HabitDao
    abstract fun canvasDao(): CanvasDao
    abstract fun templateDao(): TemplateDao
    abstract fun expenseDao(): ExpenseDao

    companion object {

        /** نسخة قاعدة البيانات الحالية — الاختبارات بتقراها من هنا. */
        const val DB_VERSION = 15


        private const val CREATE_NOTE_LINKS = """
            CREATE TABLE IF NOT EXISTS note_links (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                sourceNoteId INTEGER NOT NULL,
                targetTitle TEXT NOT NULL,
                FOREIGN KEY(sourceNoteId) REFERENCES notes(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // ملحق المصاريف: جدول جديد بس، من غير أي تغيير في الجداول القديمة.
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        amountMinor INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        note TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_dateKey ON expenses (dateKey)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // تكرار المهمة: NONE = مهمة عادية.
                database.execSQL("ALTER TABLE tasks ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'NONE'")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // تقدير البومودورو على المهمة: 0 = من غير تقدير.
                database.execSQL("ALTER TABLE tasks ADD COLUMN estimatedPomodoros INTEGER NOT NULL DEFAULT 0")
                // الخطوات الفرعية، وبتتمسح مع المهمة.
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS subtasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        taskId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS index_subtasks_taskId ON subtasks (taskId)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // الأرشفة: عمود وقت الأرشفة، null = مش مؤرشفة.
                database.execSQL("ALTER TABLE notes ADD COLUMN archivedAt INTEGER")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        body TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS canvases (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS canvas_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        canvasId INTEGER NOT NULL,
                        noteId INTEGER NOT NULL,
                        x REAL NOT NULL,
                        y REAL NOT NULL,
                        width REAL NOT NULL,
                        height REAL NOT NULL,
                        color TEXT,
                        zIndex INTEGER NOT NULL,
                        FOREIGN KEY(canvasId) REFERENCES canvases(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(noteId) REFERENCES notes(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_canvas_items_canvasId ON canvas_items(canvasId)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_canvas_items_noteId ON canvas_items(noteId)"
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS canvas_edges (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        canvasId INTEGER NOT NULL,
                        fromItemId INTEGER NOT NULL,
                        toItemId INTEGER NOT NULL,
                        color TEXT,
                        FOREIGN KEY(canvasId) REFERENCES canvases(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(fromItemId) REFERENCES canvas_items(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(toItemId) REFERENCES canvas_items(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_canvas_edges_canvasId ON canvas_edges(canvasId)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_canvas_edges_fromItemId ON canvas_edges(fromItemId)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_canvas_edges_toItemId ON canvas_edges(toItemId)"
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_canvas_edges_fromItemId_toItemId " +
                        "ON canvas_edges(fromItemId, toItemId)"
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS habits (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        isArchived INTEGER NOT NULL DEFAULT 0,
                        sortOrder INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL
                    )
                    """
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS habit_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        habitId INTEGER NOT NULL,
                        dateKey TEXT NOT NULL,
                        FOREIGN KEY(habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """
                )
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_habit_logs_habitId_dateKey " +
                        "ON habit_logs(habitId, dateKey)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_habit_logs_dateKey ON habit_logs(dateKey)"
                )
            }
        }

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
