package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.CurriculumCatalog
import com.example.model.EducationBoard
import com.example.ui.components.BadgePill
import com.example.ui.components.StatusBanner
import com.example.ui.theme.LocalStudyColors
import com.example.ui.viewmodel.AiStudioViewModel

@Composable
fun AiTutorScreen(
    profile: UserProfileEntity?,
    settings: AppSettingsSnapshot,
    viewModel: AiStudioViewModel,
) {
    val context = LocalContext.current
    val state by viewModel.tutorState.collectAsStateWithLifecycle()
    val messages by viewModel.tutorMessages.collectAsStateWithLifecycle()
    val studyColors = LocalStudyColors.current
    var draft by remember { mutableStateOf("") }

    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    val subjects = profile?.subjectsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
        ?: CurriculumCatalog.class10Subjects

    LaunchedEffect(profile?.uid) {
        profile?.lastSubject?.takeIf { it.isNotBlank() }?.let { viewModel.setTutorSubject(it) }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.attachFileToTutor(context, uri, isPdf = false)
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.attachFileToTutor(context, uri, isPdf = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Subject & Context Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Model: ${settings.textModelId.substringAfterLast('/')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = studyColors.violet,
                    )
                    TextButton(
                        onClick = { viewModel.clearTutorChat() },
                        modifier = Modifier.testTag("tutor_clear_chat_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Chat")
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subjects.forEach { s ->
                        FilterChip(
                            selected = state.selectedSubject == s,
                            onClick = { viewModel.setTutorSubject(s) },
                            label = { Text(s) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ground in Lock In textbook uploads", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                    Switch(checked = state.useTextbookContext, onCheckedChange = { viewModel.setUseTextbookContext(it) })
                }
            }
        }
        HorizontalDivider(color = studyColors.hairlineBorder)

        if (state.error != null) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                StatusBanner(state.error.orEmpty(), isError = true)
            }
        }

        // Authentic Asymmetric Chat Thread
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 8.dp),
                    ) {
                        Text("Ask StudySprint AI Tutor", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Ask step-by-step math derivations, science concepts, language grammar, or upload textbook photos and PDFs. AI replies are clearly labeled and never marked as board-verified.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = studyColors.subtleText,
                        )
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Surface(
                        color = if (isUser) MaterialTheme.colorScheme.primaryContainer else studyColors.cardSurface,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else studyColors.hairlineBorder,
                        ),
                        modifier = Modifier.widthIn(max = 520.dp),
                    ) {
                        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isUser) "You" else "AI Tutor",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isUser) MaterialTheme.colorScheme.primary else studyColors.violet,
                                )
                                if (!isUser) {
                                    BadgePill(
                                        text = "AI-Generated · ${msg.modelUsed.substringAfterLast('/').ifBlank { "OpenRouter" }}",
                                        containerColor = studyColors.violetContainer,
                                        contentColor = studyColors.violet,
                                    )
                                }
                                if (msg.attachmentLabel.isNotBlank()) {
                                    BadgePill(msg.attachmentLabel, studyColors.skyContainer, studyColors.sky)
                                }
                            }
                            Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Pending Attachments + Sticky Composer
        if (state.pendingAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.pendingAttachments.forEachIndexed { idx, att ->
                    AssistChip(
                        onClick = { viewModel.removePendingTutorAttachment(idx) },
                        label = { Text(att.fileName.take(22)) },
                        trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Remove attachment") },
                    )
                }
            }
        }

        HorizontalDivider(color = studyColors.hairlineBorder)
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Rounded.Image, contentDescription = "Attach photo")
                }
                IconButton(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = "Attach PDF")
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask a question or upload...") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("tutor_prompt_input"),
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        val toSend = draft
                        draft = ""
                        viewModel.sendTutorPrompt(board, level, toSend)
                    },
                    enabled = !state.isLoading && (draft.isNotBlank() || state.pendingAttachments.isNotEmpty()),
                    modifier = Modifier.testTag("tutor_send_button"),
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send prompt", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
