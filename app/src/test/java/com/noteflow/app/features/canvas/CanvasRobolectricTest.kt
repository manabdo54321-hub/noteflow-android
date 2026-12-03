package com.noteflow.app.features.canvas

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.canvas.data.local.CanvasItemEntity
import com.noteflow.app.features.canvas.data.repository.CanvasRepository
import com.noteflow.app.features.notes.data.local.NoteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CanvasRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: CanvasRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CanvasRepository(db.canvasDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun insertNote(title: String): Long =
        db.noteDao().insertNote(NoteEntity(title = title, content = "نص", createdAt = 1L, updatedAt = 1L))

    @Test
    fun defaultCanvasIsCreatedOnce() = runBlocking {
        val first = repository.defaultCanvas(now = 1000L)
        val second = repository.defaultCanvas(now = 2000L)
        assertEquals(first, second)
        assertNotNull(repository.canvas(first))
    }

    @Test
    fun addingANotePlacesACardOnTheCanvas() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        val noteId = insertNote("الخطة")

        assertTrue(repository.addNote(canvasId, noteId, now = 1000L))

        val items = repository.items(canvasId).first()
        assertEquals(1, items.size)
        assertEquals(noteId, items.first().noteId)
        assertEquals(CanvasRepository.DEFAULT_ITEM_WIDTH, items.first().width, 0.001f)
    }

    @Test
    fun theSameNoteIsNotAddedTwice() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        val noteId = insertNote("الخطة")

        assertTrue(repository.addNote(canvasId, noteId, now = 1000L))
        assertFalse(repository.addNote(canvasId, noteId, now = 1000L))
        assertEquals(1, repository.items(canvasId).first().size)
    }

    @Test
    fun movingACardPersistsTheNewPosition() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        val noteId = insertNote("الخطة")
        repository.addNote(canvasId, noteId, now = 1000L)
        val item = repository.items(canvasId).first().first()

        repository.moveItem(item.id, 240f, 192f)

        val moved = repository.items(canvasId).first().first()
        assertEquals(240f, moved.x, 0.001f)
        assertEquals(192f, moved.y, 0.001f)
    }

    @Test
    fun connectingTwoCardsCreatesOneEdge() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        val a = repository.addNote(canvasId, insertNote("أ"), now = 1000L)
        val b = repository.addNote(canvasId, insertNote("ب"), now = 1000L)
        val items = repository.items(canvasId).first()

        assertTrue(a && b)
        assertTrue(repository.connect(canvasId, items[0].id, items[1].id, now = 1000L))
        assertFalse(repository.connect(canvasId, items[0].id, items[1].id, now = 1000L))
        assertFalse(repository.connect(canvasId, items[0].id, items[0].id, now = 1000L))
        assertEquals(1, repository.edges(canvasId).first().size)
    }

    @Test
    fun deletingACardRemovesItsEdges() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        repository.addNote(canvasId, insertNote("أ"), now = 1000L)
        repository.addNote(canvasId, insertNote("ب"), now = 1000L)
        val items = repository.items(canvasId).first()
        repository.connect(canvasId, items[0].id, items[1].id, now = 1000L)

        repository.deleteItem(items[0].id)

        assertEquals(1, repository.items(canvasId).first().size)
        assertEquals(0, repository.edges(canvasId).first().size)
    }

    @Test
    fun deletingTheNoteRemovesItsCard() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        val noteId = insertNote("الخطة")
        repository.addNote(canvasId, noteId, now = 1000L)
        assertEquals(1, repository.items(canvasId).first().size)

        db.noteDao().deleteNote(NoteEntity(id = noteId, title = "الخطة", content = "نص", createdAt = 1L, updatedAt = 1L))

        assertEquals(0, repository.items(canvasId).first().size)
    }

    @Test
    fun noteTitlesComeBackForTheCards() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        val noteId = insertNote("الخطة")
        repository.addNote(canvasId, noteId, now = 1000L)

        val titles = repository.noteTitles(canvasId).associate { it.noteId to it.title }

        assertEquals("الخطة", titles[noteId])
    }

    @Test
    fun cardCoordinatesAreStoredAsFloats() = runBlocking {
        val canvasId = repository.defaultCanvas(now = 1000L)
        val noteId = insertNote("الخطة")
        db.canvasDao().insertItem(
            CanvasItemEntity(
                canvasId = canvasId,
                noteId = noteId,
                x = 12.5f,
                y = 33.25f,
                width = 240f,
                height = 120f
            )
        )
        val item = repository.items(canvasId).first().first()
        assertEquals(12.5f, item.x, 0.0001f)
        assertEquals(33.25f, item.y, 0.0001f)
    }
}
