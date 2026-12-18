package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.CurriculumCatalog
import com.example.model.EducationBoard
import com.example.model.PucStream
import com.example.ui.components.BadgePill
import com.example.ui.components.StatusBanner
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.LibraryViewModel
import com.example.util.OcrAndPdfHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextbookSolutionsScreen(
    profile: UserProfileEntity?,
    viewModel: LibraryViewModel,
) {
    val state by viewModel.textbookState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val studyColors = LocalStudyColors.current

    var selectedStream by remember { mutableStateOf(PucStream.fromString(profile?.stream)) }

    LaunchedEffect(profile?.uid) {
        if (profile != null) {
            val b = EducationBoard.fromString(profile.board)
            val l = AcademicLevel.fromString(profile.academicLevel)
            val st = PucStream.fromString(profile.stream)
            selectedStream = st
            val subjs = profile.subjectsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val firstSubj = if (subjs.contains("Sanskrit")) "Sanskrit" else subjs.firstOrNull() ?: CurriculumCatalog.availableSubjects(l, st).first()
            viewModel.selectTextbookParams(board = b, level = l, subject = firstSubj)
        }
    }

    val imageUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.uploadTextbookPageForSolutions(context, uri, isPdf = false)
        }
    }

    val pdfUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.uploadTextbookPageForSolutions(context, uri, isPdf = true)
        }
    }

    val availableSubjects = remember(state.level, selectedStream) {
        CurriculumCatalog.availableSubjects(state.level, selectedStream)
    }
    val chapters = remember(state.board, state.level, state.subject) {
        CurriculumCatalog.chaptersFor(state.board, state.level, state.subject)
    }
    val activeChapter = chapters.firstOrNull { it.title == state.chapterTitle } ?: chapters.firstOrNull()
    val allExercises = remember(activeChapter, state.customExercises) {
        activeChapter?.exercises.orEmpty() + state.customExercises
    }
    val activeExercise = allExercises.firstOrNull { it.heading == state.selectedExerciseHeading }
        ?: allExercises.firstOrNull()
    val textbookTitle = CurriculumCatalog.textbookTitleFor(state.board, state.level, state.subject)

    fun formatExerciseText(): String {
        val ex = activeExercise ?: return ""
        return buildString {
            appendLine("$textbookTitle — ${activeChapter?.title.orEmpty()}")
            appendLine("Exercise: ${ex.heading}")
            appendLine(if (ex.isVerifiedBundled) "[Verified Textbook Solutions]" else "[AI-Generated from Uploaded Textbook Page]")
            appendLine()
            ex.questions.forEach { q ->
                appendLine("${q.numberLabel} ${q.questionText}")
                appendLine("Answer: ${q.answerText}")
                appendLine()
            }
        }.trim()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.error != null) {
            item { StatusBanner(state.error.orEmpty(), isError = true) }
        }
        if (state.statusMessage != null) {
            item { StatusBanner(state.statusMessage.orEmpty(), isError = false) }
        }

        // Manual Header
        item {
            Column {
                Text("ACADEMIC SOLUTION MANUAL", style = MonoLabelStyle, color = studyColors.indigo)
                Spacer(Modifier.height(4.dp))
                Text(textbookTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // Open-air Curriculum Selectors
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("BOARD & LEVEL", style = MonoLabelStyle, color = studyColors.subtleText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EducationBoard.entries.forEach { b ->
                        FilterChip(
                            selected = state.board == b,
                            onClick = { viewModel.selectTextbookParams(board = b) },
                            label = { Text(b.shortName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.indigoContainer,
                                selectedLabelColor = studyColors.indigo,
                            ),
                        )
                    }
                    AcademicLevel.entries.forEach { l ->
                        FilterChip(
                            selected = state.level == l,
                            onClick = {
                                val nextStream = if (l.isPuc && selectedStream == PucStream.NONE) PucStream.SCIENCE else selectedStream
                                selectedStream = nextStream
                                val nextSubj = CurriculumCatalog.availableSubjects(l, nextStream).first()
                                viewModel.selectTextbookParams(level = l, subject = nextSubj)
                            },
                            label = { Text(l.displayName) },
                        )
                    }
                }

                if (state.level.isPuc) {
                    Text("PUC STREAM", style = MonoLabelStyle, color = studyColors.subtleText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PucStream.SCIENCE, PucStream.COMMERCE, PucStream.ARTS).forEach { st ->
                            FilterChip(
                                selected = selectedStream == st,
                                onClick = {
                                    selectedStream = st
                                    val firstSubj = CurriculumCatalog.availableSubjects(state.level, st).first()
                                    viewModel.selectTextbookParams(subject = firstSubj)
                                },
                                label = { Text(st.displayName) },
                            )
                        }
                    }
                }

                Text("SUBJECT", style = MonoLabelStyle, color = studyColors.subtleText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    availableSubjects.forEach { subj ->
                        FilterChip(
                            selected = state.subject == subj,
                            onClick = { viewModel.selectTextbookParams(subject = subj) },
                            label = { Text(subj) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.masteryContainer,
                                selectedLabelColor = studyColors.mastery,
                            ),
                        )
                    }
                }

                Text("CHAPTER", style = MonoLabelStyle, color = studyColors.subtleText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    chapters.forEach { chap ->
                        FilterChip(
                            selected = activeChapter?.title == chap.title,
                            onClick = { viewModel.selectTextbookParams(chapterTitle = chap.title) },
                            label = { Text("${chap.number}. ${chap.title}") },
                        )
                    }
                }

                if (allExercises.isNotEmpty()) {
                    Text("EXERCISE HEADING", style = MonoLabelStyle, color = studyColors.subtleText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        allExercises.forEach { ex ->
                            FilterChip(
                                selected = activeExercise?.heading == ex.heading,
                                onClick = { viewModel.selectTextbookParams(exerciseHeading = ex.heading) },
                                label = { Text(ex.heading) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = studyColors.violetContainer,
                                    selectedLabelColor = studyColors.violet,
                                ),
                            )
                        }
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // Compact Textbook Upload Toolbar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SOLVE MISSING EXERCISE VIA OCR", style = MonoLabelStyle, color = studyColors.sky)
                Text(
                    text = "Upload a textbook page photo or PDF to extract exercises with original question numbering (labeled AI-generated).",
                    style = MaterialTheme.typography.bodySmall,
                    color = studyColors.subtleText,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            imageUploadLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !state.isLoadingAi,
                        colors = ButtonDefaults.buttonColors(containerColor = studyColors.indigo, contentColor = studyColors.indigo.contrastInk()),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("textbook_upload_photo_button"),
                    ) {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Textbook Photo")
                    }
                    OutlinedButton(
                        onClick = { pdfUploadLauncher.launch(arrayOf("application/pdf")) },
                        enabled = !state.isLoadingAi,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("textbook_upload_pdf_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Upload PDF")
                    }
                }
                if (state.isLoadingAi) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = studyColors.indigo)
                        Spacer(Modifier.width(10.dp))
                        Text("Extracting questions and generating solutions...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        // Active Exercise Header + Numbered Q&A Manual Sections
        if (activeExercise != null && activeExercise.questions.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeExercise.heading, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        if (activeExercise.isVerifiedBundled) {
                            BadgePill(
                                text = "Verified Bundled Textbook",
                                containerColor = studyColors.masteryContainer,
                                contentColor = studyColors.mastery,
                            )
                        } else {
                            BadgePill(
                                text = "AI-Generated — Verify with Textbook",
                                containerColor = studyColors.xpAmberContainer,
                                contentColor = studyColors.xpAmber,
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = {
                                val text = formatExerciseText()
                                if (text.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(text))
                                    Toast.makeText(context, "Copied all exercise solutions", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("textbook_copy_all_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy all solutions")
                        }
                        IconButton(
                            onClick = {
                                viewModel.exportPdf(context, "${state.subject}_${activeExercise.heading}", formatExerciseText())
                            },
                            modifier = Modifier.testTag("textbook_export_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export exercise to PDF")
                        }
                        IconButton(
                            onClick = {
                                OcrAndPdfHelper.printTextDocument(
                                    context = context,
                                    jobName = "${state.subject}_${activeExercise.heading}",
                                    title = "$textbookTitle · ${activeExercise.heading}",
                                    body = formatExerciseText(),
                                )
                            },
                            modifier = Modifier.testTag("textbook_print_button"),
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = "Print exercise solutions")
                        }
                    }
                }
            }

            items(activeExercise.questions) { q ->
                val stripColor = if (q.isVerified) studyColors.mastery else studyColors.xpAmber
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(stripColor),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Q ${q.numberLabel}", style = MonoLabelStyle, color = studyColors.indigo)
                                    if (q.isVerified) {
                                        Icon(Icons.Rounded.Verified, contentDescription = "Verified textbook answer", tint = studyColors.mastery, modifier = Modifier.size(16.dp))
                                        Text("Verified", style = MaterialTheme.typography.labelSmall, color = studyColors.mastery, fontWeight = FontWeight.SemiBold)
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI-generated solution", tint = studyColors.xpAmber, modifier = Modifier.size(16.dp))
                                        Text("AI-Generated", style = MaterialTheme.typography.labelSmall, color = studyColors.xpAmber, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString("${q.numberLabel} ${q.questionText}\nAnswer: ${q.answerText}"))
                                        Toast.makeText(context, "Copied Q${q.numberLabel}", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy answer ${q.numberLabel}")
                                }
                            }
                            Text(q.questionText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(6.dp))
                            Text(q.answerText, style = MaterialTheme.typography.bodyMedium, color = studyColors.subtleText)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = studyColors.hairlineBorder)
                }
            }
        } else {
            item {
                val headingName = activeExercise?.heading ?: activeChapter?.title.orEmpty()
                Text(
                    text = if (activeExercise?.heading == "अभ्यासः") {
                        "\"अभ्यासः\" is the section header. Select a sub-heading above (एकवाक्येन उत्तरं लिखत, पूर्णवाक्येन उत्तरं लिखत, रिक्तस्थानानि पूरयत, सन्धिं कुरुत) or upload a textbook page photo."
                    } else {
                        "No bundled offline questions for \"$headingName\". Upload a textbook photo or PDF above to generate labeled step-by-step solutions without fabricating missing exercises."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = studyColors.subtleText,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }
}
