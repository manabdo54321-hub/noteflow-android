package com.noteflow.app.features.notes

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.DailyNoteDates
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.tags.data.repository.TagRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** ملاحظة اليوم على قاعدة بيانات حقيقية: إنشاء، فتح تاني، تبني التاريخ، وربط ملاحظة قديمة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DailyNoteRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = NoteRepository(db.noteDao(), TagRepositoryImpl(db.tagDao()))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun createsTodayNoteFromJournalTemplate() = runBlocking {
        val key = "2026-12-03"
        val id = repository.getOrCreateDailyNote(key)

        assertTrue(id > 0L)
        val note = repository.getNoteById(id)!!
        assertEquals("يوميات 3 ديسمبر 2026", note.title)
        assertEquals(key, note.dailyDate)
        assertTrue("لازم يتبني من قالب يوميات", note.content.contains("إيه اللي حصل"))
        assertTrue("لازم التاريخ يتحط في القالب", note.content.contains("3 ديسمبر 2026"))
    }

    @Test
    fun openingSameDayTwiceReturnsSameNote() = runBlocking {
        val first = repository.getOrCreateDailyNote("2026-12-03")
        val second = repository.getOrCreateDailyNote("2026-12-03")
        assertEquals(first, second)
        assertEquals(1, repository.getAllNotes().first().size)
    }

    @Test
    fun differentDaysAreDifferentNotes() = runBlocking {
        val today = repository.getOrCreateDailyNote("2026-12-03")
        val yesterday = repository.getOrCreateDailyNote("2026-12-02")
        assertTrue(today != yesterday)
        assertEquals("يوميات 2 ديسمبر 2026", repository.getNoteById(yesterday)!!.title)
    }

    @Test
    fun existingNoteWithSameTitleIsAdopted() = runBlocking {
        val existingId = repository.saveNote(Note(title = "يوميات 3 ديسمبر 2026", content = "نص قديم"))
        assertNull(repository.getNoteById(existingId)!!.dailyDate)

        val opened = repository.getOrCreateDailyNote("2026-12-03")

        assertEquals("لازم يفتح نفس الملاحظة مش نسخة جديدة", existingId, opened)
        assertEquals("2026-12-03", repository.getNoteById(existingId)!!.dailyDate)
        assertEquals("نص قديم", repository.getNoteById(existingId)!!.content)
    }

    @Test
    fun findDailyNoteReturnsNullWhenMissing() = runBlocking {
        assertNull(repository.findDailyNote("2026-12-03"))
        val id = repository.getOrCreateDailyNote("2026-12-03")
        assertNotNull(repository.findDailyNote("2026-12-03"))
        assertEquals(id, repository.findDailyNote("2026-12-03")!!.id)
    }

    @Test
    fun dailyNoteKeepsWorkingWithBacklinks() = runBlocking {
        val dailyId = repository.getOrCreateDailyNote("2026-12-03")
        val dailyTitle = repository.getNoteById(dailyId)!!.title
        repository.saveNote(Note(title = "أفكار", content = "شوف [[$dailyTitle]] النهاردة"))

        val backlinks = repository.getBacklinks(dailyTitle, dailyId).first()
        assertEquals(listOf("أفكار"), backlinks.map { it.title })
        assertEquals(DailyNoteDates.titleOf("2026-12-03"), dailyTitle)
    }
}
