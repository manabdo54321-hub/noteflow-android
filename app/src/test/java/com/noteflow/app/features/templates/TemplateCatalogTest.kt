package com.noteflow.app.features.templates

import com.noteflow.app.features.templates.domain.TemplateCatalog
import com.noteflow.app.features.templates.domain.UserTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateCatalogTest {

    private val mine = listOf(
        UserTemplate(id = 5, name = "قالبي", body = "سطر أول\nسطر تاني"),
        UserTemplate(id = 9, name = "تاني", body = "## عنوان")
    )

    @Test
    fun userTemplatesComeBeforeTheBuiltIns() {
        val entries = TemplateCatalog.sheet(mine)
        assertTrue(entries.first().isUser)
        assertEquals("قالبي", entries.first().title)
        assertEquals(2, entries.count { it.isUser })
        assertTrue(entries.drop(2).none { it.isUser })
    }

    @Test
    fun userTemplateIdsArePrefixed() {
        val entries = TemplateCatalog.sheet(mine)
        assertEquals("user-5", entries.first().id)
    }

    @Test
    fun descriptionUsesTheFirstNonEmptyLine() {
        assertEquals("سطر أول", TemplateCatalog.previewOf("\n\nسطر أول\nسطر تاني"))
    }

    @Test
    fun longDescriptionsAreTrimmed() {
        val preview = TemplateCatalog.previewOf("ا".repeat(120))
        assertTrue(preview.length <= 49)
    }

    @Test
    fun emptyNameIsRejected() {
        assertNotNull(TemplateCatalog.validateName("   "))
    }

    @Test
    fun normalNameIsAccepted() {
        assertNull(TemplateCatalog.validateName("قالب اجتماع"))
    }

    @Test
    fun tooLongNameIsRejected() {
        assertNotNull(TemplateCatalog.validateName("ا".repeat(TemplateCatalog.MAX_NAME_LENGTH + 1)))
    }

    @Test
    fun emptyBodyIsRejected() {
        assertNotNull(TemplateCatalog.validateBody("  \n "))
    }

    @Test
    fun normalBodyIsAccepted() {
        assertNull(TemplateCatalog.validateBody("## عنوان\n- [ ]"))
    }

    @Test
    fun renderPutsTheDateInPlaceOfThePlaceholder() {
        val rendered = TemplateCatalog.render("اجتماع {{date}}", "3 ديسمبر 2026")
        assertEquals("اجتماع 3 ديسمبر 2026", rendered)
    }

    @Test
    fun builtInsAreStillIncluded() {
        val entries = TemplateCatalog.sheet(emptyList())
        assertTrue(entries.size >= 4)
        assertTrue(entries.any { it.id == "journal" })
    }
}
