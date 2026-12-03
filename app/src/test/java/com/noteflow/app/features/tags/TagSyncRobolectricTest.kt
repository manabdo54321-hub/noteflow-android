package com.noteflow.app.features.tags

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

/** مزامنة التاجات عبر الـ repository الحقيقي وقاعدة بيانات حقيقية. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TagSyncRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var tagRepository: TagRepositoryImpl
    private lateinit var noteRepository: NoteRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        tagRepository = TagRepositoryImpl(db.tagDao())
        noteRepository = NoteRepository(db.noteDao(), tagRepository)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun savingNoteLinksTags() = runBlocking {
        val id = noteRepository.saveNote(
            Note(title = "خطة", content = "محتوى فيه #عمل و #دراسة")
        )

        val tags = tagRepository.getTagsForNote(id).first().map { it.name }.toSet()
        assertEquals(setOf("عمل", "دراسة"), tags)
    }

    @Test
    fun resavingDoesNotInflateUsage() = runBlocking {
        val note = Note(title = "خطة", content = "محتوى فيه #عمل")
        val id = noteRepository.saveNote(note)

        noteRepository.saveNote(note.copy(id = id))
        noteRepository.saveNote(note.copy(id = id))

        val work = tagRepository.getAllTags().first().first { it.name == "عمل" }
        assertEquals("عدّاد الاستخدام لازم يفضل ١", 1, work.usageCount)
    }

    @Test
    fun changingTagsReplacesLinks() = runBlocking {
        val note = Note(title = "خطة", content = "محتوى فيه #عمل")
        val id = noteRepository.saveNote(note)
        noteRepository.saveNote(note.copy(id = id, content = "محتوى فيه #سفر"))

        val tags = tagRepository.getTagsForNote(id).first().map { it.name }.toSet()
        assertEquals(setOf("سفر"), tags)
        assertTrue(tagRepository.getAllTags().first().any { it.name == "سفر" })
    }
}
