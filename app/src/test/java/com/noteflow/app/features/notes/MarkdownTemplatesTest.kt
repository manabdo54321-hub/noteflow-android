package com.noteflow.app.features.notes

import com.noteflow.app.features.notes.presentation.templates.MarkdownTemplates
import com.noteflow.app.features.notes.presentation.templates.escapeForJsString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTemplatesTest {

    @Test
    fun `كل قالب عنده id فريد وعنوان ونص`() {
        val templates = MarkdownTemplates.all
        assertTrue("لازم يكون فيه قوالب", templates.isNotEmpty())
        assertEquals("الـ ids لازم تكون فريدة", templates.size, templates.map { it.id }.toSet().size)
        templates.forEach { template ->
            assertTrue("قالب من غير عنوان: " + template.id, template.title.isNotBlank())
            assertTrue("قالب من غير نص: " + template.id, template.body.isNotBlank())
        }
    }

    @Test
    fun `byId بيرجع القالب الصح وnull لو مش موجود`() {
        assertNotNull(MarkdownTemplates.byId("meeting"))
        assertEquals("اجتماع", MarkdownTemplates.byId("meeting")?.title)
        assertNull(MarkdownTemplates.byId("مش-موجود"))
    }

    @Test
    fun `render بيحط تاريخ اليوم مكان الـ placeholder`() {
        val template = MarkdownTemplates.byId("quick")!!
        val rendered = MarkdownTemplates.render(template, "3 ديسمبر 2026")
        assertTrue(rendered.contains("3 ديسمبر 2026"))
        assertTrue("مفروض مفيش placeholder فاضل", !rendered.contains(MarkdownTemplates.DATE_PLACEHOLDER))
    }

    @Test
    fun `render مش بيلمس القوالب اللي مفيهاش placeholder`() {
        val template = MarkdownTemplates.byId("project")!!
        assertEquals(template.body, MarkdownTemplates.render(template, "3 ديسمبر 2026"))
    }

    @Test
    fun `appendTo على ملاحظة فاضية بيرجع النص زي ما هو`() {
        assertEquals("نص", MarkdownTemplates.appendTo("", "نص"))
    }

    @Test
    fun `appendTo بيحط سطرين فاصل لو الملاحظة مش منتهية بسطر`() {
        assertEquals("قديم\n\nجديد", MarkdownTemplates.appendTo("قديم", "جديد"))
    }

    @Test
    fun `appendTo بيحط سطر واحد فاصل لو الملاحظة منتهية بسطر`() {
        assertEquals("قديم\n\nجديد", MarkdownTemplates.appendTo("قديم\n", "جديد"))
    }

    @Test
    fun `appendTo مش بيزود سطر زيادة لو الملاحظة منتهية بسطرين`() {
        assertEquals("قديم\n\nجديد", MarkdownTemplates.appendTo("قديم\n\n", "جديد"))
    }

    @Test
    fun `appendTo بيحافظ على النص الأصلي بالحرف`() {
        val original = "# عنوان\n\n- [ ] مهمة\n"
        assertEquals(original + "\n" + "قالب", MarkdownTemplates.appendTo(original, "قالب"))
    }

    @Test
    fun `escapeForJsString بيهرب الاقتباس والباك سلاش والسطر الجديد`() {
        assertEquals("a\\'b", escapeForJsString("a'b"))
        assertEquals("a\\\\b", escapeForJsString("a\\b"))
        assertEquals("a\\nb", escapeForJsString("a\nb"))
        assertEquals("ab", escapeForJsString("a\rb"))
    }

    @Test
    fun `escapeForJsString بيسيب العربي زي ما هو`() {
        assertEquals("ملاحظة عربية #تاج", escapeForJsString("ملاحظة عربية #تاج"))
    }
}
