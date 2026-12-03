package com.noteflow.app.features.templates.domain

import com.noteflow.app.features.notes.presentation.templates.MarkdownTemplate
import com.noteflow.app.features.notes.presentation.templates.MarkdownTemplates

/**
 * منطق ترتيب القوالب والتحقق منها. نقي: من غير Android ولا قاعدة بيانات.
 */
object TemplateCatalog {

    const val USER_ID_PREFIX = "user-"
    const val MAX_NAME_LENGTH = 60
    const val MAX_BODY_LENGTH = 5000

    /** قوالب المستخدم الأول، وبعدها الجاهزة. */
    fun sheet(
        userTemplates: List<UserTemplate>,
        builtIns: List<MarkdownTemplate> = MarkdownTemplates.all
    ): List<TemplateEntry> {
        val mine = userTemplates.map { template ->
            TemplateEntry(
                id = USER_ID_PREFIX + template.id,
                title = template.name,
                description = previewOf(template.body),
                body = template.body,
                isUser = true
            )
        }
        val ready = builtIns.map { template ->
            TemplateEntry(
                id = template.id,
                title = template.title,
                description = template.description,
                body = template.body,
                isUser = false
            )
        }
        return mine + ready
    }

    /** أول سطر في القالب كوصف مختصر. */
    fun previewOf(body: String): String {
        val line = body.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && it != MarkdownTemplates.DATE_PLACEHOLDER }
            .orEmpty()
        return if (line.length > 48) line.take(48) + "…" else line
    }

    /** بيرجّع رسالة الخطأ أو null لو الاسم تمام. */
    fun validateName(name: String): String? {
        val clean = name.trim()
        return when {
            clean.isEmpty() -> "الاسم مطلوب"
            clean.length > MAX_NAME_LENGTH -> "الاسم طويل أوي"
            else -> null
        }
    }

    /** بيرجّع رسالة الخطأ أو null لو النص تمام. */
    fun validateBody(body: String): String? = when {
        body.isBlank() -> "نص القالب مطلوب"
        body.length > MAX_BODY_LENGTH -> "النص طويل أوي"
        else -> null
    }

    /** بيحط تاريخ اليوم مكان الـ placeholder في قالب المستخدم. */
    fun render(body: String, dateLabel: String): String =
        body.replace(MarkdownTemplates.DATE_PLACEHOLDER, dateLabel)
}
