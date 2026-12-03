package com.noteflow.app.features.ai

import com.noteflow.app.features.ai.domain.AiDeleteCandidate
import com.noteflow.app.features.ai.domain.AiItemMatcher
import com.noteflow.app.features.ai.domain.AiMatchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiItemMatcherTest {

    private val tasks = listOf(
        AiDeleteCandidate(1, "اشتري لبن"),
        AiDeleteCandidate(2, "اشتري خضار"),
        AiDeleteCandidate(3, "مكالمة مع أحمد")
    )

    private fun matches(r: AiMatchResult): AiMatchResult.Matches {
        assertTrue("المفروض يرجّع مطابقات بدل ما ياخد الأول", r is AiMatchResult.Matches)
        return r as AiMatchResult.Matches
    }

    @Test
    fun `اسم فاضي بيرجع رسالة مش مطابقة`() {
        assertTrue(AiItemMatcher.match("  ", tasks, "المهمة") is AiMatchResult.NotFound)
    }

    @Test
    fun `اسم مش موجود بيرجع رسالة فيها الاسم`() {
        val r = AiItemMatcher.match("سفر", tasks, "المهمة") as AiMatchResult.NotFound
        assertTrue(r.message.contains("سفر"))
    }

    @Test
    fun `مطابقة واحدة بترجع عنصر واحد`() {
        val r = matches(AiItemMatcher.match("أحمد", tasks, "المهمة"))
        assertEquals(1, r.candidates.size)
        assertEquals(3L, r.candidates.first().id)
    }

    @Test
    fun `أكتر من مطابقة بترجعهم كلهم`() {
        val r = matches(AiItemMatcher.match("اشتري", tasks, "المهمة"))
        assertEquals(listOf(1L, 2L), r.candidates.map { it.id })
    }

    @Test
    fun `مطابقة الاسم بالكامل بتغلب الجزئية`() {
        val items = listOf(AiDeleteCandidate(1, "تقرير"), AiDeleteCandidate(2, "تقرير المشروع"))
        val r = matches(AiItemMatcher.match("تقرير", items, "الملاحظة"))
        assertEquals(1, r.candidates.size)
        assertEquals(1L, r.candidates.first().id)
    }

    @Test
    fun `المطابقة مش حساسة للحروف ولا للمسافات`() {
        val r = matches(AiItemMatcher.match("  buy milk  ", listOf(AiDeleteCandidate(9, "Buy Milk")), "المهمة"))
        assertEquals(9L, r.candidates.first().id)
    }

    @Test
    fun `رسالة الإكمال بتحتوي اسم المهمة`() {
        val prompt = AiItemMatcher.completionPrompt(listOf(AiDeleteCandidate(5, "مكالمة مع أحمد")))
        assertTrue(prompt.contains("مكالمة مع أحمد"))
    }

    @Test
    fun `رسالة الإكمال للعناصر المتعددة بتقول العدد`() {
        assertTrue(AiItemMatcher.completionPrompt(tasks).contains("3"))
    }
}
