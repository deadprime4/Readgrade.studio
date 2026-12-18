package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.local.UserProfileEntity
import com.example.ui.components.ColorfulTabOption
import com.example.ui.components.EditorialHubTabBar
import com.example.ui.theme.LocalStudyColors
import com.example.ui.viewmodel.LibraryViewModel

enum class LibraryTab(val label: String) {
    NOTES("Notes"),
    TEXTBOOKS("Textbooks"),
    YOUTUBE("YouTube"),
}

@Composable
fun LibraryHubScreen(
    activeTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    profile: UserProfileEntity?,
    viewModel: LibraryViewModel,
) {
    val studyColors = LocalStudyColors.current
    val options = listOf(
        ColorfulTabOption(LibraryTab.NOTES, LibraryTab.NOTES.label, studyColors.orange, "library_tab_notes"),
        ColorfulTabOption(LibraryTab.TEXTBOOKS, LibraryTab.TEXTBOOKS.label, studyColors.mastery, "library_tab_textbooks"),
        ColorfulTabOption(LibraryTab.YOUTUBE, LibraryTab.YOUTUBE.label, studyColors.weak, "library_tab_youtube"),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        EditorialHubTabBar(
            options = options,
            selected = activeTab,
            onSelect = onSelectTab,
        )
        when (activeTab) {
            LibraryTab.NOTES -> NotesScreen(profile = profile, viewModel = viewModel)
            LibraryTab.TEXTBOOKS -> TextbookSolutionsScreen(profile = profile, viewModel = viewModel)
            LibraryTab.YOUTUBE -> YouTubeLearningScreen(profile = profile, viewModel = viewModel)
        }
    }
}
