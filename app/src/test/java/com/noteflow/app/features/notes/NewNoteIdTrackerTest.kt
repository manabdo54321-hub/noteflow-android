package com.noteflow.app.features.notes

import com.noteflow.app.features.notes.domain.NewNoteIdTracker
import org.junit.Assert.assertEquals
import org.junit.Test

class NewNoteIdTrackerTest {

    @Test
    fun firstSaveOfNewNoteUsesZero() {
        assertEquals(0L, NewNoteIdTracker().resolve(0L))
    }

    @Test
    fun afterFirstSaveEveryAutosaveReusesTheSameRow() {
        val tracker = NewNoteIdTracker()
        assertEquals(0L, tracker.resolve(0L))
        tracker.onSaved(7L)
        // الحفظ التلقائي التاني والتالت لنفس الملاحظة الجديدة (id = 0 من الشاشة) لازم يروحوا للصف 7.
        assertEquals(7L, tracker.resolve(0L))
        tracker.onSaved(7L)
        assertEquals(7L, tracker.resolve(0L))
    }

    @Test
    fun laterInsertIdsNeverReplaceTheFirstOne() {
        val tracker = NewNoteIdTracker()
        tracker.onSaved(7L)
        tracker.onSaved(9L)
        assertEquals(7L, tracker.resolve(0L))
    }

    @Test
    fun existingNoteKeepsItsOwnId() {
        val tracker = NewNoteIdTracker()
        tracker.onSaved(7L)
        assertEquals(42L, tracker.resolve(42L))
    }

    @Test
    fun failedSaveDoesNotPinAnId() {
        val tracker = NewNoteIdTracker()
        tracker.onSaved(0L)
        tracker.onSaved(-1L)
        assertEquals(0L, tracker.resolve(0L))
    }
}
