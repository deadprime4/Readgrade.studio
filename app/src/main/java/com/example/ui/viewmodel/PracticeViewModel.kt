package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CognitiveScoreEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.QuizSessionEntity
import com.example.data.remote.OpenRouterService
import com.example.data.repository.StudyRepository
import com.example.model.AcademicLevel
import com.example.model.AnswerEvaluation
import com.example.model.CognitiveExerciseType
import com.example.model.DifficultyLevel
import com.example.model.EducationBoard
import com.example.model.QuestionType
import com.example.model.QuizMistakeItem
import com.example.model.QuizQuestion
import com.example.model.QuizResultSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class QuizSessionUiState(
    val active: Boolean = false,
    val isBossBattle: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val board: EducationBoard = EducationBoard.KARNATAKA,
    val level: AcademicLevel = AcademicLevel.CLASS_10,
    val subject: String = "Mathematics",
    val chapter: String = "Arithmetic Progressions",
    val currentDifficulty: DifficultyLevel = DifficultyLevel.EASY,
    val selectedTypes: Set<QuestionType> = setOf(QuestionType.MCQ, QuestionType.FILL_BLANK, QuestionType.TRUE_FALSE),
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val userAnswerDraft: String = "",
    val currentEvaluation: AnswerEvaluation? = null,
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val consecutiveCorrect: Int = 0,
    val mistakes: List<QuizMistakeItem> = emptyList(),
    val weakTopics: List<String> = emptyList(),
    val bossTimerSeconds: Int = 300,
    val summary: QuizResultSummary? = null,
)

enum class FocusPhase(val label: String, val defaultMinutes: Int) {
    POMODORO("Focus Sprint", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15),
    CUSTOM("Custom Focus", 40),
}

data class FocusUiState(
    val phase: FocusPhase = FocusPhase.POMODORO,
    val selectedSubject: String = "Mathematics",
    val customMinutes: Int = 40,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val running: Boolean = false,
    val distractionFree: Boolean = false,
    val statusNote: String? = null,
)

class PracticeViewModel(
    private val repository: StudyRepository,
    private val openRouterService: OpenRouterService,
    private val uid: String,
) : ViewModel() {

    val quizHistory: StateFlow<List<QuizSessionEntity>> = repository.observeQuizSessions(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cognitiveScores: StateFlow<List<CognitiveScoreEntity>> = repository.observeCognitiveScores(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val focusHistory: StateFlow<List<FocusSessionEntity>> = repository.observeFocusSessions(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _quizState = MutableStateFlow(QuizSessionUiState())
    val quizState: StateFlow<QuizSessionUiState> = _quizState.asStateFlow()

    private val _focusState = MutableStateFlow(FocusUiState())
    val focusState: StateFlow<FocusUiState> = _focusState.asStateFlow()

    private val askedPrompts = mutableListOf<String>()
    private var bossTimerJob: Job? = null
    private var focusTimerJob: Job? = null

    fun configureQuiz(
        board: EducationBoard? = null,
        level: AcademicLevel? = null,
        subject: String? = null,
        chapter: String? = null,
        difficulty: DifficultyLevel? = null,
        toggleType: QuestionType? = null,
    ) {
        _quizState.update { cur ->
            val nextTypes = if (toggleType != null) {
                if (cur.selectedTypes.contains(toggleType) && cur.selectedTypes.size > 1) {
                    cur.selectedTypes - toggleType
                } else {
                    cur.selectedTypes + toggleType
                }
            } else cur.selectedTypes
            cur.copy(
                board = board ?: cur.board,
                level = level ?: cur.level,
                subject = subject ?: cur.subject,
                chapter = chapter ?: cur.chapter,
                currentDifficulty = difficulty ?: cur.currentDifficulty,
                selectedTypes = nextTypes,
                error = null,
            )
        }
    }

    fun startRandomQuiz() {
        val st = _quizState.value
        bossTimerJob?.cancel()
        _quizState.update {
            it.copy(
                active = true,
                isBossBattle = false,
                isLoading = true,
                error = null,
                questions = emptyList(),
                currentIndex = 0,
                userAnswerDraft = "",
                currentEvaluation = null,
                answeredCount = 0,
                correctCount = 0,
                consecutiveCorrect = 0,
                mistakes = emptyList(),
                weakTopics = emptyList(),
                summary = null,
            )
        }
        viewModelScope.launch {
            val res = openRouterService.generateQuizQuestions(
                board = st.board,
                level = st.level,
                subject = st.subject,
                chapter = st.chapter,
                difficulty = st.currentDifficulty,
                questionTypes = st.selectedTypes.toList(),
                count = 5,
                sourceContext = "",
                previousPrompts = askedPrompts,
            )
            res.fold(
                onSuccess = { qs ->
                    askedPrompts.addAll(qs.map { it.prompt })
                    _quizState.update { it.copy(isLoading = false, questions = qs) }
                },
                onFailure = { err ->
                    _quizState.update { it.copy(isLoading = false, active = false, error = err.message) }
                }
            )
        }
    }

    fun startBossBattle(board: EducationBoard, level: AcademicLevel, subject: String, chapter: String) {
        bossTimerJob?.cancel()
        _quizState.update {
            it.copy(
                active = true,
                isBossBattle = true,
                isLoading = true,
                error = null,
                board = board,
                level = level,
                subject = subject,
                chapter = chapter,
                currentDifficulty = DifficultyLevel.MEDIUM,
                questions = emptyList(),
                currentIndex = 0,
                userAnswerDraft = "",
                currentEvaluation = null,
                answeredCount = 0,
                correctCount = 0,
                consecutiveCorrect = 0,
                mistakes = emptyList(),
                weakTopics = emptyList(),
                bossTimerSeconds = 360,
                summary = null,
            )
        }
        viewModelScope.launch {
            val res = openRouterService.generateQuizQuestions(
                board = board,
                level = level,
                subject = subject,
                chapter = chapter,
                difficulty = DifficultyLevel.MEDIUM,
                questionTypes = listOf(QuestionType.MCQ, QuestionType.TRUE_FALSE, QuestionType.ONE_WORD, QuestionType.FILL_BLANK),
                count = 10,
                sourceContext = "Make questions progressively harder from Easy (Q1-Q3) to Medium (Q4-Q6) to Hard/Board Exam (Q7-Q10).",
                previousPrompts = askedPrompts,
            )
            res.fold(
                onSuccess = { qs ->
                    val padded = qs.take(10)
                    askedPrompts.addAll(padded.map { it.prompt })
                    _quizState.update { it.copy(isLoading = false, questions = padded) }
                    startBossTimer()
                },
                onFailure = { err ->
                    _quizState.update { it.copy(isLoading = false, active = false, isBossBattle = false, error = err.message) }
                }
            )
        }
    }

    private fun startBossTimer() {
        bossTimerJob?.cancel()
        bossTimerJob = viewModelScope.launch {
            while (_quizState.value.active && _quizState.value.isBossBattle && _quizState.value.bossTimerSeconds > 0) {
                delay(1000L)
                _quizState.update { it.copy(bossTimerSeconds = (it.bossTimerSeconds - 1).coerceAtLeast(0)) }
            }
            if (_quizState.value.active && _quizState.value.isBossBattle && _quizState.value.bossTimerSeconds == 0) {
                finishQuizSession()
            }
        }
    }

    fun updateAnswerDraft(value: String) {
        _quizState.update { it.copy(userAnswerDraft = value) }
    }

    fun submitAnswer(explicitAnswer: String? = null) {
        val st = _quizState.value
        val question = st.questions.getOrNull(st.currentIndex) ?: return
        if (st.currentEvaluation != null) return
        val answer = (explicitAnswer ?: st.userAnswerDraft).trim()
        if (answer.isBlank()) return

        _quizState.update { it.copy(userAnswerDraft = answer, isLoading = true) }

        viewModelScope.launch {
            val fastExact = question.type == QuestionType.MCQ ||
                question.type == QuestionType.TRUE_FALSE ||
                (question.type == QuestionType.ONE_WORD && answer.equals(question.correctAnswer.trim(), ignoreCase = true))

            val eval: AnswerEvaluation = if (fastExact) {
                val ok = answer.equals(question.correctAnswer.trim(), ignoreCase = true)
                AnswerEvaluation(
                    isCorrect = ok,
                    scorePercent = if (ok) 100 else 0,
                    feedback = if (ok) "Correct!" else "Expected: ${question.correctAnswer}",
                    correctAnswer = question.correctAnswer,
                    explanation = question.explanation,
                    weakTopic = if (ok) null else question.topic,
                )
            } else {
                openRouterService.evaluateStudentAnswer(question, answer).getOrElse {
                    val ok = answer.equals(question.correctAnswer.trim(), ignoreCase = true)
                    AnswerEvaluation(
                        isCorrect = ok,
                        scorePercent = if (ok) 100 else 0,
                        feedback = if (ok) "Matched expected answer." else "Compare with model answer below.",
                        correctAnswer = question.correctAnswer,
                        explanation = question.explanation,
                        weakTopic = if (ok) null else question.topic,
                    )
                }
            }
            applyEvaluation(question, answer, eval)
        }
    }

    fun revealIdk() {
        val st = _quizState.value
        val question = st.questions.getOrNull(st.currentIndex) ?: return
        if (st.currentEvaluation != null) return
        val eval = AnswerEvaluation(
            isCorrect = false,
            scorePercent = 0,
            feedback = "Answer revealed (IDK). Review the explanation below.",
            correctAnswer = question.correctAnswer,
            explanation = question.explanation,
            weakTopic = question.topic,
        )
        applyEvaluation(question, "IDK (Revealed)", eval)
    }

    private fun applyEvaluation(question: QuizQuestion, answer: String, eval: AnswerEvaluation) {
        _quizState.update { cur ->
            val nextStreak = if (eval.isCorrect) cur.consecutiveCorrect + 1 else 0
            val nextDiff = if (nextStreak >= 2) cur.currentDifficulty.nextHarder() else cur.currentDifficulty
            val newMistakes = if (eval.isCorrect) cur.mistakes else cur.mistakes + QuizMistakeItem(
                question = question.prompt,
                userAnswer = answer,
                correctAnswer = question.correctAnswer,
                explanation = eval.explanation,
                topic = question.topic,
            )
            val newWeak = if (eval.weakTopic != null) (cur.weakTopics + eval.weakTopic).distinct() else cur.weakTopics
            cur.copy(
                isLoading = false,
                currentEvaluation = eval,
                answeredCount = cur.answeredCount + 1,
                correctCount = cur.correctCount + if (eval.isCorrect) 1 else 0,
                consecutiveCorrect = nextStreak,
                currentDifficulty = nextDiff,
                mistakes = newMistakes,
                weakTopics = newWeak,
            )
        }
    }

    fun nextQuestionOrFetchMore() {
        val st = _quizState.value
        val nextIdx = st.currentIndex + 1
        if (nextIdx < st.questions.size) {
            _quizState.update {
                it.copy(currentIndex = nextIdx, userAnswerDraft = "", currentEvaluation = null)
            }
        } else if (st.isBossBattle) {
            finishQuizSession()
        } else {
            // Progressive random mode: fetch next batch at currentDifficulty without duplicates
            _quizState.update { it.copy(isLoading = true, currentEvaluation = null, userAnswerDraft = "") }
            viewModelScope.launch {
                val res = openRouterService.generateQuizQuestions(
                    board = st.board,
                    level = st.level,
                    subject = st.subject,
                    chapter = st.chapter,
                    difficulty = st.currentDifficulty,
                    questionTypes = st.selectedTypes.toList(),
                    count = 5,
                    sourceContext = "",
                    previousPrompts = askedPrompts,
                )
                res.fold(
                    onSuccess = { qs ->
                        askedPrompts.addAll(qs.map { it.prompt })
                        _quizState.update {
                            it.copy(
                                isLoading = false,
                                questions = it.questions + qs,
                                currentIndex = nextIdx,
                            )
                        }
                    },
                    onFailure = { err ->
                        _quizState.update { it.copy(isLoading = false, error = err.message) }
                    }
                )
            }
        }
    }

    fun finishQuizSession() {
        bossTimerJob?.cancel()
        val st = _quizState.value
        val answered = st.answeredCount
        val correct = st.correctCount
        val accuracy = if (answered > 0) (correct * 100) / answered else 0
        val xpEarned = (correct * 15 * st.currentDifficulty.xpMultiplier) + if (st.isBossBattle && accuracy >= 60) 60 else 10
        val mode = if (st.isBossBattle) "BOSS_BATTLE" else "RANDOM"

        val mistakesArr = JSONArray()
        st.mistakes.forEach { m ->
            mistakesArr.put(
                JSONObject().apply {
                    put("question", m.question)
                    put("userAnswer", m.userAnswer)
                    put("correctAnswer", m.correctAnswer)
                    put("explanation", m.explanation)
                    put("topic", m.topic)
                }
            )
        }

        val summary = QuizResultSummary(
            mode = mode,
            subject = st.subject,
            chapter = st.chapter,
            totalAnswered = answered,
            correctCount = correct,
            accuracyPercent = accuracy,
            xpEarned = xpEarned,
            weakTopics = st.weakTopics,
            mistakes = st.mistakes,
        )

        _quizState.update { it.copy(active = false, isBossBattle = false, summary = summary) }

        if (answered > 0) {
            viewModelScope.launch {
                repository.saveQuizSession(
                    uid = uid,
                    mode = mode,
                    board = st.board,
                    level = st.level,
                    subject = st.subject,
                    chapter = st.chapter,
                    difficulty = st.currentDifficulty.name,
                    score = correct,
                    totalQuestions = answered,
                    xpEarned = xpEarned,
                    weakTopics = st.weakTopics,
                    mistakesJson = mistakesArr.toString(),
                )
            }
        }
    }

    fun dismissQuizSummary() {
        _quizState.update { it.copy(summary = null, error = null) }
    }

    fun saveCognitiveResult(type: CognitiveExerciseType, score: Int, maxScore: Int, reactionMs: Long) {
        viewModelScope.launch {
            val earned = if (score > 0) type.xpReward else 10
            repository.saveCognitiveScore(uid, type.name, score, maxScore, reactionMs, earned)
        }
    }

    // Focus Mode Timer
    fun selectFocusPhase(phase: FocusPhase) {
        focusTimerJob?.cancel()
        val mins = if (phase == FocusPhase.CUSTOM) _focusState.value.customMinutes else phase.defaultMinutes
        _focusState.update {
            it.copy(
                phase = phase,
                running = false,
                totalSeconds = mins * 60,
                remainingSeconds = mins * 60,
                statusNote = null,
            )
        }
    }

    fun setFocusSubject(subject: String) {
        _focusState.update { it.copy(selectedSubject = subject) }
    }

    fun setCustomFocusMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(5, 120)
        _focusState.update {
            val sec = clamped * 60
            it.copy(
                phase = FocusPhase.CUSTOM,
                customMinutes = clamped,
                running = false,
                totalSeconds = sec,
                remainingSeconds = sec,
            )
        }
    }

    fun toggleFocusDistractionFree(enabled: Boolean) {
        _focusState.update { it.copy(distractionFree = enabled) }
    }

    fun toggleFocusRunning() {
        val st = _focusState.value
        if (st.running) {
            focusTimerJob?.cancel()
            _focusState.update { it.copy(running = false) }
        } else {
            _focusState.update { it.copy(running = true, statusNote = null) }
            focusTimerJob = viewModelScope.launch {
                while (_focusState.value.running && _focusState.value.remainingSeconds > 0) {
                    delay(1000L)
                    _focusState.update { cur ->
                        cur.copy(remainingSeconds = (cur.remainingSeconds - 1).coerceAtLeast(0))
                    }
                }
                if (_focusState.value.running && _focusState.value.remainingSeconds == 0) {
                    completeFocusSession()
                }
            }
        }
    }

    fun resetFocusTimer() {
        focusTimerJob?.cancel()
        val st = _focusState.value
        _focusState.update {
            it.copy(running = false, remainingSeconds = st.totalSeconds, statusNote = null)
        }
    }

    fun completeFocusSessionEarly() {
        val st = _focusState.value
        val elapsedMin = ((st.totalSeconds - st.remainingSeconds) / 60).coerceAtLeast(1)
        focusTimerJob?.cancel()
        _focusState.update {
            it.copy(running = false, remainingSeconds = st.totalSeconds, distractionFree = false, statusNote = "Saved $elapsedMin min focus session!")
        }
        viewModelScope.launch {
            repository.saveFocusSession(uid, st.phase.name, elapsedMin, st.selectedSubject)
        }
    }

    private fun completeFocusSession() {
        val st = _focusState.value
        val mins = (st.totalSeconds / 60).coerceAtLeast(1)
        _focusState.update {
            it.copy(running = false, remainingSeconds = st.totalSeconds, distractionFree = false, statusNote = "Completed $mins min ${st.phase.label}!")
        }
        viewModelScope.launch {
            repository.saveFocusSession(uid, st.phase.name, mins, st.selectedSubject)
        }
    }

    override fun onCleared() {
        super.onCleared()
        bossTimerJob?.cancel()
        focusTimerJob?.cancel()
    }
}
