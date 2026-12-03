package com.noteflow.app.features.templates

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.templates.data.repository.TemplateRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TemplateRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: TemplateRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TemplateRepository(db.templateDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addingATemplateStoresIt() = runBlocking {
        val id = repository.add("اجتماع", "## اجتماع\n- [ ]", now = 1000L)
        assertNotNull(id)
        val stored = repository.template(id!!)
        assertEquals("اجتماع", stored?.name)
        assertEquals("## اجتماع\n- [ ]", stored?.body)
    }

    @Test
    fun blankNameIsRejected() = runBlocking {
        assertNull(repository.add("   ", "نص", now = 1000L))
        assertEquals(0, db.templateDao().count())
    }

    @Test
    fun blankBodyIsRejected() = runBlocking {
        assertNull(repository.add("اسم", "   ", now = 1000L))
        assertEquals(0, db.templateDao().count())
    }

    @Test
    fun editingATemplateChangesItsText() = runBlocking {
        val id = repository.add("قديم", "نص قديم", now = 1000L)!!
        assertTrue(repository.update(id, "جديد", "نص جديد", now = 2000L))
        val stored = repository.template(id)
        assertEquals("جديد", stored?.name)
        assertEquals("نص جديد", stored?.body)
    }

    @Test
    fun editingAMissingTemplateFails() = runBlocking {
        assertFalse(repository.update(999L, "اسم", "نص", now = 1000L))
    }

    @Test
    fun deletingATemplateRemovesIt() = runBlocking {
        val id = repository.add("مؤقت", "نص", now = 1000L)!!
        repository.delete(id)
        assertNull(repository.template(id))
        assertTrue(repository.all().isEmpty())
    }

    @Test
    fun newestTemplatesComeFirst() = runBlocking {
        repository.add("أول", "نص", now = 1000L)
        repository.add("تاني", "نص", now = 2000L)
        val list = repository.templates().first()
        assertEquals("تاني", list.first().name)
    }

    @Test
    fun namesAndBodiesAreTrimmed() = runBlocking {
        val id = repository.add("  اسم  ", "  نص  ", now = 1000L)!!
        val stored = repository.template(id)
        assertEquals("اسم", stored?.name)
        assertEquals("نص", stored?.body)
    }
}
