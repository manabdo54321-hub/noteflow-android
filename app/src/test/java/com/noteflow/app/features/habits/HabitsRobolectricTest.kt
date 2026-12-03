package com.noteflow.app.features.habits

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.habits.data.repository.HabitRepository
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.tags.data.repository.TagRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** العادات على قاعدة بيانات SQLite حقيقية: إضافة، تعليم/إلغاء، سلسلة، ونسبة الأسبوع. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HabitsRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var habits: HabitRepository
    private lateinit var notes: NoteRepository

    private val today = "2026-12-03"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        habits = HabitRepository(db.habitDao())
        notes = NoteRepository(db.noteDao(), TagRepositoryImpl(db.tagDao()))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun addsHabitAndListsIt() = runBlocking {
        val id = habits.addHabit("رياضة")
        assertTrue(id > 0L)
        assertEquals(listOf("رياضة"), habits.getActiveHabits().first().map { it.name })
    }

    @Test
    fun blankNameIsRejected() = runBlocking {
        assertEquals(0L, habits.addHabit("   "))
        assertTrue(habits.getActiveHabits().first().isEmpty())
    }

    @Test
    fun toggleMarksAndUnmarks() = runBlocking {
        val id = habits.addHabit("قراءة")
        assertTrue(habits.toggle(id, today))
        assertTrue(habits.isDone(id, today))
        assertFalse(habits.toggle(id, today))
        assertFalse(habits.isDone(id, today))
    }

    @Test
    fun doneDatesFeedStreakAndWeeklyRate() = runBlocking {
        val id = habits.addHabit("رياضة")
        habits.toggle(id, "2026-12-01")
        habits.toggle(id, "2026-12-02")
        habits.toggle(id, today)

        val done = habits.doneDates(id)
        assertEquals(3, com.noteflow.app.features.habits.domain.HabitStats.streak(done, today))
        assertEquals(42, com.noteflow.app.features.habits.domain.HabitStats.weeklyRate(done, today))
    }

    @Test
    fun archivingHidesHabit() = runBlocking {
        val id = habits.addHabit("رياضة")
        habits.archiveHabit(id)
        assertTrue(habits.getActiveHabits().first().isEmpty())
    }

    @Test
    fun completedHabitsAppearInDailyNoteWithoutTouchingUserText() = runBlocking {
        val noteId = notes.getOrCreateDailyNote(today)
        val before = notes.getNoteById(noteId)!!
        notes.saveNote(before.copy(content = before.content + "\n\nكتبت ده بنفسي"))

        val sport = habits.addHabit("رياضة")
        habits.toggle(sport, today)
        val names = habits.completedNamesOn(today)
        notes.applyHabitSummary(today, names)

        val after = notes.getNoteById(noteId)!!
        assertTrue("نص المستخدم لازم يفضل", after.content.contains("كتبت ده بنفسي"))
        assertTrue("سطر العادات لازم يظهر", after.content.contains("✅ رياضة"))
        assertEquals(1, Regex("عادات النهاردة").findAll(after.content).count())
    }

    @Test
    fun removingLastHabitClearsTheBlock() = runBlocking {
        val noteId = notes.getOrCreateDailyNote(today)
        val sport = habits.addHabit("رياضة")
        habits.toggle(sport, today)
        notes.applyHabitSummary(today, habits.completedNamesOn(today))
        assertTrue(notes.getNoteById(noteId)!!.content.contains("✅ رياضة"))

        habits.toggle(sport, today)
        notes.applyHabitSummary(today, habits.completedNamesOn(today))

        val content = notes.getNoteById(noteId)!!.content
        assertFalse(content.contains("عادات النهاردة"))
    }
}
