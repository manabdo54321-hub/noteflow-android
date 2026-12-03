package com.noteflow.app.features.templates.domain

/** قالب من عند المستخدم. */
data class UserTemplate(
    val id: Long,
    val name: String,
    val body: String
)

/** عنصر واحد في شيت القوالب: قالب جاهز أو قالب المستخدم. */
data class TemplateEntry(
    val id: String,
    val title: String,
    val description: String,
    val body: String,
    val isUser: Boolean
)
