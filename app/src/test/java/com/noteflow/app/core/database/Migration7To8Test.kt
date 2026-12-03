package com.noteflow.app.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * اختبار الـ migration الإلزامي 7 → 8:
 * قاعدة نسخة 7 فيها ملاحظات ومهام وتاجات وروابط، بتهاجر لـ 8 (عمود dailyDate + فهرس فريد)
 * وكل البيانات لازم تفضل موجودة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Migration7To8Test {

    private lateinit var context: Context
    private val dbName = "noteflow-migration-7-8.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun createV7Database() {
        val path = context.getDatabasePath(dbName)
        path.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        for (statement in V7_SCHEMA) db.execSQL(statement)
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V7_IDENTITY_HASH')")
        db.execSQL("INSERT INTO notes (id,title,content,createdAt,updatedAt) VALUES (1,'الخطة','مراجعة أسبوعية',1000,1000)")
        db.execSQL("INSERT INTO notes (id,title,content,createdAt,updatedAt) VALUES (2,'يوميات','شوف [[الخطة]] بكرة',2000,2000)")
        db.execSQL("INSERT INTO note_links (id,sourceNoteId,targetTitle) VALUES (1,2,'الخطة')")
        db.execSQL("INSERT INTO tasks (id,title,noteId,isCompleted,priority,dueDate,pomodoroCount,createdAt) VALUES (1,'مهمة أولى',2,0,'HIGH',NULL,2,3000)")
        db.execSQL("INSERT INTO tags (id,name,normalizedName,color,usageCount,lastUsedAt,createdAt) VALUES (1,'عمل','عمل','#8A70FF',1,4000,4000)")
        db.execSQL("INSERT INTO note_tag_cross_ref (noteId,tagId) VALUES (2,1)")
        db.execSQL("INSERT INTO goals (id,title,description,isCompleted,progress,targetDate,createdAt) VALUES (1,'هدف','',0,30,NULL,5000)")
        db.version = 7
        db.close()
    }

    @Test
    fun migratingV7ToV8KeepsAllData() = runBlocking {
        createV7Database()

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
            assertEquals("مراجعة أسبوعية", notes.first { it.id == 1L }.content)
            assertNull("الملاحظات القديمة ملهاش يوم", notes.first { it.id == 1L }.dailyDate)

            assertEquals(1, room.taskDao().getAllTasks().first().size)
            assertEquals(1, room.tagDao().getAllTags().first().size)
            assertEquals(listOf(1L), room.tagDao().getTagIdsForNote(2L))
            assertEquals(1, room.goalDao().getAllGoals().first().size)

            assertEquals("الروابط لازم تفضل موجودة", listOf("الخطة"), room.noteDao().getLinkTargets(2L))

            // العمود الجديد شغال والفهرس الفريد بيمنع يومين لنفس اليوم
            val dailyId = room.noteDao().insertNote(
                com.noteflow.app.features.notes.data.local.NoteEntity(
                    title = "يوميات 3 ديسمبر 2026",
                    content = "نص",
                    createdAt = 6000,
                    updatedAt = 6000,
                    dailyDate = "2026-12-03"
                )
            )
            assertEquals("2026-12-03", room.noteDao().getNoteByDailyDate("2026-12-03")!!.dailyDate)
            assertEquals(dailyId, room.noteDao().getNoteByDailyDate("2026-12-03")!!.id)
        } finally {
            room.close()
        }
    }

    private companion object {
        const val V7_IDENTITY_HASH = "41bdd18bd46483b3e1efeb7b89a9082b"

        val V7_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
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
            "CREATE INDEX IF NOT EXISTS index_note_links_targetTitle ON note_links(targetTitle)"
        )
    }
}
