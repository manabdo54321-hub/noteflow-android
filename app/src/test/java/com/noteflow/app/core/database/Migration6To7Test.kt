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
 * اختبار الـ migration الإلزامي 6 → 7:
 * بيفتح قاعدة نسخة 6 فيها ملاحظات ومهام وتاجات وأهداف وجلسات ومحادثات AI،
 * بيهاجرها لـ 7 بالـ migration الحقيقي، وبيتأكد إن كل البيانات لسه موجودة
 * وإن روابط الملاحظات القديمة اتعملها backfill صح.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Migration6To7Test {

    private lateinit var context: Context
    private val dbName = "noteflow-migration-6-7.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    /** بتبني ملف قاعدة فعلي بنسخة 6 بنفس الـ DDL اللي Room كان بيولّده لنسخة 6. */
    private fun createV6Database() {
        val path = context.getDatabasePath(dbName)
        path.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        for (statement in V6_SCHEMA) db.execSQL(statement)
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$V6_IDENTITY_HASH')")
        db.execSQL("INSERT INTO notes (id,title,content,createdAt,updatedAt) VALUES (1,'الخطة','مراجعة أسبوعية',1000,1000)")
        db.execSQL("INSERT INTO notes (id,title,content,createdAt,updatedAt) VALUES (2,'يوميات','شوف [[الخطة]] بكرة',2000,2000)")
        db.execSQL("INSERT INTO tasks (id,title,noteId,isCompleted,priority,dueDate,pomodoroCount,createdAt) VALUES (1,'مهمة أولى',2,0,'HIGH',NULL,2,3000)")
        db.execSQL("INSERT INTO tags (id,name,normalizedName,color,usageCount,lastUsedAt,createdAt) VALUES (1,'عمل','عمل','#8A70FF',1,4000,4000)")
        db.execSQL("INSERT INTO note_tag_cross_ref (noteId,tagId) VALUES (2,1)")
        db.execSQL("INSERT INTO goals (id,title,description,isCompleted,progress,targetDate,createdAt) VALUES (1,'هدف','',0,30,NULL,5000)")
        db.execSQL("INSERT INTO sessions (id,taskId,startTime,endTime,durationMinutes,isWorkSession) VALUES (1,1,6000,7500,25,1)")
        db.execSQL("INSERT INTO ai_chats (id,role,text,createdAt) VALUES (1,'user','سؤال قديم',8000)")
        db.version = 6
        db.close()
    }

    @Test
    fun migratingV6ToV7KeepsAllDataAndBackfillsLinks() = runBlocking {
        createV6Database()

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

            val tasks = room.taskDao().getAllTasks().first()
            assertEquals(1, tasks.size)
            assertEquals("مهمة أولى", tasks.first().title)
            assertEquals(2L, tasks.first().noteId)

            val tags = room.tagDao().getAllTags().first()
            assertEquals(1, tags.size)
            assertEquals("عمل", tags.first().name)
            assertEquals(listOf(1L), room.tagDao().getTagIdsForNote(2L))

            assertEquals(1, room.goalDao().getAllGoals().first().size)
            assertEquals(1, room.sessionDao().getAllSessions().first().size)
            assertEquals(1, room.aiChatDao().getAllChats().size)

            // الروابط القديمة اتعملها backfill من نص الملاحظات
            assertEquals(listOf("الخطة"), room.noteDao().getLinkTargets(2L))
            val backlinks = room.noteDao().getBacklinks("الخطة", 1L).first()
            assertEquals(1, backlinks.size)
            assertEquals(2L, backlinks.first().id)
        } finally {
            room.close()
        }
    }

    private companion object {
        const val V6_IDENTITY_HASH = "210cbce1b463440add4cc24183b22878"

        val V6_SCHEMA = listOf(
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
            "CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, isCompleted INTEGER NOT NULL, progress INTEGER NOT NULL, targetDate INTEGER, createdAt INTEGER NOT NULL)"
        )
    }
}
