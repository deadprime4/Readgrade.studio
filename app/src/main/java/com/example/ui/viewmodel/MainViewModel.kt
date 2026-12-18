package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiMessageEntity
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.FocusSessionEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.QuizSessionEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WeakTopicEntity
import com.example.data.repository.StudyRepository
import com.example.model.AcademicLevel
import com.example.model.BadgeItem
import com.example.model.DailyChallenge
import com.example.model.EducationBoard
import com.example.model.PucStream
import com.example.model.ThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardOverviewState(
    val profile: UserProfileEntity? = null,
    val recentQuizzes: List<QuizSessionEntity> = emptyList(),
    val weakTopics: List<WeakTopicEntity> = emptyList(),
    val recentFocus: List<FocusSessionEntity> = emptyList(),
    val recentAi: List<AiMessageEntity> = emptyList(),
    val notesCount: Int = 0,
    val averageAccuracy: Int = 0,
    val badges: List<BadgeItem> = emptyList(),
    val dailyChallenges: List<DailyChallenge> = emptyList(),
)

class MainViewModel(
    private val repository: StudyRepository,
    private val preferencesManager: PreferencesManager,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    private val uid = currentUser.uid

    val settings: StateFlow<AppSettingsSnapshot> = preferencesManager.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettingsSnapshot())

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    val dashboardState: StateFlow<DashboardOverviewState> = combine(
        repository.observeProfile(uid),
        repository.observeQuizSessions(uid),
        repository.observeWeakTopics(uid),
        repository.observeFocusSessions(uid),
        repository.observeNotes(uid),
    ) { profile, quizzes, weakTopics, focusSessions, notes ->
        val avgAcc = if (quizzes.isEmpty()) 0 else quizzes.map { it.accuracyPercent }.average().toInt()
        val xp = profile?.xp ?: 0
        val streak = profile?.streakDays ?: 1
        val todayFocus = profile?.todayFocusMinutes ?: 0
        val badges = repository.computeBadges(xp, streak, quizzes.size, notes.size, focusSessions.size)
        val todayStart = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        val todayQuizCount = quizzes.count { it.createdAtMillis >= todayStart }
        val todayNoteCount = notes.count { it.updatedAtMillis >= todayStart }
        val challenges = repository.computeDailyChallenges(todayFocus, todayQuizCount, todayNoteCount)
        DashboardOverviewState(
            profile = profile,
            recentQuizzes = quizzes.take(10),
            weakTopics = weakTopics,
            recentFocus = focusSessions.take(10),
            notesCount = notes.size,
            averageAccuracy = avgAcc,
            badges = badges,
            dailyChallenges = challenges,
        )
    }.combine(repository.observeRecentAiActivity(uid)) { base, recentAi ->
        base.copy(recentAi = recentAi.take(8))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardOverviewState())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser)
            repository.syncFromCloud(uid)
        }
    }

    fun updateAcademicProfile(
        displayName: String,
        board: EducationBoard,
        level: AcademicLevel,
        stream: PucStream,
        subjects: List<String>,
        dailyGoalMinutes: Int,
    ) {
        viewModelScope.launch {
            repository.updateAcademicProfile(
                uid = uid,
                displayName = displayName,
                board = board,
                level = level,
                stream = stream,
                subjects = subjects,
                dailyGoalMinutes = dailyGoalMinutes,
                markOnboarded = true,
            )
            _syncMessage.value = "Academic profile saved & synced."
        }
    }

    fun resolveWeakTopic(topicId: String) {
        viewModelScope.launch { repository.resolveWeakTopic(uid, topicId) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setTextModel(modelId: String) {
        viewModelScope.launch { preferencesManager.setTextModel(modelId) }
    }

    fun setVisionModel(modelId: String) {
        viewModelScope.launch { preferencesManager.setVisionModel(modelId) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNotificationsEnabled(enabled) }
    }

    fun saveCustomOpenRouterKey(key: String) {
        viewModelScope.launch {
            preferencesManager.saveCustomOpenRouterKey(key)
            _syncMessage.value = if (key.isBlank()) "Cleared custom OpenRouter key." else "Saved encrypted OpenRouter key."
        }
    }

    fun saveCustomYouTubeKey(key: String) {
        viewModelScope.launch {
            preferencesManager.saveCustomYouTubeKey(key)
            _syncMessage.value = if (key.isBlank()) "Cleared custom YouTube key." else "Saved encrypted YouTube key."
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _syncMessage.value = "Syncing with cloud..."
            repository.syncFromCloud(uid)
            _syncMessage.value = "Cloud & local storage synchronized."
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }
}
