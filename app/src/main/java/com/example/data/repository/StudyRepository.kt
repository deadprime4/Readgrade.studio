package com.example.data.repository

import android.util.Log
import com.example.data.firebase.FirestoreSyncRepository
import com.example.data.local.AiMessageEntity
import com.example.data.local.CognitiveScoreEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.LockInUploadEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudySprintDatabase
import com.example.data.local.TextbookSolutionCacheEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeakTopicEntity
import com.example.data.local.YouTubeEntryEntity
import com.example.model.AcademicLevel
import com.example.model.BadgeItem
import com.example.model.CurriculumCatalog
import com.example.model.DailyChallenge
import com.example.model.EducationBoard
import com.example.model.PucStream
import com.example.model.YouTubeVideoItem
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class StudyRepository(
    private val db: StudySprintDatabase,
    private val cloud: FirestoreSyncRepository,
) {
    fun observeProfile(uid: String): Flow<UserProfileEntity?> = db.userProfileDao().observeProfile(uid)
    fun observeQuizSessions(uid: String): Flow<List<QuizSessionEntity>> = db.quizSessionDao().observeSessions(uid)
    fun observeWeakTopics(uid: String): Flow<List<WeakTopicEntity>> = db.weakTopicDao().observeWeakTopics(uid)
    fun observeNotes(uid: String): Flow<List<StudyNoteEntity>> = db.studyNoteDao().observeNotes(uid)
    fun observeLockInUploads(uid: String): Flow<List<LockInUploadEntity>> = db.lockInUploadDao().observeUploads(uid)
    fun observeAiMessages(uid: String, channel: String): Flow<List<AiMessageEntity>> = db.aiMessageDao().observeMessages(uid, channel)
    fun observeRecentAiActivity(uid: String): Flow<List<AiMessageEntity>> = db.aiMessageDao().observeRecentActivity(uid)
    fun observeFocusSessions(uid: String): Flow<List<FocusSessionEntity>> = db.focusSessionDao().observeFocusSessions(uid)
    fun observeSavedVideos(uid: String): Flow<List<YouTubeEntryEntity>> = db.youtubeEntryDao().observeSaved(uid)
    fun observeVideoHistory(uid: String): Flow<List<YouTubeEntryEntity>> = db.youtubeEntryDao().observeHistory(uid)
    fun observeCognitiveScores(uid: String): Flow<List<CognitiveScoreEntity>> = db.cognitiveScoreDao().observeScores(uid)
    fun observeCachedSolutions(uid: String, board: String, level: String, subject: String, chapter: String): Flow<List<TextbookSolutionCacheEntity>> =
        db.textbookSolutionCacheDao().observeSolutions(uid, board, level, subject, chapter)

    suspend fun ensureUserProfile(user: FirebaseUser): UserProfileEntity {
        val existing = db.userProfileDao().getProfile(user.uid)
        if (existing != null) {
            return existing
        }
        val today = todayString()
        val fresh = UserProfileEntity(
            uid = user.uid,
            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Student",
            email = user.email.orEmpty(),
            photoUrl = user.photoUrl?.toString().orEmpty(),
            board = EducationBoard.KARNATAKA.name,
            academicLevel = AcademicLevel.CLASS_10.name,
            stream = PucStream.NONE.name,
            subjectsCsv = CurriculumCatalog.class10Subjects.joinToString(","),
            onboarded = false,
            xp = 0,
            level = 1,
            streakDays = 1,
            lastStudyDate = today,
            dailyGoalMinutes = 60,
            todayFocusMinutes = 0,
            lastSubject = "Mathematics",
            lastChapter = "Arithmetic Progressions",
        )
        db.userProfileDao().upsertProfile(fresh)
        cloud.upsertUserProfile(fresh)
        return fresh
    }

    suspend fun syncFromCloud(uid: String) {
        try {
            val cloudProfile = cloud.observeProfile(uid).first()
            if (cloudProfile != null && cloudProfile.userId == uid) {
                val local = db.userProfileDao().getProfile(uid)
                val merged = UserProfileEntity(
                    uid = uid,
                    displayName = cloudProfile.displayName.ifBlank { local?.displayName ?: "Student" },
                    email = cloudProfile.email.ifBlank { local?.email ?: "" },
                    photoUrl = cloudProfile.photoUrl ?: local?.photoUrl.orEmpty(),
                    board = cloudProfile.board,
                    academicLevel = cloudProfile.academicLevel,
                    stream = cloudProfile.stream,
                    subjectsCsv = cloudProfile.subjects.joinToString(",").ifBlank { local?.subjectsCsv.orEmpty() },
                    onboarded = cloudProfile.onboarded,
                    xp = maxOf(cloudProfile.xp.toInt(), local?.xp ?: 0),
                    level = maxOf(cloudProfile.level.toInt(), local?.level ?: 1),
                    streakDays = maxOf(cloudProfile.streakDays.toInt(), local?.streakDays ?: 1),
                    lastStudyDate = cloudProfile.lastStudyDate ?: local?.lastStudyDate.orEmpty(),
                    dailyGoalMinutes = cloudProfile.dailyGoalMinutes.toInt().coerceAtLeast(15),
                    todayFocusMinutes = maxOf(cloudProfile.todayFocusMinutes.toInt(), local?.todayFocusMinutes ?: 0),
                    lastSubject = cloudProfile.lastSubject ?: local?.lastSubject ?: "Mathematics",
                    lastChapter = cloudProfile.lastChapter ?: local?.lastChapter ?: "Chapter 1",
                )
                db.userProfileDao().upsertProfile(merged)
            }
            cloud.observeNotes(uid).first().forEach { fs ->
                db.studyNoteDao().upsertNote(
                    StudyNoteEntity(
                        id = fs.id,
                        userId = uid,
                        subject = fs.subject,
                        chapter = fs.chapter,
                        title = fs.title,
                        content = fs.content,
                        noteType = fs.noteType,
                        tagsCsv = fs.tags.joinToString(","),
                        createdAtMillis = fs.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                        updatedAtMillis = fs.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                )
            }
            cloud.observeQuizSessions(uid).first().forEach { fs ->
                db.quizSessionDao().insertSession(
                    QuizSessionEntity(
                        id = fs.id,
                        userId = uid,
                        mode = fs.mode,
                        board = fs.board,
                        academicLevel = fs.academicLevel,
                        subject = fs.subject,
                        chapter = fs.chapter,
                        difficulty = fs.difficulty,
                        score = fs.score.toInt(),
                        totalQuestions = fs.totalQuestions.toInt(),
                        accuracyPercent = fs.accuracyPercent.toInt(),
                        xpEarned = fs.xpEarned.toInt(),
                        weakTopicsCsv = fs.weakTopics.joinToString(","),
                        mistakesJson = fs.mistakesJson,
                        createdAtMillis = fs.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                )
            }
            cloud.observeWeakTopics(uid).first().forEach { fs ->
                db.weakTopicDao().upsert(
                    WeakTopicEntity(
                        id = fs.id,
                        userId = uid,
                        subject = fs.subject,
                        chapter = fs.chapter,
                        topic = fs.topic,
                        missCount = fs.missCount.toInt(),
                        lastMissedMillis = fs.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                )
            }
            cloud.observeLockInUploads(uid).first().forEach { fs ->
                db.lockInUploadDao().upsertUpload(
                    LockInUploadEntity(
                        id = fs.id,
                        userId = uid,
                        fileName = fs.fileName,
                        mimeType = fs.mimeType,
                        localUri = "",
                        extractedText = fs.extractedText,
                        detectedSubject = fs.detectedSubject,
                        detectedChapter = fs.detectedChapter,
                        questionNumbering = fs.questionNumbering,
                        createdAtMillis = fs.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                )
            }
            cloud.observeYouTubeEntries(uid).first().forEach { fs ->
                db.youtubeEntryDao().upsert(
                    YouTubeEntryEntity(
                        id = fs.id,
                        userId = uid,
                        externalId = fs.externalId,
                        kind = fs.kind,
                        title = fs.title,
                        channelTitle = fs.channelTitle,
                        description = fs.description,
                        thumbnailUrl = fs.thumbnailUrl,
                        publishedAt = fs.publishedAt,
                        url = fs.url,
                        boardContext = fs.boardContext,
                        saved = fs.saved,
                        watched = fs.watched,
                        updatedAtMillis = fs.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                )
            }
        } catch (e: Exception) {
            Log.w("StudyRepository", "Cloud sync skipped or offline: ${e.message}")
        }
    }

    suspend fun updateAcademicProfile(
        uid: String,
        displayName: String,
        board: EducationBoard,
        level: AcademicLevel,
        stream: PucStream,
        subjects: List<String>,
        dailyGoalMinutes: Int,
        markOnboarded: Boolean = true,
    ) {
        val current = db.userProfileDao().getProfile(uid) ?: return
        val firstSubject = subjects.firstOrNull() ?: current.lastSubject
        val firstChapter = CurriculumCatalog.chaptersFor(board, level, firstSubject).firstOrNull()?.title ?: current.lastChapter
        val updated = current.copy(
            displayName = displayName.trim().ifBlank { current.displayName },
            board = board.name,
            academicLevel = level.name,
            stream = if (level.isPuc) stream.name else PucStream.NONE.name,
            subjectsCsv = subjects.joinToString(","),
            onboarded = markOnboarded || current.onboarded,
            dailyGoalMinutes = dailyGoalMinutes.coerceIn(10, 600),
            lastSubject = firstSubject,
            lastChapter = firstChapter,
            updatedAtMillis = System.currentTimeMillis(),
        )
        db.userProfileDao().upsertProfile(updated)
        cloud.upsertUserProfile(updated)
    }

    suspend fun awardXpAndContinue(
        uid: String,
        xpDelta: Int,
        subject: String? = null,
        chapter: String? = null,
        focusMinutesDelta: Int = 0,
    ) {
        val current = db.userProfileDao().getProfile(uid) ?: return
        val today = todayString()
        val yesterday = yesterdayString()
        val newStreak = when (current.lastStudyDate) {
            today -> current.streakDays.coerceAtLeast(1)
            yesterday -> current.streakDays + 1
            "" -> 1
            else -> 1
        }
        val newTodayFocus = if (current.lastStudyDate == today) {
            current.todayFocusMinutes + focusMinutesDelta
        } else {
            focusMinutesDelta
        }
        val newXp = (current.xp + xpDelta).coerceAtLeast(0)
        val newLevel = 1 + (newXp / 250)
        val updated = current.copy(
            xp = newXp,
            level = newLevel,
            streakDays = newStreak,
            lastStudyDate = today,
            todayFocusMinutes = newTodayFocus,
            lastSubject = subject ?: current.lastSubject,
            lastChapter = chapter ?: current.lastChapter,
            updatedAtMillis = System.currentTimeMillis(),
        )
        db.userProfileDao().upsertProfile(updated)
        cloud.upsertUserProfile(updated)
    }

    suspend fun saveQuizSession(
        uid: String,
        mode: String,
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
        chapter: String,
        difficulty: String,
        score: Int,
        totalQuestions: Int,
        xpEarned: Int,
        weakTopics: List<String>,
        mistakesJson: String,
    ) {
        val accuracy = if (totalQuestions > 0) (score * 100) / totalQuestions else 0
        val session = QuizSessionEntity(
            id = "quiz_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            userId = uid,
            mode = mode,
            board = board.name,
            academicLevel = level.name,
            subject = subject,
            chapter = chapter,
            difficulty = difficulty,
            score = score,
            totalQuestions = totalQuestions,
            accuracyPercent = accuracy,
            xpEarned = xpEarned,
            weakTopicsCsv = weakTopics.distinct().joinToString(","),
            mistakesJson = mistakesJson,
        )
        db.quizSessionDao().insertSession(session)
        cloud.saveQuizSession(session)

        weakTopics.distinct().forEach { topic ->
            val safeId = "wt_${(subject + "_" + topic).replace(Regex("[^a-zA-Z0-9]"), "_").take(60)}"
            val existing = db.weakTopicDao().getById(safeId)
            val updatedTopic = WeakTopicEntity(
                id = safeId,
                userId = uid,
                subject = subject,
                chapter = chapter,
                topic = topic,
                missCount = (existing?.missCount ?: 0) + 1,
                lastMissedMillis = System.currentTimeMillis(),
            )
            db.weakTopicDao().upsert(updatedTopic)
            cloud.upsertWeakTopic(updatedTopic)
        }
        awardXpAndContinue(uid, xpEarned, subject, chapter)
    }

    suspend fun resolveWeakTopic(uid: String, topicId: String) {
        db.weakTopicDao().delete(topicId, uid)
    }

    suspend fun saveNote(note: StudyNoteEntity) {
        db.studyNoteDao().upsertNote(note)
        cloud.upsertNote(note)
        awardXpAndContinue(note.userId, 10, note.subject, note.chapter)
    }

    suspend fun deleteNote(uid: String, noteId: String) {
        db.studyNoteDao().deleteNote(noteId, uid)
        cloud.deleteNote(noteId)
    }

    suspend fun saveLockInUpload(upload: LockInUploadEntity) {
        db.lockInUploadDao().upsertUpload(upload)
        cloud.upsertLockInUpload(upload)
    }

    suspend fun deleteLockInUpload(uid: String, uploadId: String) {
        db.lockInUploadDao().deleteUpload(uploadId, uid)
        cloud.deleteLockInUpload(uploadId)
    }

    suspend fun addAiMessage(
        uid: String,
        channel: String,
        role: String,
        content: String,
        modelUsed: String = "",
        attachmentLabel: String = "",
    ) {
        val msg = AiMessageEntity(
            id = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            userId = uid,
            channel = channel,
            conversationId = "default",
            role = role,
            content = content,
            modelUsed = modelUsed,
            attachmentLabel = attachmentLabel,
            aiGenerated = role == "assistant",
        )
        db.aiMessageDao().insertMessage(msg)
        cloud.saveAiMessage(msg)
    }

    suspend fun clearAiChannel(uid: String, channel: String) {
        db.aiMessageDao().clearChannel(uid, channel)
        cloud.clearAiChannel(channel)
    }

    suspend fun saveFocusSession(uid: String, modeType: String, durationMinutes: Int, subject: String) {
        val session = FocusSessionEntity(
            id = "foc_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            userId = uid,
            modeType = modeType,
            durationMinutes = durationMinutes,
            subject = subject,
            completed = true,
        )
        db.focusSessionDao().insertFocusSession(session)
        cloud.saveFocusSession(session)
        val xp = if (modeType == "POMODORO" || modeType == "CUSTOM") durationMinutes * 2 else 5
        awardXpAndContinue(uid, xp, subject = subject, focusMinutesDelta = durationMinutes)
    }

    suspend fun toggleSaveYouTube(uid: String, item: YouTubeVideoItem, boardContext: String) {
        val docId = "yt_${item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
        val existing = db.youtubeEntryDao().getById(docId)
        val updated = YouTubeEntryEntity(
            id = docId,
            userId = uid,
            externalId = item.id,
            kind = item.kind,
            title = item.title,
            channelTitle = item.channelTitle,
            description = item.description,
            thumbnailUrl = item.thumbnailUrl,
            publishedAt = item.publishedAt,
            url = item.url,
            boardContext = boardContext,
            saved = !(existing?.saved ?: false),
            watched = existing?.watched ?: false,
            updatedAtMillis = System.currentTimeMillis(),
        )
        db.youtubeEntryDao().upsert(updated)
        cloud.upsertYouTubeEntry(updated)
    }

    suspend fun recordYouTubeWatched(uid: String, item: YouTubeVideoItem, boardContext: String) {
        val docId = "yt_${item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
        val existing = db.youtubeEntryDao().getById(docId)
        val updated = YouTubeEntryEntity(
            id = docId,
            userId = uid,
            externalId = item.id,
            kind = item.kind,
            title = item.title,
            channelTitle = item.channelTitle,
            description = item.description,
            thumbnailUrl = item.thumbnailUrl,
            publishedAt = item.publishedAt,
            url = item.url,
            boardContext = boardContext,
            saved = existing?.saved ?: false,
            watched = true,
            updatedAtMillis = System.currentTimeMillis(),
        )
        db.youtubeEntryDao().upsert(updated)
        cloud.upsertYouTubeEntry(updated)
    }

    suspend fun saveCognitiveScore(uid: String, exerciseType: String, score: Int, maxScore: Int, reactionMs: Long, xpReward: Int) {
        val entity = CognitiveScoreEntity(
            id = "cog_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            userId = uid,
            exerciseType = exerciseType,
            score = score,
            maxScore = maxScore,
            reactionMs = reactionMs,
        )
        db.cognitiveScoreDao().insertScore(entity)
        cloud.saveCognitiveScore(entity)
        awardXpAndContinue(uid, xpReward)
    }

    suspend fun cacheTextbookSolution(entity: TextbookSolutionCacheEntity) {
        db.textbookSolutionCacheDao().upsert(entity)
    }

    fun computeBadges(xp: Int, streakDays: Int, quizzesCount: Int, notesCount: Int, focusCount: Int): List<BadgeItem> = listOf(
        BadgeItem("first_sprint", "First Sprint", "Complete your first quiz or study note", 50, xp >= 50 || quizzesCount >= 1 || notesCount >= 1),
        BadgeItem("streak_3", "3-Day Momentum", "Maintain a 3-day study streak", 100, streakDays >= 3),
        BadgeItem("quiz_master", "Quiz Tactician", "Finish 5 practice quizzes", 250, quizzesCount >= 5),
        BadgeItem("scholar_500", "Midnight Scholar", "Earn 500 total XP", 500, xp >= 500),
        BadgeItem("deep_focus", "Deep Focus", "Complete 3 Focus Mode sessions", 300, focusCount >= 3),
        BadgeItem("master_1500", "Board Ranker", "Reach 1,500 XP across subjects", 1500, xp >= 1500),
    )

    fun computeDailyChallenges(
        todayFocusMin: Int,
        todayQuizzes: Int,
        todayNotes: Int,
    ): List<DailyChallenge> = listOf(
        DailyChallenge("dc_quiz", "Complete 1 Practice Quiz", 1, todayQuizzes.coerceAtMost(1), 60, todayQuizzes >= 1),
        DailyChallenge("dc_focus", "Study 25 Focus Minutes", 25, todayFocusMin.coerceAtMost(25), 75, todayFocusMin >= 25),
        DailyChallenge("dc_notes", "Create or Revise 1 Note", 1, todayNotes.coerceAtMost(1), 40, todayNotes >= 1),
    )

    private fun todayString(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    private fun yesterdayString(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
}
