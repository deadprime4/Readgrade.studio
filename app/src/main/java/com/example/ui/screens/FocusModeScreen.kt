package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserProfileEntity
import com.example.model.CurriculumCatalog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBanner
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoDisplayStyle
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.FocusPhase
import com.example.ui.viewmodel.PracticeViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusModeScreen(
    profile: UserProfileEntity?,
    viewModel: PracticeViewModel,
) {
    val state by viewModel.focusState.collectAsStateWithLifecycle()
    val history by viewModel.focusHistory.collectAsStateWithLifecycle()
    val studyColors = LocalStudyColors.current
    val subjects = profile?.subjectsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
        ?: CurriculumCatalog.class10Subjects

    val progress = if (state.totalSeconds > 0) {
        state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()
    } else 1f
    val dialColor = when (state.phase) {
        FocusPhase.SHORT_BREAK, FocusPhase.LONG_BREAK -> studyColors.mastery
        FocusPhase.POMODORO, FocusPhase.CUSTOM -> studyColors.sky
    }
    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60
    val timeLabel = "%02d:%02d".format(mins, secs)

    if (state.distractionFree) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Text(state.phase.label.uppercase(), style = MonoLabelStyle, color = dialColor)
                Text(state.selectedSubject, style = MaterialTheme.typography.titleMedium, color = studyColors.subtleText)
                FocusChronographRing(timeLabel, progress, dialColor)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { viewModel.toggleFocusRunning() },
                        colors = ButtonDefaults.buttonColors(containerColor = dialColor, contentColor = dialColor.contrastInk()),
                        modifier = Modifier.height(50.dp),
                    ) {
                        Icon(if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.running) "Pause" else "Resume")
                    }
                    OutlinedButton(onClick = { viewModel.toggleFocusDistractionFree(false) }, modifier = Modifier.height(50.dp)) {
                        Text("Exit Focus View")
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!state.statusNote.isNullOrBlank()) {
            item { StatusBanner(state.statusNote.orEmpty(), isError = false) }
        }

        // Open-air Precision Chronograph Stage
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(state.phase.label.uppercase(), style = MonoLabelStyle, color = dialColor)
                Spacer(Modifier.height(14.dp))
                FocusChronographRing(timeLabel, progress, dialColor)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.toggleFocusRunning() },
                        colors = ButtonDefaults.buttonColors(containerColor = dialColor, contentColor = dialColor.contrastInk()),
                        modifier = Modifier.height(48.dp).testTag("focus_start_pause_button"),
                    ) {
                        Icon(if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.running) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { viewModel.resetFocusTimer() }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                    }
                    OutlinedButton(onClick = { viewModel.completeFocusSessionEarly() }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Rounded.Check, contentDescription = "Log session")
                        Spacer(Modifier.width(4.dp))
                        Text("Finish")
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // Open-air Controls Sheet
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Distraction-Free Mode", style = MaterialTheme.typography.titleSmall)
                        Text("Hide navigation bars while timer runs", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                    }
                    Switch(checked = state.distractionFree, onCheckedChange = { viewModel.toggleFocusDistractionFree(it) })
                }

                Text("SESSION PHASE", style = MonoLabelStyle, color = studyColors.subtleText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocusPhase.entries.forEach { p ->
                        FilterChip(
                            selected = state.phase == p,
                            onClick = { viewModel.selectFocusPhase(p) },
                            label = { Text("${p.label} (${if (p == FocusPhase.CUSTOM) state.customMinutes else p.defaultMinutes}m)") },
                        )
                    }
                }
                if (state.phase == FocusPhase.CUSTOM) {
                    Text("Custom Duration: ${state.customMinutes} min", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = state.customMinutes.toFloat(),
                        onValueChange = { viewModel.setCustomFocusMinutes((it.toInt() / 5) * 5) },
                        valueRange = 5f..120f,
                    )
                }

                Text("SUBJECT", style = MonoLabelStyle, color = studyColors.subtleText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { s ->
                        FilterChip(
                            selected = state.selectedSubject == s,
                            onClick = { viewModel.setFocusSubject(s) },
                            label = { Text(s) },
                        )
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        item {
            val totalMins = history.sumOf { it.durationMinutes }
            SectionHeader("Focus Log", "Total: $totalMins min · Daily Goal: ${profile?.todayFocusMinutes ?: 0}/${profile?.dailyGoalMinutes ?: 60} min")
        }

        if (history.isNotEmpty()) {
            item {
                Surface(
                    color = studyColors.cardSurface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, studyColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        history.take(10).forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("${item.subject} · ${item.modeType}", style = MaterialTheme.typography.bodyMedium)
                                Text("${item.durationMinutes} min", style = MonoLabelStyle, color = studyColors.mastery)
                            }
                            if (idx < history.take(10).lastIndex) {
                                HorizontalDivider(color = studyColors.hairlineBorder)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusChronographRing(timeLabel: String, progress: Float, accentColor: Color) {
    val track = LocalStudyColors.current.hairlineBorder
    val animatedSweep by animateFloatAsState(
        targetValue = 360f * progress,
        animationSpec = tween(durationMillis = 350),
        label = "focus_sweep",
    )
    Box(modifier = Modifier.size(204.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Text(timeLabel, style = MonoDisplayStyle)
    }
}
