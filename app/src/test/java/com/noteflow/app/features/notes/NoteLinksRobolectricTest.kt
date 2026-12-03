package com.noteflow.app.features.notes

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.tags.data.repository.TagRepositoryImpl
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
 * الروابط الحقيقية على قاعدة بيانات SQLite: بتتكتب عند الحفظ، بتتحدّث عند التعديل،
 * بتتشال عند الحذف، ونتيجتها نفس نتيجة الاستعلام النصي القديم.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoteLinksRobolectricTest {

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

    private fun titlesLinkingTo(title: String, noteId: Long): List<String> = runBlocking {
        repository.getBacklinks(title, noteId).first().map { it.title }
    }

    /** نفس منطق الاستعلام القديم بالحرف، للمقارنة. */
    private fun legacyLikeBacklinks(title: String, noteId: Long): List<Long> {
        val cursor = db.openHelper.readableDatabase.query(
            "SELECT id FROM notes WHERE content LIKE '%[[' || ? || ']]%' AND id != ? ORDER BY updatedAt DESC",
            arrayOf<Any>(title, noteId)
        )
        val ids = mutableListOf<Long>()
        cursor.use {
            while (it.moveToNext()) ids.add(it.getLong(0))
        }
        return ids
    }

    @Test
    fun saveNoteWritesLinks() = runBlocking {
        val target = repository.saveNote(Note(title = "الخطة", content = ""))
        repository.saveNote(Note(title = "يوميات", content = "النهاردة شوفت [[الخطة]] و[[المشروع]]"))

        assertEquals(listOf("يوميات"), titlesLinkingTo("الخطة", target))
        assertEquals(2, db.noteDao().getLinkTargets(2L).size)
    }

    @Test
    fun editingNoteReplacesOldLinks() = runBlocking {
        val target = repository.saveNote(Note(title = "الخطة", content = ""))
        val source = repository.saveNote(Note(title = "يوميات", content = "[[الخطة]]"))
        assertEquals(listOf("يوميات"), titlesLinkingTo("الخطة", target))

        repository.saveNote(Note(id = source, title = "يوميات", content = "مفيش روابط خلاص"))

        assertTrue(titlesLinkingTo("الخطة", target).isEmpty())
        assertTrue(db.noteDao().getLinkTargets(source).isEmpty())
    }

    @Test
    fun deletingNoteRemovesItsLinks() = runBlocking {
        val target = repository.saveNote(Note(title = "الخطة", content = ""))
        val source = repository.saveNote(Note(title = "يوميات", content = "[[الخطة]]"))
        val saved = repository.getNoteById(source)!!
        assertEquals(listOf("يوميات"), titlesLinkingTo("الخطة", target))

        repository.deleteNote(saved)

        assertTrue(titlesLinkingTo("الخطة", target).isEmpty())
    }

    @Test
    fun noteLinkingToItselfIsNotABacklink() = runBlocking {
        val id = repository.saveNote(Note(title = "الخطة", content = "[[الخطة]]"))
        assertTrue(titlesLinkingTo("الخطة", id).isEmpty())
    }

    @Test
    fun linksInsideCodeBlocksAreIgnored() = runBlocking {
        val target = repository.saveNote(Note(title = "الخطة", content = ""))
        repository.saveNote(Note(title = "كود", content = "```\n[[الخطة]]\n```\n"))
        assertTrue(titlesLinkingTo("الخطة", target).isEmpty())
    }

    @Test
    fun newLinksMatchLegacyLikeQuery() = runBlocking {
        val plan = repository.saveNote(Note(title = "الخطة", content = ""))
        val daily = repository.saveNote(Note(title = "يوميات", content = "شوف [[الخطة]] بكرة"))
        repository.saveNote(Note(title = "عشوائي", content = "مفيش حاجة"))

        val fromLinks = repository.getBacklinks("الخطة", plan).first().map { it.id }.sorted()
        val fromLike = legacyLikeBacklinks("الخطة", plan).sorted()

        assertEquals("النتيجة لازم تبقى نفس الاستعلام القديم على نفس البيانات", fromLike, fromLinks)
        assertTrue("لازم يلاقي الملاحظة اللي فيها الرابط", fromLinks.size == 1)
        assertTrue(fromLinks.contains(daily))
    }

    @Test
    fun aliasLinkCountsAsReferenceToTheTarget() = runBlocking {
        val plan = repository.saveNote(Note(title = "الخطة", content = ""))
        repository.saveNote(Note(title = "أفكار", content = "[[الخطة|الخطة الكبيرة]]"))
        assertEquals(listOf("أفكار"), titlesLinkingTo("الخطة", plan))
    }
}
