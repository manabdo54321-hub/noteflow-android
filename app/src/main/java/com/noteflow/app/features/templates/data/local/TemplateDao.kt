package com.noteflow.app.features.templates.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateDao {

    @Query("SELECT * FROM templates ORDER BY updatedAt DESC, id DESC")
    fun observeTemplates(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates ORDER BY updatedAt DESC, id DESC")
    suspend fun templates(): List<TemplateEntity>

    @Query("SELECT * FROM templates WHERE id = :id")
    suspend fun getTemplate(id: Long): TemplateEntity?

    @Insert
    suspend fun insertTemplate(template: TemplateEntity): Long

    @Query("UPDATE templates SET name = :name, body = :body, updatedAt = :now WHERE id = :id")
    suspend fun updateTemplate(id: Long, name: String, body: String, now: Long)

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long)

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun count(): Int
}
