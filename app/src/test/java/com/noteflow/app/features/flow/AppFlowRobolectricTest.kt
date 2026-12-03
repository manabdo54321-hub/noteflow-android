package com.noteflow.app.features.flow

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.ai.data.AiAction
import com.noteflow.app.features.ai.data.AiActionExecutor
import com.noteflow.app.features.backup.NotesBackupManager
import com.noteflow.app.features.goals.data.repository.GoalRepositoryImpl
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.notes.presentation.templates.MarkdownTemplates
import com.noteflow.app.features.tags.data.repository.TagRepositoryImpl
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import com.noteflow.app.features.tasks.domain.model.Task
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * دورة كاملة على قاعدة بيانات حقيقية: قالب + نسخة احتياطية تصدير/استيراد + تأكيد حذف الـ AI.
 * من غير محاكي ومن غير جهاز.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppFlowRobolectricTest {

    /** بيربط Uri بملف حقيقي جوه الـ ContentResolver بتاع Robolectric — من غير SAF حقيقي. */
    private fun registerOutput(file: File): ContentResolver {
        val resolver = context.contentResolver
        Shadows.shadowOf(resolver).registerOutputStream(Uri.fromFile(file), FileOutputStream(file))
        return resolver
    }

    private fun registerInput(file: File) {
        Shadows.shadowOf(context.contentResolver)
            .registerInputStream(Uri.fromFile(file), FileInputStream(file))
    }

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var tagRepository: TagRepositoryImpl
    private lateinit var noteRepository: NoteRepository
    private lateinit var taskRepository: TaskRepository
    private lateinit var goalRepository: GoalRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        tagRepository = TagRepositoryImpl(db.tagDao())
        noteRepository = NoteRepository(db.noteDao(), tagRepository)
        taskRepository = TaskRepository(db.taskDao(), db.subtaskDao(), tagRepository)
        goalRepository = GoalRepositoryImpl(db.goalDao(), tagRepository)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun appendTemplateToSavedNote() = runBlocking {
        val id = noteRepository.saveNote(Note(title = "ملاحظة", content = ""))
        val template = MarkdownTemplates.byId("meeting")!!
        val merged = MarkdownTemplates.appendTo(
            noteRepository.getAllNotes().first().first().content,
            MarkdownTemplates.render(template, "3 ديسمبر 2026")
        )
        noteRepository.saveNote(Note(id = id, title = "ملاحظة", content = merged))

        val saved = noteRepository.getAllNotes().first().first()
        assertTrue(saved.content.contains("اجتماع"))
        assertTrue(saved.content.contains("3 ديسمبر 2026"))
        assertTrue(saved.content.contains("القرارات"))
    }

    @Test
    fun backupExportImportRoundTrip() = runBlocking {
        noteRepository.saveNote(Note(title = "ملاحظة أولى", content = "محتوى #عمل"))
        taskRepository.saveTask(Task(title = "مهمة أولى"))

        val file = File(context.cacheDir, "noteflow-backup-test.zip")
        if (file.exists()) file.delete()
        val resolver = registerOutput(file)
        val manager = NotesBackupManager(noteRepository, taskRepository, goalRepository)

        val exported = manager.exportToZip(resolver, Uri.fromFile(file))
        assertEquals(1, exported.notes)
        assertEquals(1, exported.tasks)
        assertTrue("ملف النسخة الاحتياطية مش موجود", file.exists() && file.length() > 0)

        val db2 = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        val tag2 = TagRepositoryImpl(db2.tagDao())
        val note2 = NoteRepository(db2.noteDao(), tag2)
        val manager2 = NotesBackupManager(note2, TaskRepository(db2.taskDao(), db2.subtaskDao(), tag2), GoalRepositoryImpl(db2.goalDao(), tag2))

        registerInput(file)
        val imported = manager2.importFromZip(resolver, Uri.fromFile(file))
        val notes = note2.getAllNotes().first()
        db2.close()

        assertEquals(1, imported.notes)
        assertEquals(1, imported.tasks)
        assertEquals(1, notes.size)
        assertEquals("ملاحظة أولى", notes.first().title)
        assertTrue(notes.first().content.contains("#عمل"))
    }

    @Test
    fun aiDeleteNeedsConfirmation() = runBlocking {
        taskRepository.saveTask(Task(title = "اشتري لبن"))
        val vegetables = taskRepository.saveTask(Task(title = "اشتري خضار"))
        val executor = AiActionExecutor(taskRepository, noteRepository)

        val message = executor.execute(AiAction.DeleteTask("اشتري"))

        assertEquals("مفيش حذف قبل التأكيد", 2, taskRepository.getAllTasks().first().size)
        assertTrue("الرسالة لازم تقول فيه أكتر من عنصر", message.contains("2"))
        val pending = executor.pendingDelete.value
        assertNotNull(pending)
        assertEquals(2, pending!!.candidates.size)

        val result = executor.confirmPendingDelete(vegetables)

        val remaining = taskRepository.getAllTasks().first()
        assertEquals(1, remaining.size)
        assertEquals("اشتري لبن", remaining.first().title)
        assertNull("الحذف المستني لازم يتشال بعد التنفيذ", executor.pendingDelete.value)
        assertTrue(result.contains("اشتري خضار"))
    }

    @Test
    fun cancelDeleteKeepsItems() = runBlocking {
        taskRepository.saveTask(Task(title = "اشتري لبن"))
        val executor = AiActionExecutor(taskRepository, noteRepository)

        executor.execute(AiAction.DeleteTask("لبن"))
        assertNotNull(executor.pendingDelete.value)

        executor.cancelPendingDelete()

        assertNull(executor.pendingDelete.value)
        assertEquals(1, taskRepository.getAllTasks().first().size)
    }

    @Test
    fun aiCompleteNeedsConfirmation() = runBlocking {
        taskRepository.saveTask(Task(title = "اشتري لبن"))
        val vegetables = taskRepository.saveTask(Task(title = "اشتري خضار"))
        val executor = AiActionExecutor(taskRepository, noteRepository)

        val message = executor.execute(AiAction.CompleteTask("اشتري"))

        assertEquals("مفيش مهمة اتعلّمت كمكتملة قبل التأكيد", 0, taskRepository.getAllTasks().first().count { it.isCompleted })
        assertTrue("الرسالة لازم تقول فيه أكتر من مهمة", message.contains("2"))
        val pending = executor.pendingComplete.value
        assertNotNull(pending)
        assertEquals(2, pending!!.size)

        val result = executor.confirmPendingComplete(vegetables)

        val completed = taskRepository.getAllTasks().first().filter { it.isCompleted }
        assertEquals(1, completed.size)
        assertEquals("اشتري خضار", completed.first().title)
        assertNull(executor.pendingComplete.value)
        assertTrue(result.contains("اشتري خضار"))
    }

    @Test
    fun aiCancelCompleteKeepsTasksActive() = runBlocking {
        taskRepository.saveTask(Task(title = "اشتري لبن"))
        val executor = AiActionExecutor(taskRepository, noteRepository)

        executor.execute(AiAction.CompleteTask("لبن"))
        assertNotNull(executor.pendingComplete.value)

        executor.cancelPendingComplete()

        assertNull(executor.pendingComplete.value)
        assertEquals(0, taskRepository.getAllTasks().first().count { it.isCompleted })
    }
}
