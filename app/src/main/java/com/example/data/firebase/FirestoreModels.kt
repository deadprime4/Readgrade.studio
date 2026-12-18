package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val board: String = "KARNATAKA",
    val academicLevel: String = "CLASS_10",
    val stream: String = "NONE",
    val subjects: List<String> = emptyList(),
    val onboarded: Boolean = false,
    val xp: Long = 0L,
    val level: Long = 1L,
    val streakDays: Long = 1L,
    val lastStudyDate: String? = null,
    val dailyGoalMinutes: Long = 60L,
    val todayFocusMinutes: Long = 0L,
    val lastSubject: String? = null,
    val lastChapter: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsStudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val chapter: String = "",
    val title: String = "",
    val content: String = "",
    val noteType: String = "MANUAL",
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsQuizSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "RANDOM",
    val board: String = "KARNATAKA",
    val academicLevel: String = "CLASS_10",
    val subject: String = "",
    val chapter: String = "",
    val difficulty: String = "EASY",
    val score: Long = 0L,
    val totalQuestions: Long = 0L,
    val accuracyPercent: Long = 0L,
    val xpEarned: Long = 0L,
    val weakTopics: List<String> = emptyList(),
    val mistakesJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsWeakTopic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val chapter: String = "",
    val topic: String = "",
    val missCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsLockInUpload(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val extractedText: String = "",
    val detectedSubject: String = "",
    val detectedChapter: String = "",
    val questionNumbering: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsAiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channel: String = "TUTOR",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val modelUsed: String = "",
    val attachmentLabel: String = "",
    val aiGenerated: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsFocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modeType: String = "POMODORO",
    val durationMinutes: Long = 25L,
    val subject: String = "",
    val completed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsYouTubeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val externalId: String = "",
    val kind: String = "video",
    val title: String = "",
    val channelTitle: String = "",
    val description: String = "",
    val thumbnailUrl: String = "",
    val publishedAt: String = "",
    val url: String = "",
    val boardContext: String = "",
    val saved: Boolean = false,
    val watched: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsCognitiveScore(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseType: String = "",
    val score: Long = 0L,
    val maxScore: Long = 0L,
    val reactionMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)
