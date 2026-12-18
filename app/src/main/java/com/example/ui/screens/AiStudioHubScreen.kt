package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.UserProfileEntity
import com.example.ui.components.ColorfulTabOption
import com.example.ui.components.EditorialHubTabBar
import com.example.ui.theme.LocalStudyColors
import com.example.ui.viewmodel.AiStudioViewModel

enum class AiStudioTab(val label: String) {
    TUTOR("AI Tutor"),
    VOICE("Voice"),
    ANIMATED("Animated"),
    LOCK_IN("Lock In"),
}

@Composable
fun AiStudioHubScreen(
    activeTab: AiStudioTab,
    onSelectTab: (AiStudioTab) -> Unit,
    profile: UserProfileEntity?,
    settings: AppSettingsSnapshot,
    viewModel: AiStudioViewModel,
) {
    val studyColors = LocalStudyColors.current
    val options = listOf(
        ColorfulTabOption(AiStudioTab.TUTOR, AiStudioTab.TUTOR.label, studyColors.violet, "ai_tab_tutor"),
        ColorfulTabOption(AiStudioTab.VOICE, AiStudioTab.VOICE.label, studyColors.mastery, "ai_tab_voice"),
        ColorfulTabOption(AiStudioTab.ANIMATED, AiStudioTab.ANIMATED.label, studyColors.pink, "ai_tab_animated"),
        ColorfulTabOption(AiStudioTab.LOCK_IN, AiStudioTab.LOCK_IN.label, studyColors.indigo, "ai_tab_lock_in"),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        EditorialHubTabBar(
            options = options,
            selected = activeTab,
            onSelect = onSelectTab,
        )
        when (activeTab) {
            AiStudioTab.TUTOR -> AiTutorScreen(profile = profile, settings = settings, viewModel = viewModel)
            AiStudioTab.VOICE -> VoiceLearningScreen(profile = profile, viewModel = viewModel)
            AiStudioTab.ANIMATED -> AnimatedLearningScreen(profile = profile, viewModel = viewModel)
            AiStudioTab.LOCK_IN -> LockInScreen(profile = profile, settings = settings, viewModel = viewModel)
        }
    }
}
