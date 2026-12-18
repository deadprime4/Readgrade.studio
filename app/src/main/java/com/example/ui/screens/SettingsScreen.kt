package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.CurriculumCatalog
import com.example.model.EducationBoard
import com.example.model.OpenRouterCatalog
import com.example.model.PucStream
import com.example.model.ThemeMode
import com.example.ui.components.BadgePill
import com.example.ui.components.StatusBanner
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserProfileEntity?,
    settings: AppSettingsSnapshot,
    mainViewModel: MainViewModel,
    onSignOut: () -> Unit,
) {
    val syncMessage by mainViewModel.syncMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val studyColors = LocalStudyColors.current

    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "Student") }
    var board by remember(profile?.board) { mutableStateOf(EducationBoard.fromString(profile?.board)) }
    var level by remember(profile?.academicLevel) { mutableStateOf(AcademicLevel.fromString(profile?.academicLevel)) }
    var stream by remember(profile?.stream) { mutableStateOf(PucStream.fromString(profile?.stream)) }
    var selectedSubjects by remember(profile?.subjectsCsv, level, stream) {
        val saved = profile?.subjectsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        val avail = CurriculumCatalog.availableSubjects(level, stream)
        mutableStateOf(saved.filter { avail.contains(it) }.ifEmpty { avail })
    }
    var dailyGoal by remember(profile?.dailyGoalMinutes) { mutableIntStateOf(profile?.dailyGoalMinutes ?: 60) }

    var openRouterDraft by remember { mutableStateOf("") }
    var youTubeDraft by remember { mutableStateOf("") }
    var showOpenRouterKey by remember { mutableStateOf(false) }
    var showYouTubeKey by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        mainViewModel.setNotificationsEnabled(granted)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (syncMessage != null) {
            item {
                StatusBanner(
                    message = syncMessage.orEmpty(),
                    isError = false,
                    onDismiss = { mainViewModel.clearSyncMessage() },
                )
            }
        }

        // Page Header + Account Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("PREFERENCES", style = MonoLabelStyle, color = studyColors.orange)
                Text("Settings & Curriculum", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.photoUrl,
                                contentDescription = "Google account photo",
                                modifier = Modifier.size(48.dp).clip(CircleShape),
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column {
                            Text(profile?.displayName ?: "Signed-in Student", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.height(48.dp).testTag("settings_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // 01 Theme Mode
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("01  APPEARANCE", style = MonoLabelStyle, color = studyColors.orange)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { mainViewModel.setThemeMode(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.orangeContainer,
                                selectedLabelColor = studyColors.orange,
                            ),
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // 02 Curriculum Configuration
        item {
            val allSubjects = CurriculumCatalog.availableSubjects(level, stream)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("02  ACADEMIC PROFILE & SUBJECTS", style = MonoLabelStyle, color = studyColors.sky)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Board", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EducationBoard.entries.forEach { b ->
                        FilterChip(
                            selected = board == b,
                            onClick = { board = b },
                            label = { Text(b.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.skyContainer,
                                selectedLabelColor = studyColors.sky,
                            ),
                        )
                    }
                }
                Text("Academic Level", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AcademicLevel.entries.forEach { l ->
                        FilterChip(
                            selected = level == l,
                            onClick = {
                                level = l
                                if (l.isPuc && stream == PucStream.NONE) stream = PucStream.SCIENCE
                                if (!l.isPuc) stream = PucStream.NONE
                                selectedSubjects = CurriculumCatalog.availableSubjects(l, stream)
                            },
                            label = { Text(l.displayName) },
                        )
                    }
                }
                if (level.isPuc) {
                    Text("PUC Stream", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PucStream.SCIENCE, PucStream.COMMERCE, PucStream.ARTS).forEach { st ->
                            FilterChip(
                                selected = stream == st,
                                onClick = {
                                    stream = st
                                    selectedSubjects = CurriculumCatalog.availableSubjects(level, st)
                                },
                                label = { Text(st.displayName) },
                            )
                        }
                    }
                }
                Text("Subjects (${selectedSubjects.size} active)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            leadingIcon = if (active) { { Icon(Icons.Rounded.Check, contentDescription = null) } } else null,
                            label = { Text(subj) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.masteryContainer,
                                selectedLabelColor = studyColors.mastery,
                            ),
                        )
                    }
                }
                Text("Daily Study Goal: $dailyGoal minutes", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = dailyGoal.toFloat(),
                    onValueChange = { dailyGoal = (it.toInt() / 5) * 5 },
                    valueRange = 15f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = studyColors.sky,
                        activeTrackColor = studyColors.sky,
                    ),
                )
                Button(
                    onClick = {
                        mainViewModel.updateAcademicProfile(
                            displayName = name.ifBlank { "Student" },
                            board = board,
                            level = level,
                            stream = if (level.isPuc) stream else PucStream.NONE,
                            subjects = selectedSubjects,
                            dailyGoalMinutes = dailyGoal,
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = studyColors.sky, contentColor = studyColors.sky.contrastInk()),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_curriculum_button"),
                ) {
                    Text("Save Curriculum Changes", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // 03 OpenRouter Models & Encrypted Keys
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("03  OPENROUTER AI MODELS & API KEYS", style = MonoLabelStyle, color = studyColors.violet)
                Text("Text Reasoning / Quiz Model", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OpenRouterCatalog.models.forEach { m ->
                        val tag = if (m.supportsVision) "${m.displayName} (Vision)" else m.displayName
                        FilterChip(
                            selected = settings.textModelId == m.id,
                            onClick = { mainViewModel.setTextModel(m.id) },
                            label = { Text(tag) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.violetContainer,
                                selectedLabelColor = studyColors.violet,
                            ),
                        )
                    }
                }
                Text("Vision / Textbook Image Model", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OpenRouterCatalog.models.filter { it.supportsVision }.forEach { m ->
                        FilterChip(
                            selected = settings.visionModelId == m.id,
                            onClick = { mainViewModel.setVisionModel(m.id) },
                            label = { Text(m.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.violetContainer,
                                selectedLabelColor = studyColors.violet,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "API keys entered below are encrypted on-device with Android Keystore AES-256-GCM and never uploaded to Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = studyColors.subtleText,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("OpenRouter:", style = MaterialTheme.typography.labelLarge)
                    BadgePill(
                        text = settings.openRouterKeySource,
                        containerColor = if (settings.openRouterKeySource == "Not configured") studyColors.weakContainer else studyColors.masteryContainer,
                        contentColor = if (settings.openRouterKeySource == "Not configured") studyColors.weak else studyColors.mastery,
                    )
                }
                OutlinedTextField(
                    value = openRouterDraft,
                    onValueChange = { openRouterDraft = it },
                    label = { Text("Override OpenRouter API Key (sk-or-...)") },
                    singleLine = true,
                    visualTransformation = if (showOpenRouterKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showOpenRouterKey = !showOpenRouterKey }) {
                            Icon(
                                imageVector = if (showOpenRouterKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle OpenRouter key visibility",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_openrouter_key_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            mainViewModel.saveCustomOpenRouterKey(openRouterDraft)
                            openRouterDraft = ""
                        },
                        enabled = openRouterDraft.isNotBlank(),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Save OpenRouter Key")
                    }
                    if (settings.hasCustomOpenRouterKey) {
                        OutlinedButton(
                            onClick = { mainViewModel.saveCustomOpenRouterKey("") },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Clear Override")
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("YouTube Data API v3:", style = MaterialTheme.typography.labelLarge)
                    BadgePill(
                        text = settings.youtubeKeySource,
                        containerColor = if (settings.youtubeKeySource == "Not configured") studyColors.weakContainer else studyColors.masteryContainer,
                        contentColor = if (settings.youtubeKeySource == "Not configured") studyColors.weak else studyColors.mastery,
                    )
                }
                OutlinedTextField(
                    value = youTubeDraft,
                    onValueChange = { youTubeDraft = it },
                    label = { Text("Override YouTube API Key") },
                    singleLine = true,
                    visualTransformation = if (showYouTubeKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showYouTubeKey = !showYouTubeKey }) {
                            Icon(
                                imageVector = if (showYouTubeKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle YouTube key visibility",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_youtube_key_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            mainViewModel.saveCustomYouTubeKey(youTubeDraft)
                            youTubeDraft = ""
                        },
                        enabled = youTubeDraft.isNotBlank(),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Save YouTube Key")
                    }
                    if (settings.hasCustomYouTubeKey) {
                        OutlinedButton(
                            onClick = { mainViewModel.saveCustomYouTubeKey("") },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Clear Override")
                        }
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // 04 Notifications & Sync
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("04  NOTIFICATIONS & CLOUD SYNC", style = MonoLabelStyle, color = studyColors.mastery)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Study & Focus Reminders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                        Text("Allow timer & streak notifications", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                    }
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) mainViewModel.setNotificationsEnabled(true)
                                else notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                mainViewModel.setNotificationsEnabled(enable)
                            }
                        },
                    )
                }
                OutlinedButton(
                    onClick = { mainViewModel.syncNow() },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_sync_now_button"),
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sync Local Room & Cloud Firestore Now")
                }
            }
        }
    }
}
