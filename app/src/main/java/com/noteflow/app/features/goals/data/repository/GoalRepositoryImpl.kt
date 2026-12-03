package com.noteflow.app.features.goals.data.repository

import com.noteflow.app.features.goals.data.local.GoalDao
import com.noteflow.app.features.goals.data.local.GoalEntity
import com.noteflow.app.features.goals.domain.model.Goal
import com.noteflow.app.features.goals.domain.repository.GoalRepository
import com.noteflow.app.features.tags.domain.TagExtractor
import com.noteflow.app.features.tags.domain.repository.TagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoalRepositoryImpl @Inject constructor(
    private val goalDao: GoalDao,
    private val tagRepository: TagRepository
) : GoalRepository {

    override fun getAllGoals(): Flow<List<Goal>> =
        goalDao.getAllGoals().map { list -> list.map { it.toDomain() } }

    override suspend fun getGoalById(id: Long): Goal? =
        goalDao.getGoalById(id)?.toDomain()

    override suspend fun insertGoal(goal: Goal): Long {
        val insertedId = goalDao.insertGoal(GoalEntity.fromDomain(goal))
        val effectiveId = if (goal.id > 0L) goal.id else insertedId
        if (effectiveId > 0L) syncTags(effectiveId, goal)
        return insertedId
    }

    override suspend fun updateGoal(goal: Goal) {
        goalDao.updateGoal(GoalEntity.fromDomain(goal))
        if (goal.id > 0L) syncTags(goal.id, goal)
    }

    private suspend fun syncTags(goalId: Long, goal: Goal) {
        val tags = TagExtractor.extractTags(goal.title + "\n" + goal.description)
        tagRepository.syncTagsForGoal(goalId, tags)
    }

    override suspend fun deleteGoal(goal: Goal) =
        goalDao.deleteGoal(GoalEntity.fromDomain(goal))

    override suspend fun deleteGoalById(id: Long) =
        goalDao.deleteGoalById(id)
}
