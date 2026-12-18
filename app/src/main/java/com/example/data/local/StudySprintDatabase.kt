package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        QuizSessionEntity::class,
        WeakTopicEntity::class,
        StudyNoteEntity::class,
        LockInUploadEntity::class,
        AiMessageEntity::class,
        FocusSessionEntity::class,
        YouTubeEntryEntity::class,
        CognitiveScoreEntity::class,
        TextbookSolutionCacheEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class StudySprintDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun quizSessionDao(): QuizSessionDao
    abstract fun weakTopicDao(): WeakTopicDao
    abstract fun studyNoteDao(): StudyNoteDao
    abstract fun lockInUploadDao(): LockInUploadDao
    abstract fun aiMessageDao(): AiMessageDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun youtubeEntryDao(): YouTubeEntryDao
    abstract fun cognitiveScoreDao(): CognitiveScoreDao
    abstract fun textbookSolutionCacheDao(): TextbookSolutionCacheDao

    companion object {
        @Volatile
        private var INSTANCE: StudySprintDatabase? = null

        fun getInstance(context: Context): StudySprintDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudySprintDatabase::class.java,
                    "studysprint_local.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
