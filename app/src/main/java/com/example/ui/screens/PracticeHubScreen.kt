package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.local.UserProfileEntity
import com.example.ui.components.ColorfulTabOption
import com.example.ui.components.EditorialHubTabBar
import com.example.ui.theme.LocalStudyColors
import com.example.ui.viewmodel.DashboardOverviewState
import com.example.ui.viewmodel.PracticeViewModel

enum class PracticeTab(val label: String) {
    QUIZ("Random Quiz"),
    GAMIFY("Gamify & Boss"),
    FOCUS("Focus Mode"),
}

@Composable
fun PracticeHubScreen(
    activeTab: PracticeTab,
    onSelectTab: (PracticeTab) -> Unit,
    profile: UserProfileEntity?,
    overview: DashboardOverviewState,
    practiceViewModel: PracticeViewModel,
) {
    val studyColors = LocalStudyColors.current
    val options = listOf(
        ColorfulTabOption(PracticeTab.QUIZ, PracticeTab.QUIZ.label, studyColors.sky, "practice_tab_quiz"),
        ColorfulTabOption(PracticeTab.GAMIFY, PracticeTab.GAMIFY.label, studyColors.weak, "practice_tab_gamify"),
        ColorfulTabOption(PracticeTab.FOCUS, PracticeTab.FOCUS.label, studyColors.mastery, "practice_tab_focus"),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        EditorialHubTabBar(
            options = options,
            selected = activeTab,
            onSelect = onSelectTab,
        )
        when (activeTab) {
            PracticeTab.QUIZ -> RandomQuizScreen(profile = profile, viewModel = practiceViewModel)
            PracticeTab.GAMIFY -> GamifyScreen(
                profile = profile,
                overview = overview,
                viewModel = practiceViewModel,
                onStartBossBattle = { onSelectTab(PracticeTab.QUIZ) },
            )
            PracticeTab.FOCUS -> FocusModeScreen(profile = profile, viewModel = practiceViewModel)
        }
    }
}
