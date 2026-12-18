package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiMessageEntity
import com.example.data.local.LockInUploadEntity
import com.example.data.remote.ChatPromptMessage
import com.example.data.remote.OpenRouterService
import com.example.data.repository.StudyRepository
import com.example.model.AcademicLevel
import com.example.model.AnimatedLessonSpec
import com.example.model.AnswerEvaluation
import com.example.model.DifficultyLevel
import com.example.model.EducationBoard
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.example.util.OcrAndPdfHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PendingAttachment(
    val fileName: String,
    val mimeType: String,
    val extractedText: String,
    val imageDataUrl: String?,
)

data class TutorUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedSubject: String = "Mathematics",
    val useTextbookContext: Boolean = true,
    val pendingAttachments: List<PendingAttachment> = emptyList(),
)

data class VoiceUiState(
    val isListening: Boolean = false,
    val isLoading: Boolean = false,
    val isSpeaking: Boolean = false,
    val autoReadAloud: Boolean = true,
    val transcript: String = "",
    val error: String? = null,
    val pendingAttachment: PendingAttachment? = null,
)

data class AnimatedUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val topic: String = "Faraday's Law of Electromagnetic Induction",
    val diagramType: String = "flowchart",
    val difficulty: String = "Standard",
    val spec: AnimatedLessonSpec? = null,
    val currentStepIndex: Int = 0,
    val isPlaying: Boolean = false,
)

data class LockInUiState(
    val isProcessingUpload: Boolean = false,
    val isGeneratingQuiz: Boolean = false,
    val isChatLoading: Boolean = false,
    val error: String? = null,
    val selectedTypes: Set<QuestionType> = setOf(QuestionType.MCQ, QuestionType.FILL_BLANK, QuestionType.SHORT_ANSWER),
    val difficulty: DifficultyLevel = DifficultyLevel.MEDIUM,
    val questions: List<QuizQuestion> = emptyList(),
    val currentQIndex: Int = 0,
    val answerDraft: String = "",
    val evaluation: AnswerEvaluation? = null,
    val score: Int = 0,
    val answered: Int = 0,
    val weakTopics: List<String> = emptyList(),
    val revisionSuggestion: String? = null,
)

class AiStudioViewModel(
    private val repository: StudyRepository,
    private val openRouterService: OpenRouterService,
    private val uid: String,
) : ViewModel() {

    val tutorMessages: StateFlow<List<AiMessageEntity>> = repository.observeAiMessages(uid, "TUTOR")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val voiceMessages: StateFlow<List<AiMessageEntity>> = repository.observeAiMessages(uid, "VOICE")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val animatedFollowUps: StateFlow<List<AiMessageEntity>> = repository.observeAiMessages(uid, "ANIMATED")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val lockInUploads: StateFlow<List<LockInUploadEntity>> = repository.observeLockInUploads(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val lockInChatMessages: StateFlow<List<AiMessageEntity>> = repository.observeAiMessages(uid, "LOCK_IN")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _tutorState = MutableStateFlow(TutorUiState())
    val tutorState: StateFlow<TutorUiState> = _tutorState.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _animatedState = MutableStateFlow(AnimatedUiState())
    val animatedState: StateFlow<AnimatedUiState> = _animatedState.asStateFlow()

    private val _lockInState = MutableStateFlow(LockInUiState())
    val lockInState: StateFlow<LockInUiState> = _lockInState.asStateFlow()

    // --- AI TUTOR ---
    fun setTutorSubject(subject: String) {
        _tutorState.update { it.copy(selectedSubject = subject) }
    }

    fun setUseTextbookContext(enabled: Boolean) {
        _tutorState.update { it.copy(useTextbookContext = enabled) }
    }

    fun attachFileToTutor(context: Context, uri: Uri, isPdf: Boolean) {
        viewModelScope.launch {
            _tutorState.update { it.copy(isLoading = true, error = null) }
            val res = if (isPdf) OcrAndPdfHelper.processPdfUri(context, uri) else OcrAndPdfHelper.processImageUri(context, uri)
            res.fold(
                onSuccess = { att ->
                    _tutorState.update {
                        it.copy(
                            isLoading = false,
                            pendingAttachments = it.pendingAttachments + PendingAttachment(
                                att.fileName, att.mimeType, att.extractedText, att.previewBase64DataUrl
                            )
                        )
                    }
                },
                onFailure = { e -> _tutorState.update { it.copy(isLoading = false, error = e.localizedMessage) } }
            )
        }
    }

    fun removePendingTutorAttachment(index: Int) {
        _tutorState.update {
            it.copy(pendingAttachments = it.pendingAttachments.filterIndexed { i, _ -> i != index })
        }
    }

    fun sendTutorPrompt(board: EducationBoard, level: AcademicLevel, promptText: String) {
        val trimmed = promptText.trim()
        val attachments = _tutorState.value.pendingAttachments
        if (trimmed.isBlank() && attachments.isEmpty()) return

        val finalPrompt = buildString {
            if (trimmed.isNotBlank()) append(trimmed) else append("Please analyze and explain the attached material.")
            val ocrParts = attachments.mapNotNull { att ->
                att.extractedText.takeIf { it.isNotBlank() }?.let { "[${att.fileName}]:\n$it" }
            }
            if (ocrParts.isNotEmpty()) {
                append("\n\nExtracted text from attachments:\n").append(ocrParts.joinToString("\n\n"))
            }
        }
        val imageUrls = attachments.mapNotNull { it.imageDataUrl }
        val attachmentLabel = attachments.joinToString(", ") { it.fileName }
        val textbookContext = if (_tutorState.value.useTextbookContext) {
            lockInUploads.value.joinToString("\n\n") { "[${it.detectedSubject} - ${it.detectedChapter}]: ${it.extractedText.take(1500)}" }
        } else ""

        _tutorState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            val history = tutorMessages.value.takeLast(8).map { ChatPromptMessage(it.role, it.content) }
            val result = openRouterService.tutorChat(
                board = board,
                level = level,
                subject = _tutorState.value.selectedSubject,
                history = history,
                userPrompt = finalPrompt,
                textbookContext = textbookContext,
                imageDataUrls = imageUrls,
            )
            result.fold(
                onSuccess = { (reply, modelUsed) ->
                    repository.addAiMessage(uid, "TUTOR", "user", trimmed.ifBlank { "Analyze attachment" }, attachmentLabel = attachmentLabel)
                    repository.addAiMessage(uid, "TUTOR", "assistant", reply, modelUsed = modelUsed)
                    repository.awardXpAndContinue(uid, 10)
                    _tutorState.update { it.copy(isLoading = false, pendingAttachments = emptyList()) }
                },
                onFailure = { err ->
                    _tutorState.update { it.copy(isLoading = false, error = err.message) }
                }
            )
        }
    }

    fun clearTutorChat() {
        viewModelScope.launch { repository.clearAiChannel(uid, "TUTOR") }
    }

    // --- VOICE LEARNING ---
    fun setVoiceTranscript(text: String) {
        _voiceState.update { it.copy(transcript = text, error = null) }
    }

    fun setVoiceListening(listening: Boolean) {
        _voiceState.update { it.copy(isListening = listening) }
    }

    fun setVoiceSpeaking(speaking: Boolean) {
        _voiceState.update { it.copy(isSpeaking = speaking) }
    }

    fun setVoiceAutoRead(enabled: Boolean) {
        _voiceState.update { it.copy(autoReadAloud = enabled) }
    }

    fun setVoiceError(msg: String?) {
        _voiceState.update { it.copy(error = msg, isListening = false) }
    }

    fun attachFileToVoice(context: Context, uri: Uri, isPdf: Boolean) {
        viewModelScope.launch {
            _voiceState.update { it.copy(isLoading = true, error = null) }
            val res = if (isPdf) OcrAndPdfHelper.processPdfUri(context, uri) else OcrAndPdfHelper.processImageUri(context, uri)
            res.fold(
                onSuccess = { att ->
                    _voiceState.update {
                        it.copy(
                            isLoading = false,
                            pendingAttachment = PendingAttachment(att.fileName, att.mimeType, att.extractedText, att.previewBase64DataUrl)
                        )
                    }
                },
                onFailure = { e -> _voiceState.update { it.copy(isLoading = false, error = e.localizedMessage) } }
            )
        }
    }

    fun clearPendingVoiceAttachment() {
        _voiceState.update { it.copy(pendingAttachment = null) }
    }

    fun sendVoicePrompt(board: EducationBoard, level: AcademicLevel, subject: String, onSpeakReply: (String) -> Unit) {
        val text = _voiceState.value.transcript.trim()
        val att = _voiceState.value.pendingAttachment
        if (text.isBlank() && att == null) return

        val prompt = buildString {
            append(if (text.isNotBlank()) text else "Generate 3 quick voice-friendly practice questions from this material.")
            if (att != null && att.extractedText.isNotBlank()) {
                append("\n\nUploaded notes (${att.fileName}):\n${att.extractedText.take(3500)}")
            }
        }
        val images = listOfNotNull(att?.imageDataUrl)

        _voiceState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val history = voiceMessages.value.takeLast(6).map { ChatPromptMessage(it.role, it.content) }
            val res = openRouterService.tutorChat(
                board = board,
                level = level,
                subject = subject,
                history = history,
                userPrompt = "$prompt\n\n(Respond concisely and clearly so it sounds natural when read aloud.)",
                textbookContext = "",
                imageDataUrls = images,
            )
            res.fold(
                onSuccess = { (reply, modelUsed) ->
                    repository.addAiMessage(uid, "VOICE", "user", text.ifBlank { "Voice material upload" }, attachmentLabel = att?.fileName.orEmpty())
                    repository.addAiMessage(uid, "VOICE", "assistant", reply, modelUsed = modelUsed)
                    repository.awardXpAndContinue(uid, 10)
                    _voiceState.update { it.copy(isLoading = false, transcript = "", pendingAttachment = null) }
                    if (_voiceState.value.autoReadAloud) onSpeakReply(reply)
                },
                onFailure = { e -> _voiceState.update { it.copy(isLoading = false, error = e.message) } }
            )
        }
    }

    fun clearVoiceChat() {
        viewModelScope.launch { repository.clearAiChannel(uid, "VOICE") }
    }

    // --- ANIMATED LEARNING ---
    fun configureAnimated(topic: String? = null, diagramType: String? = null, difficulty: String? = null) {
        _animatedState.update {
            it.copy(
                topic = topic ?: it.topic,
                diagramType = diagramType ?: it.diagramType,
                difficulty = difficulty ?: it.difficulty,
            )
        }
    }

    fun generateAnimatedLesson(board: EducationBoard, level: AcademicLevel, subject: String) {
        val st = _animatedState.value
        if (st.topic.isBlank()) return
        _animatedState.update { it.copy(isLoading = true, error = null, isPlaying = false) }
        viewModelScope.launch {
            val res = openRouterService.generateAnimatedLesson(
                board = board,
                level = level,
                subject = subject,
                topic = st.topic,
                diagramType = st.diagramType,
                difficulty = st.difficulty,
            )
            res.fold(
                onSuccess = { spec ->
                    _animatedState.update {
                        it.copy(isLoading = false, spec = spec, currentStepIndex = 0, isPlaying = true)
                    }
                    repository.awardXpAndContinue(uid, 15, subject, st.topic)
                },
                onFailure = { e -> _animatedState.update { it.copy(isLoading = false, error = e.message) } }
            )
        }
    }

    fun setAnimatedPlaying(playing: Boolean) {
        _animatedState.update { it.copy(isPlaying = playing) }
    }

    fun setAnimatedStep(index: Int) {
        val max = (_animatedState.value.spec?.steps?.size ?: 1) - 1
        _animatedState.update { it.copy(currentStepIndex = index.coerceIn(0, max.coerceAtLeast(0))) }
    }

    fun askAnimatedFollowUp(board: EducationBoard, level: AcademicLevel, subject: String, question: String) {
        val q = question.trim()
        if (q.isBlank()) return
        val spec = _animatedState.value.spec
        val contextText = if (spec != null) {
            "Current animated lesson: ${spec.topic} (${spec.diagramType}, ${spec.difficulty}). Summary: ${spec.summary}"
        } else ""
        _animatedState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val res = openRouterService.tutorChat(
                board = board,
                level = level,
                subject = subject,
                history = animatedFollowUps.value.takeLast(6).map { ChatPromptMessage(it.role, it.content) },
                userPrompt = q,
                textbookContext = contextText,
            )
            res.fold(
                onSuccess = { (reply, model) ->
                    repository.addAiMessage(uid, "ANIMATED", "user", q)
                    repository.addAiMessage(uid, "ANIMATED", "assistant", reply, modelUsed = model)
                    _animatedState.update { it.copy(isLoading = false) }
                },
                onFailure = { e -> _animatedState.update { it.copy(isLoading = false, error = e.message) } }
            )
        }
    }

    // --- LOCK IN WORKSPACE ---
    fun addLockInUpload(context: Context, uri: Uri, isPdf: Boolean, useVisionEnhancement: Boolean) {
        viewModelScope.launch {
            _lockInState.update { it.copy(isProcessingUpload = true, error = null) }
            val processed = if (isPdf) OcrAndPdfHelper.processPdfUri(context, uri) else OcrAndPdfHelper.processImageUri(context, uri)
            processed.fold(
                onSuccess = { att ->
                    var finalText = att.extractedText
                    var subject = "General"
                    var chapter = "Uploaded Study Page"
                    var qNum = "Auto-detected"

                    val aiMeta = openRouterService.extractMetadataAndVisionOcr(
                        rawOcrText = att.extractedText,
                        imageDataUrl = if (useVisionEnhancement) att.previewBase64DataUrl else null,
                    )
                    aiMeta.onSuccess { (subj, chap, qAndClean) ->
                        subject = subj
                        chapter = chap
                        val split = qAndClean.split("|||")
                        qNum = split.firstOrNull().orEmpty().ifBlank { "Detected" }
                        val clean = split.getOrNull(1).orEmpty()
                        if (clean.isNotBlank() && (finalText.isBlank() || useVisionEnhancement)) {
                            finalText = clean
                        }
                    }

                    val entity = LockInUploadEntity(
                        id = "up_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                        userId = uid,
                        fileName = att.fileName,
                        mimeType = att.mimeType,
                        localUri = uri.toString(),
                        extractedText = finalText.ifBlank { "No text detected. Tap Edit to enter notes manually." },
                        detectedSubject = subject,
                        detectedChapter = chapter,
                        questionNumbering = qNum,
                    )
                    repository.saveLockInUpload(entity)
                    _lockInState.update { it.copy(isProcessingUpload = false) }
                },
                onFailure = { e ->
                    _lockInState.update { it.copy(isProcessingUpload = false, error = e.localizedMessage) }
                }
            )
        }
    }

    fun updateLockInUploadText(upload: LockInUploadEntity, newText: String, newSubject: String, newChapter: String) {
        viewModelScope.launch {
            repository.saveLockInUpload(
                upload.copy(
                    extractedText = newText,
                    detectedSubject = newSubject,
                    detectedChapter = newChapter,
                )
            )
        }
    }

    fun deleteLockInUpload(uploadId: String) {
        viewModelScope.launch { repository.deleteLockInUpload(uid, uploadId) }
    }

    fun toggleLockInQuestionType(type: QuestionType) {
        _lockInState.update { cur ->
            val next = if (cur.selectedTypes.contains(type) && cur.selectedTypes.size > 1) {
                cur.selectedTypes - type
            } else cur.selectedTypes + type
            cur.copy(selectedTypes = next)
        }
    }

    fun generateLockInQuestions(board: EducationBoard, level: AcademicLevel) {
        val uploads = lockInUploads.value
        if (uploads.isEmpty()) {
            _lockInState.update { it.copy(error = "Upload at least one textbook photo, PDF, or note first.") }
            return
        }
        val combinedText = uploads.joinToString("\n\n") {
            "File: ${it.fileName} | Subject: ${it.detectedSubject} | Chapter: ${it.detectedChapter}\n${it.extractedText}"
        }
        val mainSubj = uploads.first().detectedSubject
        val mainChap = uploads.first().detectedChapter

        _lockInState.update { it.copy(isGeneratingQuiz = true, error = null, evaluation = null, answerDraft = "") }
        viewModelScope.launch {
            val res = openRouterService.generateQuizQuestions(
                board = board,
                level = level,
                subject = mainSubj,
                chapter = mainChap,
                difficulty = _lockInState.value.difficulty,
                questionTypes = _lockInState.value.selectedTypes.toList(),
                count = 5,
                sourceContext = combinedText,
                previousPrompts = _lockInState.value.questions.map { it.prompt },
            )
            res.fold(
                onSuccess = { qs ->
                    _lockInState.update {
                        it.copy(isGeneratingQuiz = false, questions = qs, currentQIndex = 0, evaluation = null, answerDraft = "")
                    }
                },
                onFailure = { e -> _lockInState.update { it.copy(isGeneratingQuiz = false, error = e.message) } }
            )
        }
    }

    fun updateLockInAnswerDraft(text: String) {
        _lockInState.update { it.copy(answerDraft = text) }
    }

    fun submitLockInAnswer(board: EducationBoard, level: AcademicLevel, explicit: String? = null) {
        val st = _lockInState.value
        val q = st.questions.getOrNull(st.currentQIndex) ?: return
        if (st.evaluation != null) return
        val ans = (explicit ?: st.answerDraft).trim()
        if (ans.isBlank()) return

        _lockInState.update { it.copy(answerDraft = ans, isGeneratingQuiz = true) }
        viewModelScope.launch {
            val eval = openRouterService.evaluateStudentAnswer(q, ans).getOrElse {
                val ok = ans.equals(q.correctAnswer.trim(), ignoreCase = true)
                AnswerEvaluation(ok, if (ok) 100 else 0, if (ok) "Correct!" else "Expected: ${q.correctAnswer}", q.correctAnswer, q.explanation, if (ok) null else q.topic)
            }
            val nextScore = st.score + if (eval.isCorrect) 1 else 0
            val nextAnswered = st.answered + 1
            val nextWeak = if (eval.weakTopic != null) (st.weakTopics + eval.weakTopic).distinct() else st.weakTopics
            val nextDiff = if (eval.isCorrect) st.difficulty.nextHarder() else st.difficulty
            val suggestion = if (!eval.isCorrect) "Revise '${q.topic}' in your uploaded notes before retrying." else null

            _lockInState.update {
                it.copy(
                    isGeneratingQuiz = false,
                    evaluation = eval,
                    score = nextScore,
                    answered = nextAnswered,
                    weakTopics = nextWeak,
                    difficulty = nextDiff,
                    revisionSuggestion = suggestion ?: it.revisionSuggestion,
                )
            }
            if (nextAnswered % 3 == 0 || st.currentQIndex == st.questions.lastIndex) {
                val first = lockInUploads.value.firstOrNull()
                repository.saveQuizSession(
                    uid = uid,
                    mode = "LOCK_IN",
                    board = board,
                    level = level,
                    subject = first?.detectedSubject ?: "Revision",
                    chapter = first?.detectedChapter ?: "Lock In",
                    difficulty = nextDiff.name,
                    score = nextScore,
                    totalQuestions = nextAnswered,
                    xpEarned = nextScore * 20 + 15,
                    weakTopics = nextWeak,
                    mistakesJson = "[]",
                )
            }
        }
    }

    fun nextLockInQuestion() {
        _lockInState.update {
            if (it.currentQIndex + 1 < it.questions.size) {
                it.copy(currentQIndex = it.currentQIndex + 1, evaluation = null, answerDraft = "")
            } else it
        }
    }

    fun sendLockInChat(board: EducationBoard, level: AcademicLevel, prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank()) return
        val uploadsContext = lockInUploads.value.joinToString("\n\n") {
            "[${it.fileName} - ${it.detectedSubject} / ${it.detectedChapter}]:\n${it.extractedText}"
        }
        if (uploadsContext.isBlank()) {
            _lockInState.update { it.copy(error = "Upload study material first so Lock In AI can ground answers in your pages.") }
            return
        }
        _lockInState.update { it.copy(isChatLoading = true, error = null) }
        viewModelScope.launch {
            val history = lockInChatMessages.value.takeLast(8).map { ChatPromptMessage(it.role, it.content) }
            val res = openRouterService.tutorChat(
                board = board,
                level = level,
                subject = lockInUploads.value.firstOrNull()?.detectedSubject ?: "Revision",
                history = history,
                userPrompt = trimmed,
                textbookContext = uploadsContext,
            )
            res.fold(
                onSuccess = { (reply, model) ->
                    repository.addAiMessage(uid, "LOCK_IN", "user", trimmed)
                    repository.addAiMessage(uid, "LOCK_IN", "assistant", reply, modelUsed = model)
                    _lockInState.update { it.copy(isChatLoading = false) }
                },
                onFailure = { e -> _lockInState.update { it.copy(isChatLoading = false, error = e.message) } }
            )
        }
    }

    // CRITICAL REQUIREMENT: Clear Chat must NOT delete uploads, extracted content, scores, or progress!
    fun clearLockInChatOnly() {
        viewModelScope.launch {
            repository.clearAiChannel(uid, "LOCK_IN")
        }
    }
}
