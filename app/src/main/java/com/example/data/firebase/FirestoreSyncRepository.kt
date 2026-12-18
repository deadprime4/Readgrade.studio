package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.local.AiMessageEntity
import com.example.data.local.CognitiveScoreEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.LockInUploadEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeakTopicEntity
import com.example.data.local.YouTubeEntryEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeProfile(userId: String): Flow<FsUserProfile?> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndHandle(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeNotes(userId: String): Flow<List<FsStudyNote>> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid/notes"
        emitAll(
            db.collection("users").document(uid).collection("notes")
                .snapshots()
                .map { snap -> snap.toObjects(FsStudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndHandle(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeQuizSessions(userId: String): Flow<List<FsQuizSession>> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid/quiz_sessions"
        emitAll(
            db.collection("users").document(uid).collection("quiz_sessions")
                .snapshots()
                .map { snap -> snap.toObjects(FsQuizSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndHandle(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeWeakTopics(userId: String): Flow<List<FsWeakTopic>> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid/weak_topics"
        emitAll(
            db.collection("users").document(uid).collection("weak_topics")
                .snapshots()
                .map { snap -> snap.toObjects(FsWeakTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndHandle(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeLockInUploads(userId: String): Flow<List<FsLockInUpload>> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid/lock_in_uploads"
        emitAll(
            db.collection("users").document(uid).collection("lock_in_uploads")
                .snapshots()
                .map { snap -> snap.toObjects(FsLockInUpload::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndHandle(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeYouTubeEntries(userId: String): Flow<List<FsYouTubeEntry>> = flow {
        val uid = requireUserId()
        if (uid != userId) return@flow
        val path = "users/$uid/youtube_entries"
        emitAll(
            db.collection("users").document(uid).collection("youtube_entries")
                .snapshots()
                .map { snap -> snap.toObjects(FsYouTubeEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndHandle(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun upsertUserProfile(profile: UserProfileEntity): Result<Unit> {
        val path = "users/${profile.uid}"
        return try {
            val uid = requireUserId()
            check(uid == profile.uid) { "UID mismatch" }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val subjects = profile.subjectsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(20)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.take(120).ifBlank { "Student" },
                    "email" to profile.email.take(160),
                    "photoUrl" to profile.photoUrl.takeIf { it.isNotBlank() }?.take(500),
                    "board" to profile.board,
                    "academicLevel" to profile.academicLevel,
                    "stream" to profile.stream,
                    "subjects" to subjects,
                    "onboarded" to profile.onboarded,
                    "xp" to profile.xp.toLong(),
                    "level" to profile.level.toLong(),
                    "streakDays" to profile.streakDays.toLong(),
                    "lastStudyDate" to profile.lastStudyDate.takeIf { it.isNotBlank() }?.take(32),
                    "dailyGoalMinutes" to profile.dailyGoalMinutes.toLong(),
                    "todayFocusMinutes" to profile.todayFocusMinutes.toLong(),
                    "lastSubject" to profile.lastSubject.takeIf { it.isNotBlank() }?.take(80),
                    "lastChapter" to profile.lastChapter.takeIf { it.isNotBlank() }?.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "displayName" to profile.displayName.take(120).ifBlank { "Student" },
                    "photoUrl" to profile.photoUrl.takeIf { it.isNotBlank() }?.take(500),
                    "board" to profile.board,
                    "academicLevel" to profile.academicLevel,
                    "stream" to profile.stream,
                    "subjects" to subjects,
                    "onboarded" to profile.onboarded,
                    "xp" to profile.xp.toLong(),
                    "level" to profile.level.toLong(),
                    "streakDays" to profile.streakDays.toLong(),
                    "lastStudyDate" to profile.lastStudyDate.takeIf { it.isNotBlank() }?.take(32),
                    "dailyGoalMinutes" to profile.dailyGoalMinutes.toLong(),
                    "todayFocusMinutes" to profile.todayFocusMinutes.toLong(),
                    "lastSubject" to profile.lastSubject.takeIf { it.isNotBlank() }?.take(80),
                    "lastChapter" to profile.lastChapter.takeIf { it.isNotBlank() }?.take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertNote(note: StudyNoteEntity): Result<Unit> {
        val path = "users/${note.userId}/notes/${note.id}"
        return try {
            val uid = requireUserId()
            check(uid == note.userId)
            val docRef = db.collection("users").document(uid).collection("notes").document(note.id)
            val existing = docRef.get().await()
            val tags = note.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to note.subject.take(80),
                        "chapter" to note.chapter.take(120),
                        "title" to note.title.take(160).ifBlank { "Untitled Note" },
                        "content" to note.content.take(40000),
                        "noteType" to note.noteType,
                        "tags" to tags,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "subject" to note.subject.take(80),
                        "chapter" to note.chapter.take(120),
                        "title" to note.title.take(160).ifBlank { "Untitled Note" },
                        "content" to note.content.take(40000),
                        "noteType" to note.noteType,
                        "tags" to tags,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/notes/$noteId"
        return try {
            db.collection("users").document(uid).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuizSession(session: QuizSessionEntity): Result<Unit> {
        val path = "users/${session.userId}/quiz_sessions/${session.id}"
        return try {
            val uid = requireUserId()
            check(uid == session.userId)
            val weakTopics = session.weakTopicsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(20)
            db.collection("users").document(uid).collection("quiz_sessions").document(session.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "mode" to session.mode,
                        "board" to session.board,
                        "academicLevel" to session.academicLevel,
                        "subject" to session.subject.take(80),
                        "chapter" to session.chapter.take(120),
                        "difficulty" to session.difficulty,
                        "score" to session.score.toLong(),
                        "totalQuestions" to session.totalQuestions.toLong(),
                        "accuracyPercent" to session.accuracyPercent.toLong(),
                        "xpEarned" to session.xpEarned.toLong(),
                        "weakTopics" to weakTopics,
                        "mistakesJson" to session.mistakesJson.take(20000),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertWeakTopic(topic: WeakTopicEntity): Result<Unit> {
        val path = "users/${topic.userId}/weak_topics/${topic.id}"
        return try {
            val uid = requireUserId()
            check(uid == topic.userId)
            val docRef = db.collection("users").document(uid).collection("weak_topics").document(topic.id)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to topic.subject.take(80),
                        "chapter" to topic.chapter.take(120),
                        "topic" to topic.topic.take(160),
                        "missCount" to topic.missCount.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "missCount" to topic.missCount.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertLockInUpload(upload: LockInUploadEntity): Result<Unit> {
        val path = "users/${upload.userId}/lock_in_uploads/${upload.id}"
        return try {
            val uid = requireUserId()
            check(uid == upload.userId)
            val docRef = db.collection("users").document(uid).collection("lock_in_uploads").document(upload.id)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fileName" to upload.fileName.take(160),
                        "mimeType" to upload.mimeType.take(80),
                        "extractedText" to upload.extractedText.take(40000),
                        "detectedSubject" to upload.detectedSubject.take(80),
                        "detectedChapter" to upload.detectedChapter.take(120),
                        "questionNumbering" to upload.questionNumbering.take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "extractedText" to upload.extractedText.take(40000),
                        "detectedSubject" to upload.detectedSubject.take(80),
                        "detectedChapter" to upload.detectedChapter.take(120),
                        "questionNumbering" to upload.questionNumbering.take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLockInUpload(uploadId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/lock_in_uploads/$uploadId"
        return try {
            db.collection("users").document(uid).collection("lock_in_uploads").document(uploadId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiMessage(msg: AiMessageEntity): Result<Unit> {
        val path = "users/${msg.userId}/ai_messages/${msg.id}"
        return try {
            val uid = requireUserId()
            check(uid == msg.userId)
            db.collection("users").document(uid).collection("ai_messages").document(msg.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "channel" to msg.channel,
                        "conversationId" to msg.conversationId.take(100),
                        "role" to msg.role,
                        "content" to msg.content.take(30000),
                        "modelUsed" to msg.modelUsed.take(120),
                        "attachmentLabel" to msg.attachmentLabel.take(200),
                        "aiGenerated" to msg.aiGenerated,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAiChannel(channel: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/ai_messages"
        return try {
            val snap = db.collection("users").document(uid).collection("ai_messages")
                .whereEqualTo("channel", channel)
                .get()
                .await()
            for (doc in snap.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFocusSession(session: FocusSessionEntity): Result<Unit> {
        val path = "users/${session.userId}/focus_sessions/${session.id}"
        return try {
            val uid = requireUserId()
            check(uid == session.userId)
            db.collection("users").document(uid).collection("focus_sessions").document(session.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "modeType" to session.modeType,
                        "durationMinutes" to session.durationMinutes.toLong(),
                        "subject" to session.subject.take(80),
                        "completed" to session.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertYouTubeEntry(entry: YouTubeEntryEntity): Result<Unit> {
        val path = "users/${entry.userId}/youtube_entries/${entry.id}"
        return try {
            val uid = requireUserId()
            check(uid == entry.userId)
            val docRef = db.collection("users").document(uid).collection("youtube_entries").document(entry.id)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "externalId" to entry.externalId.take(120),
                        "kind" to entry.kind,
                        "title" to entry.title.take(240),
                        "channelTitle" to entry.channelTitle.take(160),
                        "description" to entry.description.take(1000),
                        "thumbnailUrl" to entry.thumbnailUrl.take(500),
                        "publishedAt" to entry.publishedAt.take(40),
                        "url" to entry.url.take(500),
                        "boardContext" to entry.boardContext.take(120),
                        "saved" to entry.saved,
                        "watched" to entry.watched,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "saved" to entry.saved,
                        "watched" to entry.watched,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCognitiveScore(score: CognitiveScoreEntity): Result<Unit> {
        val path = "users/${score.userId}/cognitive_scores/${score.id}"
        return try {
            val uid = requireUserId()
            check(uid == score.userId)
            db.collection("users").document(uid).collection("cognitive_scores").document(score.id)
                .set(
                    mapOf(
                        "userId" to uid,
                        "exerciseType" to score.exerciseType,
                        "score" to score.score.toLong(),
                        "maxScore" to score.maxScore.toLong(),
                        "reactionMs" to score.reactionMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<T>.unwrapAndHandle(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
        throw error
    }
}
