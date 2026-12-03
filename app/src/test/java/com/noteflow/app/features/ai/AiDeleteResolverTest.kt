package com.noteflow.app.features.ai

import com.noteflow.app.features.ai.domain.AiDeleteCandidate
import com.noteflow.app.features.ai.domain.AiDeleteResolution
import com.noteflow.app.features.ai.domain.AiDeleteResolver
import com.noteflow.app.features.ai.domain.AiDeleteTargetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiDeleteResolverTest {

    private val tasks = listOf(
        AiDeleteCandidate(1, "اشتري لبن"),
        AiDeleteCandidate(2, "اشتري خضار"),
        AiDeleteCandidate(3, "مكالمة مع أحمد")
    )

    private fun confirmation(r: AiDeleteResolution): AiDeleteResolution.Confirmation {
        assertTrue("المفروض يطلب تأكيد بدل ما يحذف", r is AiDeleteResolution.Confirmation)
        return r as AiDeleteResolution.Confirmation
    }

    @Test
    fun `اسم فاضي بيرجع رسالة مش تأكيد`() {
        val r = AiDeleteResolver.resolve(AiDeleteTargetType.TASK, "   ", tasks)
        assertTrue(r is AiDeleteResolution.NotFound)
    }

    @Test
    fun `اسم مش موجود بيرجع رسالة فيها الاسم`() {
        val r = AiDeleteResolver.resolve(AiDeleteTargetType.TASK, "سفر", tasks) as AiDeleteResolution.NotFound
        assertTrue(r.message.contains("سفر"))
    }

    @Test
    fun `مطابقة واحدة بترجع عنصر واحد للتأكيد`() {
        val r = confirmation(AiDeleteResolver.resolve(AiDeleteTargetType.TASK, "أحمد", tasks))
        assertEquals(1, r.candidates.size)
        assertEquals(3L, r.candidates.first().id)
    }

    @Test
    fun `أكتر من مطابقة بيرجعهم كلهم مش الأول`() {
        val r = confirmation(AiDeleteResolver.resolve(AiDeleteTargetType.TASK, "اشتري", tasks))
        assertEquals(2, r.candidates.size)
        assertEquals(listOf(1L, 2L), r.candidates.map { it.id })
    }

    @Test
    fun `مطابقة الاسم بالكامل بتغلب المطابقة الجزئية`() {
        val items = listOf(
            AiDeleteCandidate(1, "تقرير"),
            AiDeleteCandidate(2, "تقرير المشروع")
        )
        val r = confirmation(AiDeleteResolver.resolve(AiDeleteTargetType.NOTE, "تقرير", items))
        assertEquals(1, r.candidates.size)
        assertEquals(1L, r.candidates.first().id)
    }

    @Test
    fun `المطابقة مش حساسة لحالة الحروف ولا للمسافات`() {
        val items = listOf(AiDeleteCandidate(7, "Buy Milk"))
        val r = confirmation(AiDeleteResolver.resolve(AiDeleteTargetType.TASK, "  buy milk  ", items))
        assertEquals(7L, r.candidates.first().id)
    }

    @Test
    fun `رسالة التأكيد بتحتوي اسم العنصر`() {
        val r = confirmation(
            AiDeleteResolver.resolve(AiDeleteTargetType.NOTE, "أحمد", listOf(AiDeleteCandidate(5, "مكالمة مع أحمد")))
        )
        assertTrue(AiDeleteResolver.promptMessage(r).contains("مكالمة مع أحمد"))
    }

    @Test
    fun `رسالة التأكيد للعناصر المتعددة بتقول العدد`() {
        val r = confirmation(AiDeleteResolver.resolve(AiDeleteTargetType.TASK, "اشتري", tasks))
        assertTrue(AiDeleteResolver.promptMessage(r).contains("2"))
    }
}
