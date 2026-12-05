package com.noteflow.app.core.di

import android.content.Context
import androidx.room.Room
import com.noteflow.app.core.database.AppDatabase
import com.noteflow.app.features.notes.data.local.NoteDao
import com.noteflow.app.features.notes.data.repository.NoteRepository
import com.noteflow.app.features.tasks.data.local.SubtaskDao
import com.noteflow.app.features.tasks.data.local.TaskDao
import com.noteflow.app.features.tasks.data.repository.TaskRepository
import com.noteflow.app.features.timer.data.local.SessionDao
import com.noteflow.app.features.timer.data.repository.SessionRepository
import com.noteflow.app.features.ai.data.local.AiChatDao
import com.noteflow.app.features.ai.data.AiActionExecutor
import com.noteflow.app.core.sound.SoundManager
import com.noteflow.app.features.tags.data.local.TagDao
import com.noteflow.app.features.tags.domain.repository.TagRepository
import com.noteflow.app.features.goals.data.local.GoalDao
import com.noteflow.app.features.habits.data.local.HabitDao
import com.noteflow.app.features.canvas.data.local.CanvasDao
import com.noteflow.app.features.templates.data.local.TemplateDao
import com.noteflow.app.features.expenses.data.local.ExpenseDao
import com.noteflow.app.features.goals.data.repository.GoalRepositoryImpl
import com.noteflow.app.features.goals.domain.repository.GoalRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase = Room.databaseBuilder(
        context,
        AppDatabase::class.java,
        "noteflow_database"
    ).addMigrations(
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10,
            AppDatabase.MIGRATION_10_11,
            AppDatabase.MIGRATION_11_12,
            AppDatabase.MIGRATION_12_13,
            AppDatabase.MIGRATION_13_14,
            AppDatabase.MIGRATION_14_15
        )
        .build()

    @Provides
    @Singleton
    fun provideHabitDao(database: AppDatabase): HabitDao =
        database.habitDao()

    @Provides
    @Singleton
    fun provideCanvasDao(database: AppDatabase): CanvasDao =
        database.canvasDao()

    @Provides
    @Singleton
    fun provideExpenseDao(database: AppDatabase): ExpenseDao =
        database.expenseDao()

    @Provides
    @Singleton
    fun provideTemplateDao(database: AppDatabase): TemplateDao =
        database.templateDao()

    @Provides
    fun provideNoteDao(database: AppDatabase): NoteDao =
        database.noteDao()

    @Provides
    @Singleton
    fun provideNoteRepository(
        noteDao: NoteDao,
        tagRepository: TagRepository
    ): NoteRepository = NoteRepository(noteDao, tagRepository)

    @Provides
    @Singleton
    fun provideTaskDao(database: AppDatabase): TaskDao =
        database.taskDao()

    @Provides
    @Singleton
    fun provideTaskRepository(
        taskDao: TaskDao,
        subtaskDao: SubtaskDao,
        tagRepository: TagRepository
    ): TaskRepository = TaskRepository(taskDao, subtaskDao, tagRepository)

    @Provides
    @Singleton
    fun provideSubtaskDao(database: AppDatabase): SubtaskDao =
        database.subtaskDao()

    @Provides
    @Singleton
    fun provideSessionDao(database: AppDatabase): SessionDao =
        database.sessionDao()

    @Provides
    @Singleton
    fun provideSessionRepository(sessionDao: SessionDao): SessionRepository =
        SessionRepository(sessionDao)

    @Provides
    @Singleton
    fun provideAiChatDao(database: AppDatabase): AiChatDao =
        database.aiChatDao()

    @Provides
    @Singleton
    fun provideTagDao(database: AppDatabase): TagDao =
        database.tagDao()

    @Provides
    @Singleton
    fun provideGoalDao(database: AppDatabase): GoalDao =
        database.goalDao()

    @Provides
    @Singleton
    fun provideGoalRepository(
        goalDao: GoalDao,
        tagRepository: TagRepository
    ): GoalRepository = GoalRepositoryImpl(goalDao, tagRepository)

    @Provides
    @Singleton
    fun provideSoundManager(
        @ApplicationContext context: android.content.Context
    ): SoundManager = SoundManager(context)

    @Provides
    @Singleton
    fun provideAiActionExecutor(
        taskRepository: TaskRepository,
        noteRepository: NoteRepository
    ): AiActionExecutor = AiActionExecutor(taskRepository, noteRepository)
}
