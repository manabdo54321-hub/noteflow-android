package com.noteflow.app.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * اختبار الـ migration الإلزامي 11 → 12: قاعدة v11 فيها بيانات بتهاجر لـ 12
 * (عمود archivedAt للملاحظات) وكل حاجة قديمة لازم تفضل موجودة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Migration11To12Test {

    private lateinit var context: Context
    private val dbName = "noteflow-migration-11-12.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun createV11Database() {
        val path = context.getDatabasePath(dbName)
        path.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        for (statement in V11_SCHEMA) db.execSQL(statement)
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V11_IDENTITY_HASH')")
        db.execSQL("INSERT INTO notes (id,title,content,createdAt,updatedAt,dailyDate) VALUES (1,'الخطة','مراجعة',1000,1000,NULL)")
        db.execSQL("INSERT INTO notes (id,title,content,createdAt,updatedAt,dailyDate) VALUES (2,'يوميات 3 ديسمبر 2026','نص',2000,2000,'2026-12-03')")
        db.execSQL("INSERT INTO note_links (id,sourceNoteId,targetTitle) VALUES (1,2,'الخطة')")
        db.execSQL("INSERT INTO tasks (id,title,noteId,isCompleted,priority,dueDate,pomodoroCount,createdAt) VALUES (1,'مهمة',2,0,'HIGH',NULL,2,3000)")
        db.execSQL("INSERT INTO tags (id,name,normalizedName,color,usageCount,lastUsedAt,createdAt) VALUES (1,'عمل','عمل','#8A70FF',1,4000,4000)")
        db.execSQL("INSERT INTO goals (id,title,description,isCompleted,progress,targetDate,createdAt) VALUES (1,'هدف','',0,30,NULL,5000)")
        db.execSQL("INSERT INTO habits (id,name,isArchived,sortOrder,createdAt) VALUES (1,'رياضة',0,0,6000)")
        db.execSQL("INSERT INTO habit_logs (id,habitId,dateKey) VALUES (1,1,'2026-12-03')")
        db.execSQL("INSERT INTO canvases (id,title,createdAt,updatedAt) VALUES (1,'لوحتي',7000,7000)")
        db.execSQL("INSERT INTO canvas_items (id,canvasId,noteId,x,y,width,height,color,zIndex) VALUES (1,1,1,0,0,240,120,NULL,0)")
        db.version = 11
        db.close()
    }

    @Test
    fun migratingV11ToV12KeepsAllDataAndAddsArchive() = runBlocking {
        createV11Database()

        val room = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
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

        try {
            assertEquals(AppDatabase.DB_VERSION, room.openHelper.readableDatabase.version)

            val notes = room.noteDao().getAllNotes().first()
            assertEquals("الملاحظات لازم تفضل زي ما هي", 2, notes.size)
            assertEquals("2026-12-03", notes.first { it.id == 2L }.dailyDate)
            assertEquals(listOf("الخطة"), room.noteDao().getLinkTargets(2L))
            assertEquals(1, room.taskDao().getAllTasks().first().size)
            assertEquals(1, room.tagDao().getAllTags().first().size)
            assertEquals(1, room.goalDao().getAllGoals().first().size)

            // العادات اللي كانت موجودة في v10 لسه موجودة
            assertEquals(1, room.habitDao().getActiveHabits().first().size)
            assertEquals(listOf("رياضة"), room.habitDao().completedNamesOn("2026-12-03"))

            // اللوحات اللي كانت موجودة في v10 لسه موجودة
            assertEquals(1, room.canvasDao().observeCanvases().first().size)

            // جدول القوالب الجديد شغال
            val templateId = room.templateDao().insertTemplate(
                com.noteflow.app.features.templates.data.local.TemplateEntity(
                    name = "قالبي",
                    body = "نص",
                    createdAt = 8000,
                    updatedAt = 8000
                )
            )
            assertEquals(1, room.templateDao().count())
            assertEquals("قالبي", room.templateDao().getTemplate(templateId)?.name)

            // جداول اللوحة القديمة شغالة
            val canvasId = room.canvasDao().insertCanvas(
                com.noteflow.app.features.canvas.data.local.CanvasEntity(
                    title = "لوحتي",
                    createdAt = 7000,
                    updatedAt = 7000
                )
            )
            val itemId = room.canvasDao().insertItem(
                com.noteflow.app.features.canvas.data.local.CanvasItemEntity(
                    canvasId = canvasId,
                    noteId = 1,
                    x = 0f,
                    y = 0f,
                    width = 240f,
                    height = 120f
                )
            )
            assertEquals(1, room.canvasDao().items(canvasId).size)
            assertEquals(2L, itemId)

            // عمود الأرشفة الجديد: null في الأول، وبعدين بيشتغل.
            room.noteDao().setArchived(1L, 9000L)
            val archived = room.noteDao().getArchivedNotes().first()
            assertEquals("الملاحظة المؤرشفة لازم تظهر", 1, archived.size)
            assertEquals(1L, archived.first().id)
            room.noteDao().setArchived(1L, null)
            assertEquals(0, room.noteDao().getArchivedNotes().first().size)
        } finally {
            room.close()
        }
    }

    private companion object {
        const val V11_IDENTITY_HASH = "7a1c3e5b9d2f4a6c8e0b1d3f5a7c9e2b"

        val V11_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, dailyDate TEXT)",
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
    }
}
