package com.noteflow.app.features.notes.domain

/**
 * ملاحظة جديدة بتفتح بـ id = 0. أول حفظ بيعمل صف جديد وبيرجّع الـ id الحقيقي،
 * وكل حفظ بعده لازم يحدّث نفس الصف، مش يعمل صف جديد (id = 0 مع REPLACE = insert جديد كل مرة).
 */
class NewNoteIdTracker {
    private var savedId: Long = 0L

    /** الـ id اللي لازم الحفظ ده يستخدمه: اللي الشاشة طلبته لو معروف، وإلا الـ id اللي اتحفظ قبل كده. */
    fun resolve(requestedId: Long): Long = if (requestedId != 0L) requestedId else savedId

    /** بنسجّل الـ id بعد الحفظ؛ أول id حقيقي بس هو اللي بيتثبّت. */
    fun onSaved(newId: Long) {
        if (savedId == 0L && newId > 0L) savedId = newId
    }
}
