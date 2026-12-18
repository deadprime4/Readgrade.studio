package com.example.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.CurriculumCatalog
import com.example.model.EducationBoard
import com.example.model.PucStream
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    profile: UserProfileEntity,
    onCompleteSetup: (
        displayName: String,
        board: EducationBoard,
        level: AcademicLevel,
        stream: PucStream,
        subjects: List<String>,
        dailyGoalMinutes: Int,
    ) -> Unit,
) {
    val studyColors = LocalStudyColors.current
    var name by remember(profile.uid) { mutableStateOf(profile.displayName) }
    var board by remember(profile.uid) { mutableStateOf(EducationBoard.fromString(profile.board)) }
    var level by remember(profile.uid) { mutableStateOf(AcademicLevel.fromString(profile.academicLevel)) }
    var stream by remember(profile.uid) { mutableStateOf(PucStream.fromString(profile.stream)) }
    var selectedSubjects by remember(level, stream) {
        mutableStateOf(CurriculumCatalog.availableSubjects(level, stream))
    }
    var dailyGoal by remember(profile.uid) { mutableIntStateOf(profile.dailyGoalMinutes) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column {
                Text("SETUP", style = MonoLabelStyle, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text("Configure Your Curriculum", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Choose your board, academic level, and enrolled subjects to tailor quizzes, textbooks, and AI explanations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = studyColors.subtleText,
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Student Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
            )

            HorizontalDivider(color = studyColors.hairlineBorder)

            OnboardingSection("01 · EDUCATION BOARD", studyColors.sky) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EducationBoard.entries.forEach { item ->
                        FilterChip(
                            selected = board == item,
                            onClick = { board = item },
                            label = { Text(item.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.sky,
                                selectedLabelColor = Color(0xFF090C12),
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(color = studyColors.hairlineBorder)

            OnboardingSection("02 · ACADEMIC LEVEL", studyColors.violet) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AcademicLevel.entries.forEach { item ->
                        FilterChip(
                            selected = level == item,
                            onClick = {
                                level = item
                                if (item.isPuc && stream == PucStream.NONE) stream = PucStream.SCIENCE
                                if (!item.isPuc) stream = PucStream.NONE
                                selectedSubjects = CurriculumCatalog.availableSubjects(item, stream)
                            },
                            label = { Text(item.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.violet,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            }

            if (level.isPuc) {
                HorizontalDivider(color = studyColors.hairlineBorder)
                OnboardingSection("03 · PUC STREAM", studyColors.indigo) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PucStream.SCIENCE, PucStream.COMMERCE, PucStream.ARTS).forEach { item ->
                            FilterChip(
                                selected = stream == item,
                                onClick = {
                                    stream = item
                                    selectedSubjects = CurriculumCatalog.availableSubjects(level, item)
                                },
                                label = { Text(item.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = studyColors.indigo,
                                    selectedLabelColor = Color(0xFF090C12),
                                ),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = studyColors.hairlineBorder)

            val allSubjects = CurriculumCatalog.availableSubjects(level, stream)
            val subjStep = if (level.isPuc) "04" else "03"
            OnboardingSection("$subjStep · ENROLLED SUBJECTS (${selectedSubjects.size})", studyColors.mastery) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allSubjects.forEach { subj ->
                        val active = selectedSubjects.contains(subj)
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedSubjects = if (active && selectedSubjects.size > 1) {
                                    selectedSubjects - subj
                                } else if (!active) {
                                    selectedSubjects + subj
                                } else {
                                    selectedSubjects
                                }
                            },
                            leadingIcon = if (active) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF042419)) }
                            } else null,
                            label = { Text(subj) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.mastery,
                                selectedLabelColor = Color(0xFF042419),
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(color = studyColors.hairlineBorder)

            val goalStep = if (level.isPuc) "05" else "04"
            OnboardingSection("$goalStep · DAILY FOCUS TARGET ($dailyGoal MIN)", studyColors.orange) {
                Slider(
                    value = dailyGoal.toFloat(),
                    onValueChange = { dailyGoal = (it.toInt() / 5) * 5 },
                    valueRange = 15f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = studyColors.orange,
                        activeTrackColor = studyColors.orange,
                    ),
                )
            }

            Button(
                onClick = {
                    onCompleteSetup(
                        name.ifBlank { "Student" },
                        board,
                        level,
                        if (level.isPuc) stream else PucStream.NONE,
                        selectedSubjects,
                        dailyGoal,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_continue_button"),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text("Start Studying", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OnboardingSection(
    label: String,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = MonoLabelStyle, color = accent, fontWeight = FontWeight.Bold)
        content()
    }
}
