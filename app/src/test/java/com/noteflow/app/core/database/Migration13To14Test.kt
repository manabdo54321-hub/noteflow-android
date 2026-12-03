package com.noteflow.app.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.features.tasks.data.local.SubtaskEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * اختبار الـ migration 13 -> 14: قاعدة v13 فيها مهام وخطوات فرعية بتهاجر لـ 14
 * (عمود recurrence) وكل حاجة قديمة لازم تفضل موجودة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Migration13To14Test {

    private lateinit var context: Context
    private val dbName = "noteflow-migration-13-14.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun createV13Database() {
        val path = context.getDatabasePath(dbName)
        path.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        for (statement in V13_SCHEMA) db.execSQL(statement)
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V13_IDENTITY_HASH')")
        db.execSQL("INSERT INTO tasks (id,title,noteId,isCompleted,priority,dueDate,pomodoroCount,createdAt,estimatedPomodoros) VALUES (1,'مهمة متكررة',NULL,0,'HIGH',NULL,1,3000,4)")
        db.execSQL("INSERT INTO subtasks (id,taskId,title,isCompleted,createdAt) VALUES (1,1,'خطوة',0,4000)")
        db.version = 13
        db.close()
    }

    @Test
    fun migratingV13ToV14KeepsTasksAndAddsRecurrence() = runBlocking {
        createV13Database()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_13_14, AppDatabase.MIGRATION_14_15)
            .allowMainThreadQueries()
            .build()

        try {
            assertEquals(AppDatabase.DB_VERSION, room.openHelper.readableDatabase.version)

            val task = room.taskDao().getTaskById(1L)
            assertTrue("المهمة القديمة لازم تفضل", task != null)
            assertEquals("مهمة متكررة", task!!.title)
            assertEquals(4, task.estimatedPomodoros)
            // الافتراضي: من غير تكرار.
            assertEquals("NONE", task.recurrence)

            // الخطوات الفرعية القديمة لسه موجودة.
            assertEquals(1, room.subtaskDao().getForTask(1L).first().size)

            // التكرار بيتحفظ وبيترجع.
            room.taskDao().updateTask(task.copy(recurrence = "WEEKLY"))
            assertEquals("WEEKLY", room.taskDao().getTaskById(1L)!!.recurrence)

            // مهمة جديدة بتاخد الافتراضي من غير تكرار.
            val newId = room.taskDao().insertTask(task.copy(id = 0, title = "مهمة عادية", recurrence = "NONE"))
            assertEquals("NONE", room.taskDao().getTaskById(newId)!!.recurrence)

            // الخطوات الفرعية لسه بتشتغل بعد الترقية.
            val stepId = room.subtaskDao().insert(SubtaskEntity(taskId = newId, title = "خطوة جديدة", createdAt = 6000))
            assertTrue(stepId > 0L)
        } finally {
            room.close()
        }
    }

    private companion object {
        const val V13_IDENTITY_HASH = "9d2f4a6c8e0b1d3f5a7c9e2b4d6f8a01"

        val V13_SCHEMA = listOf(


            "CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, dailyDate TEXT, archivedAt INTEGER)",
            "CREATE UNIQUE INDEX IF NOT EXISTS index_notes_dailyDate ON notes (dailyDate)",
            "CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, noteId INTEGER, isCompleted INTEGER NOT NULL, priority TEXT NOT NULL, dueDate INTEGER, pomodoroCount INTEGER NOT NULL, createdAt INTEGER NOT NULL, estimatedPomodoros INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE IF NOT EXISTS sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, taskId INTEGER, startTime INTEGER NOT NULL, endTime INTEGER NOT NULL, durationMinutes INTEGER NOT NULL, isWorkSession INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS ai_chats (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, role TEXT NOT NULL, text TEXT NOT NULL, createdAt INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS tags (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, normalizedName TEXT NOT NULL, color TEXT NOT NULL, usageCount INTEGER NOT NULL, lastUsedAt INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX IF NOT EXISTS index_tags_normalizedName ON tags (normalizedName)",
            "CREATE INDEX IF NOT EXISTS index_tags_usageCount ON tags (usageCount)",
            "CREATE INDEX IF NOT EXISTS index_tags_lastUsedAt ON tags (lastUsedAt)",
            "CREATE TABLE IF NOT EXISTS note_tag_cross_ref (noteId INTEGER NOT NULL, tagId INTEGER NOT NULL, PRIMARY KEY(noteId, tagId))",
            "CREATE INDEX IF NOT EXISTS index_note_tag_cross_ref_tagId ON note_tag_cross_ref (tagId)",
            "CREATE TABLE IF NOT EXISTS task_tag_cross_ref (taskId INTEGER NOT NULL, tagId INTEGER NOT NULL, PRIMARY KEY(taskId, tagId))",
            "CREATE INDEX IF NOT EXISTS index_task_tag_cross_ref_tagId ON task_tag_cross_ref (tagId)",
            "CREATE TABLE IF NOT EXISTS goal_tag_cross_ref (goalId INTEGER NOT NULL, tagId INTEGER NOT NULL, PRIMARY KEY(goalId, tagId))",
            "CREATE INDEX IF NOT EXISTS index_goal_tag_cross_ref_tagId ON goal_tag_cross_ref (tagId)",
            "CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, isCompleted INTEGER NOT NULL, progress INTEGER NOT NULL, targetDate INTEGER, createdAt INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS note_links (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sourceNoteId INTEGER NOT NULL, targetTitle TEXT NOT NULL, FOREIGN KEY(sourceNoteId) REFERENCES notes(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX IF NOT EXISTS index_note_links_sourceNoteId ON note_links(sourceNoteId)",
            "CREATE UNIQUE INDEX IF NOT EXISTS index_note_links_sourceNoteId_targetTitle ON note_links(sourceNoteId, targetTitle)",
            "CREATE INDEX IF NOT EXISTS index_note_links_targetTitle ON note_links(targetTitle)",
            "CREATE TABLE IF NOT EXISTS habits (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, isArchived INTEGER NOT NULL DEFAULT 0, sortOrder INTEGER NOT NULL DEFAULT 0, createdAt INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS habit_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, habitId INTEGER NOT NULL, dateKey TEXT NOT NULL, FOREIGN KEY(habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE UNIQUE INDEX IF NOT EXISTS index_habit_logs_habitId_dateKey ON habit_logs(habitId, dateKey)",
            "CREATE INDEX IF NOT EXISTS index_habit_logs_dateKey ON habit_logs(dateKey)",
            "CREATE TABLE IF NOT EXISTS canvases (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS canvas_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, canvasId INTEGER NOT NULL, noteId INTEGER NOT NULL, x REAL NOT NULL, y REAL NOT NULL, width REAL NOT NULL, height REAL NOT NULL, color TEXT, zIndex INTEGER NOT NULL, FOREIGN KEY(canvasId) REFERENCES canvases(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(noteId) REFERENCES notes(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX IF NOT EXISTS index_canvas_items_canvasId ON canvas_items(canvasId)",
            "CREATE INDEX IF NOT EXISTS index_canvas_items_noteId ON canvas_items(noteId)",
            "CREATE TABLE IF NOT EXISTS canvas_edges (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, canvasId INTEGER NOT NULL, fromItemId INTEGER NOT NULL, toItemId INTEGER NOT NULL, color TEXT, FOREIGN KEY(canvasId) REFERENCES canvases(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(fromItemId) REFERENCES canvas_items(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(toItemId) REFERENCES canvas_items(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX IF NOT EXISTS index_canvas_edges_canvasId ON canvas_edges(canvasId)",
            "CREATE INDEX IF NOT EXISTS index_canvas_edges_fromItemId ON canvas_edges(fromItemId)",
            "CREATE INDEX IF NOT EXISTS index_canvas_edges_toItemId ON canvas_edges(toItemId)",
            "CREATE UNIQUE INDEX IF NOT EXISTS index_canvas_edges_fromItemId_toItemId ON canvas_edges(fromItemId, toItemId)",
            "CREATE TABLE IF NOT EXISTS templates (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, body TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS subtasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, taskId INTEGER NOT NULL, title TEXT NOT NULL, isCompleted INTEGER NOT NULL, createdAt INTEGER NOT NULL, FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX IF NOT EXISTS index_subtasks_taskId ON subtasks (taskId)"
        )
    }
}
