package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    fun observeProfile(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    suspend fun getProfile(uid: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)
}

@Dao
interface QuizSessionDao {
    @Query("SELECT * FROM quiz_sessions WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeSessions(uid: String): Flow<List<QuizSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: QuizSessionEntity)

    @Query("DELETE FROM quiz_sessions WHERE userId = :uid")
    suspend fun deleteAllForUser(uid: String)
}

@Dao
interface WeakTopicDao {
    @Query("SELECT * FROM weak_topics WHERE userId = :uid ORDER BY missCount DESC, lastMissedMillis DESC")
    fun observeWeakTopics(uid: String): Flow<List<WeakTopicEntity>>

    @Query("SELECT * FROM weak_topics WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WeakTopicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(topic: WeakTopicEntity)

    @Query("DELETE FROM weak_topics WHERE id = :id AND userId = :uid")
    suspend fun delete(id: String, uid: String)
}

@Dao
interface StudyNoteDao {
    @Query("SELECT * FROM study_notes WHERE userId = :uid ORDER BY updatedAtMillis DESC")
    fun observeNotes(uid: String): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: StudyNoteEntity)

    @Query("DELETE FROM study_notes WHERE id = :id AND userId = :uid")
    suspend fun deleteNote(id: String, uid: String)
}

@Dao
interface LockInUploadDao {
    @Query("SELECT * FROM lock_in_uploads WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeUploads(uid: String): Flow<List<LockInUploadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUpload(upload: LockInUploadEntity)

    @Query("DELETE FROM lock_in_uploads WHERE id = :id AND userId = :uid")
    suspend fun deleteUpload(id: String, uid: String)
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages WHERE userId = :uid AND channel = :channel ORDER BY createdAtMillis ASC")
    fun observeMessages(uid: String, channel: String): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages WHERE userId = :uid ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeRecentActivity(uid: String): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: AiMessageEntity)

    @Query("DELETE FROM ai_messages WHERE userId = :uid AND channel = :channel")
    suspend fun clearChannel(uid: String, channel: String)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE userId = :uid ORDER BY completedAtMillis DESC")
    fun observeFocusSessions(uid: String): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity)
}

@Dao
interface YouTubeEntryDao {
    @Query("SELECT * FROM youtube_entries WHERE userId = :uid AND saved = 1 ORDER BY updatedAtMillis DESC")
    fun observeSaved(uid: String): Flow<List<YouTubeEntryEntity>>

    @Query("SELECT * FROM youtube_entries WHERE userId = :uid AND watched = 1 ORDER BY updatedAtMillis DESC")
    fun observeHistory(uid: String): Flow<List<YouTubeEntryEntity>>

    @Query("SELECT * FROM youtube_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): YouTubeEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: YouTubeEntryEntity)

    @Query("DELETE FROM youtube_entries WHERE id = :id AND userId = :uid")
    suspend fun delete(id: String, uid: String)
}

@Dao
interface CognitiveScoreDao {
    @Query("SELECT * FROM cognitive_scores WHERE userId = :uid ORDER BY createdAtMillis DESC")
    fun observeScores(uid: String): Flow<List<CognitiveScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: CognitiveScoreEntity)
}

@Dao
interface TextbookSolutionCacheDao {
    @Query("SELECT * FROM textbook_solution_cache WHERE userId = :uid AND board = :board AND academicLevel = :level AND subject = :subject AND chapter = :chapter")
    fun observeSolutions(uid: String, board: String, level: String, subject: String, chapter: String): Flow<List<TextbookSolutionCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: TextbookSolutionCacheEntity)
}
