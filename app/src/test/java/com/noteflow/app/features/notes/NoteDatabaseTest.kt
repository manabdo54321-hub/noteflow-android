package com.noteflow.app.features.notes

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.notes.data.local.NoteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** اختبارات قاعدة البيانات الحقيقية (Room + SQLite) من غير جهاز. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoteDatabaseTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun note(title: String, content: String, at: Long = 1_000L) =
        NoteEntity(title = title, content = content, createdAt = at, updatedAt = at)

    @Test
    fun saveAndReadNote() = runBlocking {
        val id = db.noteDao().insertNote(note("ملاحظة أولى", "محتوى عربي #عمل"))
        val loaded = db.noteDao().getNoteById(id)

        assertNotNull(loaded)
        assertEquals("ملاحظة أولى", loaded!!.title)
        assertEquals("محتوى عربي #عمل", loaded.content)
    }

    @Test
    fun searchFindsTitleAndContent() = runBlocking {
        db.noteDao().insertNote(note("خطة المشروع", "بنود البداية"))
        db.noteDao().insertNote(note("يوميات", "اتكلمت عن المشروع النهاردة"))

        val byTitle = db.noteDao().searchNotes("خطة").first()
        val byContent = db.noteDao().searchNotes("المشروع").first()

        assertEquals(1, byTitle.size)
        assertEquals("خطة المشروع", byTitle.first().title)
        assertEquals(2, byContent.size)
    }

    @Test
    fun noteSurvivesDatabaseReopen() = runBlocking {
        val file = File(context.cacheDir, "noteflow-persist-test.db")
        if (file.exists()) file.delete()

        val first = Room.databaseBuilder(context, AppDatabase::class.java, file.absolutePath)
            .allowMainThreadQueries().build()
        val id = first.noteDao().insertNote(note("ملاحظة قبل الإغلاق", "لازم تفضل بعد إعادة الفتح"))
        first.close()

        val reopened = Room.databaseBuilder(context, AppDatabase::class.java, file.absolutePath)
            .allowMainThreadQueries().build()
        val loaded = reopened.noteDao().getNoteById(id)
        val all = reopened.noteDao().getAllNotes().first()
        reopened.close()

        assertNotNull("الملاحظة ضاعت بعد إعادة فتح القاعدة", loaded)
        assertEquals("ملاحظة قبل الإغلاق", loaded!!.title)
        assertEquals(1, all.size)
        assertTrue(file.exists())
    }
}
