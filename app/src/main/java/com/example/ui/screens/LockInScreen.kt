package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppSettingsSnapshot
import com.example.data.local.LockInUploadEntity
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.EducationBoard
import com.example.model.OpenRouterCatalog
import com.example.model.QuestionType
import com.example.ui.components.BadgePill
import com.example.ui.components.StatusBanner
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.AiStudioViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LockInScreen(
    profile: UserProfileEntity?,
    settings: AppSettingsSnapshot,
    viewModel: AiStudioViewModel,
) {
    val context = LocalContext.current
    val state by viewModel.lockInState.collectAsStateWithLifecycle()
    val uploads by viewModel.lockInUploads.collectAsStateWithLifecycle()
    val chatMessages by viewModel.lockInChatMessages.collectAsStateWithLifecycle()
    val studyColors = LocalStudyColors.current

    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    var innerTab by remember { mutableIntStateOf(0) }
    var useVisionOcr by remember { mutableStateOf(OpenRouterCatalog.supportsVision(settings.visionModelId)) }
    var editingUpload by remember { mutableStateOf<LockInUploadEntity?>(null) }
    var chatDraft by remember { mutableStateOf("") }

    val multiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        uris.forEach { uri -> viewModel.addLockInUpload(context, uri, isPdf = false, useVisionEnhancement = useVisionOcr) }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.addLockInUpload(context, uri, isPdf = true, useVisionEnhancement = useVisionOcr)
    }

    if (editingUpload != null) {
        val target = editingUpload!!
        var subj by remember(target.id) { mutableStateOf(target.detectedSubject) }
        var chap by remember(target.id) { mutableStateOf(target.detectedChapter) }
        var txt by remember(target.id) { mutableStateOf(target.extractedText) }

        AlertDialog(
            onDismissRequest = { editingUpload = null },
            title = { Text("Correct Extracted OCR Text") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subj, onValueChange = { subj = it }, label = { Text("Subject") })
                    OutlinedTextField(value = chap, onValueChange = { chap = it }, label = { Text("Chapter") })
                    OutlinedTextField(value = txt, onValueChange = { txt = it }, label = { Text("Extracted Content") }, minLines = 5)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateLockInUploadText(target, txt, subj, chap)
                    editingUpload = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingUpload = null }) { Text("Cancel") }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = innerTab,
            containerColor = MaterialTheme.colorScheme.surface,
            divider = { HorizontalDivider(color = studyColors.hairlineBorder) },
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(innerTab),
                    color = studyColors.mastery,
                    height = 2.5.dp,
                )
            },
        ) {
            Tab(
                selected = innerTab == 0,
                onClick = { innerTab = 0 },
                selectedContentColor = studyColors.mastery,
                unselectedContentColor = studyColors.subtleText,
                text = { Text("Sources (${uploads.size})", fontWeight = if (innerTab == 0) FontWeight.Bold else FontWeight.Medium) },
            )
            Tab(
                selected = innerTab == 1,
                onClick = { innerTab = 1 },
                selectedContentColor = studyColors.mastery,
                unselectedContentColor = studyColors.subtleText,
                text = { Text("Adaptive Drill", fontWeight = if (innerTab == 1) FontWeight.Bold else FontWeight.Medium) },
            )
            Tab(
                selected = innerTab == 2,
                onClick = { innerTab = 2 },
                selectedContentColor = studyColors.mastery,
                unselectedContentColor = studyColors.subtleText,
                text = { Text("Ask Material", fontWeight = if (innerTab == 2) FontWeight.Bold else FontWeight.Medium) },
            )
        }

        if (state.error != null) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                StatusBanner(state.error.orEmpty(), isError = true)
            }
        }

        when (innerTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("STUDY BINDER · OCR WORKSPACE", style = MonoLabelStyle, color = studyColors.mastery)
                            Text(
                                "Upload textbook photos or PDFs. Correct extracted OCR text, run adaptive drills, and chat grounded in your sources.",
                                style = MaterialTheme.typography.bodySmall,
                                color = studyColors.subtleText,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Enhance OCR with Vision AI", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Switch(checked = useVisionOcr, onCheckedChange = { useVisionOcr = it })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        multiImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    enabled = !state.isProcessingUpload,
                                    colors = ButtonDefaults.buttonColors(containerColor = studyColors.mastery, contentColor = studyColors.mastery.contrastInk()),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("lock_in_upload_images"),
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Photos")
                                }
                                OutlinedButton(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    enabled = !state.isProcessingUpload,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("lock_in_upload_pdf"),
                                ) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add PDF")
                                }
                            }
                            if (state.isProcessingUpload) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = studyColors.mastery)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Running OCR & detecting subject/chapter/questions...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    item { HorizontalDivider(color = studyColors.hairlineBorder) }

                    if (uploads.isEmpty()) {
                        item {
                            Text(
                                "No study sources added yet. Upload a textbook page photo or PDF above to build your study binder.",
                                style = MaterialTheme.typography.bodySmall,
                                color = studyColors.subtleText,
                            )
                        }
                    } else {
                        items(uploads, key = { it.id }) { up ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(studyColors.mastery),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(up.fileName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${up.detectedSubject} · ${up.detectedChapter} · Qs: ${up.questionNumbering}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = studyColors.mastery,
                                        )
                                    }
                                    IconButton(onClick = { editingUpload = up }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit extracted text")
                                    }
                                    IconButton(onClick = { viewModel.deleteLockInUpload(up.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete upload", tint = studyColors.weak)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = up.extractedText.take(280),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studyColors.subtleText,
                                    modifier = Modifier.padding(start = 16.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider(color = studyColors.hairlineBorder)
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "ADAPTIVE DRILL · ${state.difficulty.displayName.uppercase()} · SCORE ${state.score}/${state.answered}",
                                style = MonoLabelStyle,
                                color = studyColors.mastery,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                QuestionType.entries.forEach { qt ->
                                    FilterChip(
                                        selected = state.selectedTypes.contains(qt),
                                        onClick = { viewModel.toggleLockInQuestionType(qt) },
                                        label = { Text(qt.displayName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = studyColors.masteryContainer,
                                            selectedLabelColor = studyColors.mastery,
                                        ),
                                    )
                                }
                            }
                            Button(
                                onClick = { viewModel.generateLockInQuestions(board, level) },
                                enabled = !state.isGeneratingQuiz && uploads.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = studyColors.mastery, contentColor = studyColors.mastery.contrastInk()),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lock_in_generate_quiz"),
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.isGeneratingQuiz) "Generating..." else "Generate From Uploads")
                            }
                        }
                    }

                    if (!state.revisionSuggestion.isNullOrBlank()) {
                        item { StatusBanner(state.revisionSuggestion.orEmpty(), isError = false) }
                    }

                    val currentQ = state.questions.getOrNull(state.currentQIndex)
                    if (currentQ != null) {
                        item { HorizontalDivider(color = studyColors.hairlineBorder) }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BadgePill(
                                    text = "${currentQ.type.displayName} · ${currentQ.topic}",
                                    containerColor = studyColors.masteryContainer,
                                    contentColor = studyColors.mastery,
                                )
                                Text(currentQ.prompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (currentQ.options.isNotEmpty()) {
                            items(currentQ.options) { opt ->
                                val eval = state.evaluation
                                val bg = when {
                                    eval != null && opt.equals(currentQ.correctAnswer, true) -> studyColors.masteryContainer
                                    eval != null && state.answerDraft.equals(opt, true) && !eval.isCorrect -> studyColors.weakContainer
                                    else -> studyColors.cardSurface
                                }
                                val border = when {
                                    eval != null && opt.equals(currentQ.correctAnswer, true) -> studyColors.mastery
                                    eval != null && state.answerDraft.equals(opt, true) && !eval.isCorrect -> studyColors.weak
                                    else -> studyColors.hairlineBorder
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = eval == null) {
                                            viewModel.submitLockInAnswer(board, level, opt)
                                        },
                                    color = bg,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, border),
                                ) {
                                    Text(opt, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        } else {
                            item {
                                OutlinedTextField(
                                    value = state.answerDraft,
                                    onValueChange = { viewModel.updateLockInAnswerDraft(it) },
                                    label = { Text("Your Answer") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.submitLockInAnswer(board, level) },
                                    enabled = state.evaluation == null && state.answerDraft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = studyColors.mastery),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) { Text("Check Answer") }
                            }
                        }

                        state.evaluation?.let { eval ->
                            item {
                                val accent = if (eval.isCorrect) studyColors.mastery else studyColors.weak
                                val container = if (eval.isCorrect) studyColors.masteryContainer else studyColors.weakContainer
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(container)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (eval.isCorrect) "CORRECT" else "NEEDS REVISION",
                                        style = MonoLabelStyle,
                                        color = accent,
                                    )
                                    Text(eval.feedback, style = MaterialTheme.typography.bodySmall)
                                    Text("Explanation: ${eval.explanation}", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                                    if (state.currentQIndex + 1 < state.questions.size) {
                                        Spacer(Modifier.height(6.dp))
                                        Button(
                                            onClick = { viewModel.nextLockInQuestion() },
                                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = accent.contrastInk()),
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                        ) {
                                            Text("Next Question")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Grounded in ${uploads.size} upload(s)", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                        TextButton(
                            onClick = { viewModel.clearLockInChatOnly() },
                            modifier = Modifier.testTag("lock_in_clear_chat_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear Chat (Keeps Uploads)")
                        }
                    }
                    HorizontalDivider(color = studyColors.hairlineBorder)

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(chatMessages, key = { it.id }) { msg ->
                            val isUser = msg.role == "user"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                            ) {
                                Surface(
                                    color = if (isUser) studyColors.masteryContainer else studyColors.cardSurface,
                                    shape = RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (isUser) 16.dp else 4.dp,
                                        bottomEnd = if (isUser) 4.dp else 16.dp,
                                    ),
                                    border = if (isUser) null else BorderStroke(1.dp, studyColors.hairlineBorder),
                                    modifier = Modifier.widthIn(max = 560.dp),
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(
                                            text = if (isUser) "YOU" else "LOCK IN AI",
                                            style = MonoLabelStyle,
                                            color = studyColors.mastery,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = studyColors.hairlineBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it },
                            label = { Text("Ask about your uploaded material...") },
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val p = chatDraft
                                chatDraft = ""
                                viewModel.sendLockInChat(board, level, p)
                            },
                            enabled = !state.isChatLoading && chatDraft.isNotBlank(),
                        ) {
                            if (state.isChatLoading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send Lock In chat", tint = studyColors.mastery)
                            }
                        }
                    }
                }
            }
        }
    }
}
