package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.EducationBoard
import com.example.ui.components.AnimatedCanvasStage
import com.example.ui.components.StatusBanner
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.AiStudioViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimatedLearningScreen(
    profile: UserProfileEntity?,
    viewModel: AiStudioViewModel,
) {
    val state by viewModel.animatedState.collectAsStateWithLifecycle()
    val followUps by viewModel.animatedFollowUps.collectAsStateWithLifecycle()
    val studyColors = LocalStudyColors.current
    var followUpInput by remember { mutableStateOf("") }

    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    val subject = profile?.lastSubject ?: "Physics"

    val diagramTypes = listOf(
        "flowchart" to "Flowchart",
        "physics_vector" to "Vectors",
        "graph" to "Chart / Function",
        "timeline" to "Timeline",
        "math_step" to "Math Demo",
    )
    val difficulties = listOf("Simple", "Standard", "Exam-Ready")

    LaunchedEffect(state.isPlaying, state.currentStepIndex, state.spec) {
        val spec = state.spec
        if (state.isPlaying && spec != null && spec.steps.isNotEmpty()) {
            delay(3500L)
            if (state.currentStepIndex < spec.steps.lastIndex) {
                viewModel.setAnimatedStep(state.currentStepIndex + 1)
            } else {
                viewModel.setAnimatedPlaying(false)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.error != null) {
            item { StatusBanner(state.error.orEmpty(), isError = true) }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("INTERACTIVE VISUAL LAB", style = MonoLabelStyle, color = studyColors.indigo)
                OutlinedTextField(
                    value = state.topic,
                    onValueChange = { viewModel.configureAnimated(topic = it) },
                    label = { Text("Topic or Formula to Visualize") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("animated_topic_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(diagramTypes) { (id, label) ->
                        FilterChip(
                            selected = state.diagramType == id,
                            onClick = { viewModel.configureAnimated(diagramType = id) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.indigoContainer,
                                selectedLabelColor = studyColors.indigo,
                            ),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        difficulties.forEach { diff ->
                            FilterChip(
                                selected = state.difficulty == diff,
                                onClick = { viewModel.configureAnimated(difficulty = diff) },
                                label = { Text(diff) },
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { viewModel.generateAnimatedLesson(board, level, subject) },
                        enabled = !state.isLoading && state.topic.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = studyColors.indigo, contentColor = studyColors.indigo.contrastInk()),
                        modifier = Modifier.height(48.dp).testTag("animated_generate_button"),
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Animate")
                        }
                    }
                }
            }
        }

        val spec = state.spec
        if (spec != null && spec.steps.isNotEmpty()) {
            val step = spec.steps.getOrNull(state.currentStepIndex)

            // Stage Centerpiece
            item {
                AnimatedCanvasStage(
                    spec = spec,
                    stepIndex = state.currentStepIndex,
                    isPlaying = state.isPlaying,
                )
            }

            // Sleek Media Transport Scrubber
            item {
                Surface(
                    color = studyColors.cardSurface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, studyColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "STEP ${state.currentStepIndex + 1} / ${spec.steps.size}",
                            style = MonoLabelStyle,
                            color = studyColors.indigo,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(onClick = { viewModel.setAnimatedStep(state.currentStepIndex - 1) }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                            }
                            IconButton(onClick = { viewModel.setAnimatedPlaying(!state.isPlaying) }) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or pause animation",
                                    tint = studyColors.indigo,
                                )
                            }
                            IconButton(onClick = {
                                viewModel.setAnimatedStep(0)
                                viewModel.setAnimatedPlaying(true)
                            }) {
                                Icon(Icons.Rounded.Replay, contentDescription = "Replay animation")
                            }
                            IconButton(onClick = { viewModel.setAnimatedStep(state.currentStepIndex + 1) }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next step")
                            }
                        }
                    }
                }
            }

            // Step Explanation Narrative directly on canvas with left accent strip
            if (step != null) {
                item {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(64.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(studyColors.indigo),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(step.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(step.explanation, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        val nextDiff = when (state.difficulty) {
                            "Simple" -> "Standard"
                            "Standard" -> "Exam-Ready"
                            else -> "Simple"
                        }
                        viewModel.configureAnimated(difficulty = nextDiff)
                        viewModel.generateAnimatedLesson(board, level, subject)
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Switch Explanation Depth (Current: ${state.difficulty})")
                }
            }

            item { HorizontalDivider(color = studyColors.hairlineBorder) }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = followUpInput,
                        onValueChange = { followUpInput = it },
                        label = { Text("Ask a follow-up about this diagram") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val q = followUpInput
                            followUpInput = ""
                            viewModel.askAnimatedFollowUp(board, level, subject, q)
                        },
                        enabled = followUpInput.isNotBlank() && !state.isLoading,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send follow-up", tint = studyColors.indigo)
                    }
                }
            }

            items(followUps.takeLast(6), key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isUser) "YOU" else "VISUAL TUTOR",
                        style = MonoLabelStyle,
                        color = if (isUser) studyColors.indigo else studyColors.mastery,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(msg.content, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = studyColors.hairlineBorder)
                }
            }
        }
    }
}
