package com.noteflow.app.features.notes.presentation.templates

/**
 * قوالب Markdown جاهزة تُدرج في الملاحظة.
 * المنطق هنا نقي (من غير أي اعتماديات على Android) عشان يتغطى باختبارات unit.
 */
data class MarkdownTemplate(
    val id: String,
    val title: String,
    val description: String,
    val body: String
)

object MarkdownTemplates {

    const val DATE_PLACEHOLDER = "{{date}}"

    /** معرّف قالب «يوميات» اللي ملاحظة اليوم بتتبني منه. */
    const val DAILY_TEMPLATE_ID = "journal"

    val all: List<MarkdownTemplate> = listOf(
        MarkdownTemplate(
            id = "quick",
            title = "ملاحظة سريعة",
            description = "فكرة وتفاصيل ومهمة",
            body = """
                ## ملاحظة سريعة — {{date}}

                **الفكرة:**

                **التفاصيل:**

                - [ ]
            """.trimIndent()
        ),
        MarkdownTemplate(
            id = "meeting",
            title = "اجتماع",
            description = "حضور ونقاط وقرارات ومهام",
            body = """
                ## اجتماع — {{date}}

                **الحضور:**

                **النقاط:**
                -

                **القرارات:**
                -

                **مهام:**
                - [ ]
            """.trimIndent()
        ),
        MarkdownTemplate(
            id = "journal",
            title = "يوميات",
            description = "إيه اللي حصل وإيه اللي اتعلمته",
            body = """
                ## يوميات {{date}}

                **إيه اللي حصل:**

                **إيه اللي اتعلمته:**

                **مهام بكرة:**
                - [ ]
            """.trimIndent()
        ),
        MarkdownTemplate(
            id = "project",
            title = "مشروع",
            description = "هدف وخطوات وملاحظات",
            body = """
                # مشروع:

                **الهدف:**

                **الخطوات:**
                - [ ]
                - [ ]

                **ملاحظات:**
            """.trimIndent()
        ),
        MarkdownTemplate(
            id = "weekly",
            title = "مراجعة أسبوعية",
            description = "اللي خلص واللي اتأجل وخطة الأسبوع",
            body = """
                ## مراجعة أسبوعية — {{date}}

                **اللي خلص:**
                -

                **اللي اتأجل:**
                -

                **الأسبوع الجاي:**
                - [ ]
            """.trimIndent()
        ),
        MarkdownTemplate(
            id = "reading",
            title = "ملخص كتاب",
            description = "أهم الأفكار واقتباس وخطوة عملية",
            body = """
                ## ملخص:

                **المؤلف:**

                **أهم ٣ أفكار:**
                1.
                2.
                3.

                **اقتباس:**
                >

                **هطبقه إزاي:**
                - [ ]
            """.trimIndent()
        )
    )

    fun byId(id: String): MarkdownTemplate? = all.firstOrNull { it.id == id }

    /** يحط تاريخ اليوم مكان الـ placeholder. */
    fun render(template: MarkdownTemplate, dateLabel: String): String =
        template.body.replace(DATE_PLACEHOLDER, dateLabel)

    /** يضيف نص آخر الملاحظة بفاصل سطرين، من غير ما يبوّظ المسافات الموجودة. */
    fun appendTo(existing: String, addition: String): String {
        if (addition.isEmpty()) return existing
        if (existing.isEmpty()) return addition
        return when {
            existing.endsWith("\n\n") -> existing + addition
            existing.endsWith("\n") -> existing + "\n" + addition
            else -> existing + "\n\n" + addition
        }
    }
}

/** يهرّب نص عشان يتحط جوه استدعاء JS بين علامتين اقتباس مفردة. */
fun escapeForJsString(text: String): String = text
    .replace("\\", "\\\\")
    .replace("'", "\\'")
    .replace("\n", "\\n")
    .replace("\r", "")
