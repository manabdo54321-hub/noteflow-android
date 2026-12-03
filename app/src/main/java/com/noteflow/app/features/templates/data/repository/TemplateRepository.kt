package com.noteflow.app.features.templates.data.repository

import com.noteflow.app.features.templates.data.local.TemplateDao
import com.noteflow.app.features.templates.data.local.TemplateEntity
import com.noteflow.app.features.templates.domain.TemplateCatalog
import com.noteflow.app.features.templates.domain.UserTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** قراءة وكتابة قوالب المستخدم. */
@Singleton
class TemplateRepository @Inject constructor(
    private val dao: TemplateDao
) {

    fun templates(): Flow<List<UserTemplate>> =
        dao.observeTemplates().map { list -> list.map { it.toDomain() } }

    suspend fun all(): List<UserTemplate> = dao.templates().map { it.toDomain() }

    suspend fun template(id: Long): UserTemplate? = dao.getTemplate(id)?.toDomain()

    /** بيرجّع المعرّف الجديد، أو null لو البيانات مش صالحة. */
    suspend fun add(
        name: String,
        body: String,
        now: Long = System.currentTimeMillis()
    ): Long? {
        if (TemplateCatalog.validateName(name) != null) return null
        if (TemplateCatalog.validateBody(body) != null) return null
        return dao.insertTemplate(
            TemplateEntity(
                name = name.trim(),
                body = body.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    /** بيرجّع false لو البيانات مش صالحة أو القالب مش موجود. */
    suspend fun update(
        id: Long,
        name: String,
        body: String,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        if (TemplateCatalog.validateName(name) != null) return false
        if (TemplateCatalog.validateBody(body) != null) return false
        if (dao.getTemplate(id) == null) return false
        dao.updateTemplate(id, name.trim(), body.trim(), now)
        return true
    }

    suspend fun delete(id: Long) = dao.deleteTemplate(id)

    private fun TemplateEntity.toDomain() = UserTemplate(id = id, name = name, body = body)
}
