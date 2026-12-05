package com.noteflow.app.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * اختبار ترحيل حقيقي على الجهاز: بيعمل ملف قاعدة بيانات قديم (v12 أو v13) بـSQL مباشر،
 * بيفتحه بـRoom الحالي (v14) عشان الترحيلات تشتغل فعليًا على الجهاز، وبيتأكد إن البيانات سليمة
 * والأعمدة/الجداول الجديدة موجودة. Test Lab مش بيعمل upgrade فوق نسخة قديمة، فالاختبار ده
 * هو الطريقة الوحيدة نتأكد بيها إن الترقية مش بتكسر بيانات حد.
 */
@RunWith(AndroidJUnit4::class)
class MigrationOnDeviceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        context.deleteDatabase(DB_V12)
        context.deleteDatabase(DB_V13)
    }

    private fun createDatabase(name: String, version: Int, schema: List<String>) {
        context.deleteDatabase(name)
        val path = context.getDatabasePath(name)
        path.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        for (statement in schema) db.execSQL(statement)
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'device-$version')")
        db.execSQL("INSERT INTO notes (id,title,content,createdAt,updatedAt,dailyDate,archivedAt) VALUES (1,'الخطة','مراجعة',1000,1000,NULL,NULL)")
        db.execSQL("INSERT INTO tags (id,name,normalizedName,color,usageCount,lastUsedAt,createdAt) VALUES (1,'عمل','عمل','#8A70FF',1,4000,4000)")
        if (version == 12) {
            db.execSQL("INSERT INTO tasks (id,title,noteId,isCompleted,priority,dueDate,pomodoroCount,createdAt) VALUES (1,'مهمة قديمة',1,0,'HIGH',NULL,2,3000)")
        } else {
            db.execSQL("INSERT INTO tasks (id,title,noteId,isCompleted,priority,dueDate,pomodoroCount,createdAt,estimatedPomodoros) VALUES (1,'مهمة متكررة',1,0,'HIGH',NULL,2,3000,3)")
            db.execSQL("INSERT INTO subtasks (id,taskId,title,isCompleted,createdAt) VALUES (1,1,'خطوة قديمة',0,5000)")
        }
        db.version = version
        db.close()
    }

    private fun openCurrent(name: String) = Room.databaseBuilder(context, AppDatabase::class.java, name)
        .addMigrations(
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10,
            AppDatabase.MIGRATION_10_11,
            AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13,
            AppDatabase.MIGRATION_13_14,
                AppDatabase.MIGRATION_14_15
        )
        .allowMainThreadQueries()
        .build()

    @Test
    fun migratingFrom12To14OnDeviceKeepsData() = runBlocking {
        createDatabase(DB_V12, 12, V12_SCHEMA)
        val room = openCurrent(DB_V12)
        try {
            assertEquals(AppDatabase.DB_VERSION, room.openHelper.readableDatabase.version)

            val notes = room.noteDao().getAllNotes().first()
            assertEquals("الملاحظة القديمة لازم تفضل", 1, notes.size)
            assertEquals("الخطة", notes.first().title)

            val task = room.taskDao().getTaskById(1L)
            assertNotNull("المهمة القديمة لازم تفضل", task)
            assertEquals("مهمة قديمة", task!!.title)
            assertEquals(2, task.pomodoroCount)
            assertEquals("التقدير الافتراضي لازم يكون صفر", 0, task.estimatedPomodoros)
            assertEquals("التكرار الافتراضي لازم يكون NONE", "NONE", task.recurrence)

            assertEquals("الوسم القديم لازم يفضل", 1, room.tagDao().getAllTags().first().size)

            val stepId = room.subtaskDao().insert(
                com.noteflow.app.features.tasks.data.local.SubtaskEntity(taskId = 1L, title = "خطوة", createdAt = 6000)
            )
            assertTrue("جدول الخطوات الفرعية لازم يكون شغال", stepId > 0L)
            assertEquals(1, room.subtaskDao().getForTask(1L).first().size)

            room.taskDao().updateTask(task.copy(estimatedPomodoros = 5, recurrence = "DAILY"))
            val updated = room.taskDao().getTaskById(1L)!!
            assertEquals(5, updated.estimatedPomodoros)
            assertEquals("DAILY", updated.recurrence)
        } finally {
            room.close()
        }
    }

    @Test
    fun migratingFrom13To14OnDeviceKeepsData() = runBlocking {
        createDatabase(DB_V13, 13, V13_SCHEMA)
        val room = openCurrent(DB_V13)
        try {
            assertEquals(AppDatabase.DB_VERSION, room.openHelper.readableDatabase.version)

            val task = room.taskDao().getTaskById(1L)
            assertNotNull(task)
            assertEquals("مهمة متكررة", task!!.title)
            assertEquals(3, task.estimatedPomodoros)
            assertEquals("NONE", task.recurrence)
            assertEquals("الخطوة القديمة لازم تفضل", 1, room.subtaskDao().getForTask(1L).first().size)
            assertEquals(1, room.noteDao().getAllNotes().first().size)
            assertEquals(1, room.tagDao().getAllTags().first().size)
        } finally {
            room.close()
        }
    }

    private companion object {
        const val DB_V12 = "noteflow-device-migration-12.db"
        const val DB_V13 = "noteflow-device-migration-13.db"

        val V12_SCHEMA = listOf(


            "CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, dailyDate TEXT, archivedAt INTEGER)",
            "CREATE UNIQUE INDEX IF NOT EXISTS index_notes_dailyDate ON notes (dailyDate)",
            "CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, noteId INTEGER, isCompleted INTEGER NOT NULL, priority TEXT NOT NULL, dueDate INTEGER, pomodoroCount INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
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
            "CREATE TABLE IF NOT EXISTS templates (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, body TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
        )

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
