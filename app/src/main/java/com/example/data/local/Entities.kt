package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String = "",
    val board: String = "KARNATAKA",
    val academicLevel: String = "CLASS_10",
    val stream: String = "NONE",
    val subjectsCsv: String = "Kannada,English,Hindi,Sanskrit,Mathematics,Science,Social Science",
    val onboarded: Boolean = false,
    val xp: Int = 0,
    val level: Int = 1,
    val streakDays: Int = 1,
    val lastStudyDate: String = "",
    val dailyGoalMinutes: Int = 60,
    val todayFocusMinutes: Int = 0,
    val lastSubject: String = "Mathematics",
    val lastChapter: String = "Arithmetic Progressions",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quiz_sessions")
data class QuizSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val mode: String, // RANDOM, BOSS_BATTLE, LOCK_IN
    val board: String,
    val academicLevel: String,
    val subject: String,
    val chapter: String,
    val difficulty: String,
    val score: Int,
    val totalQuestions: Int,
    val accuracyPercent: Int,
    val xpEarned: Int,
    val weakTopicsCsv: String,
    val mistakesJson: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "weak_topics")
data class WeakTopicEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val chapter: String,
    val topic: String,
    val missCount: Int,
    val lastMissedMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val subject: String,
    val chapter: String,
    val title: String,
    val content: String,
    val noteType: String,
    val tagsCsv: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "lock_in_uploads")
data class LockInUploadEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val fileName: String,
    val mimeType: String,
    val localUri: String,
    val extractedText: String,
    val detectedSubject: String,
    val detectedChapter: String,
    val questionNumbering: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val channel: String, // TUTOR, VOICE, ANIMATED, LOCK_IN
    val conversationId: String,
    val role: String, // user, assistant
    val content: String,
    val modelUsed: String = "",
    val attachmentLabel: String = "",
    val aiGenerated: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val modeType: String, // POMODORO, SHORT_BREAK, LONG_BREAK, CUSTOM
    val durationMinutes: Int,
    val subject: String,
    val completed: Boolean = true,
    val completedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "youtube_entries")
data class YouTubeEntryEntity(
    @PrimaryKey val id: String, // videoId or playlistId + "_" + userId
    val userId: String,
    val externalId: String,
    val kind: String, // video, channel, playlist
    val title: String,
    val channelTitle: String,
    val description: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val url: String,
    val boardContext: String,
    val saved: Boolean = false,
    val watched: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cognitive_scores")
data class CognitiveScoreEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val exerciseType: String,
    val score: Int,
    val maxScore: Int,
    val reactionMs: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "textbook_solution_cache")
data class TextbookSolutionCacheEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val board: String,
    val academicLevel: String,
    val subject: String,
    val chapter: String,
    val exerciseHeading: String,
    val contentJson: String,
    val aiGenerated: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)
