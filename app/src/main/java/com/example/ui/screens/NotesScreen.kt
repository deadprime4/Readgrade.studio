package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.StudyNoteEntity
import com.example.data.local.UserProfileEntity
import com.example.model.AcademicLevel
import com.example.model.CurriculumCatalog
import com.example.model.EducationBoard
import com.example.model.NoteType
import com.example.model.PucStream
import com.example.ui.components.BadgePill
import com.example.ui.components.StatusBanner
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.LibraryViewModel
import com.example.util.OcrAndPdfHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    profile: UserProfileEntity?,
    viewModel: LibraryViewModel,
) {
    val state by viewModel.notesState.collectAsStateWithLifecycle()
    val allNotes by viewModel.notes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val studyColors = LocalStudyColors.current

    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    val stream = PucStream.fromString(profile?.stream)
    val enrolledSubjects = remember(profile?.subjectsCsv, level, stream) {
        val list = profile?.subjectsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        if (list.isNotEmpty()) list else CurriculumCatalog.availableSubjects(level, stream)
    }

    var showEditor by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var draftSubject by remember { mutableStateOf(enrolledSubjects.firstOrNull() ?: "Mathematics") }
    var draftChapter by remember { mutableStateOf("Chapter 1") }
    var draftTitle by remember { mutableStateOf("") }
    var draftContent by remember { mutableStateOf("") }
    var draftType by remember { mutableStateOf(NoteType.MANUAL) }
    var draftTags by remember { mutableStateOf("") }

    fun openNewNote(
        subject: String = enrolledSubjects.firstOrNull() ?: "Mathematics",
        chapter: String = "Chapter 1",
        title: String = "",
        content: String = "",
        type: NoteType = NoteType.MANUAL,
    ) {
        editingId = null
        draftSubject = subject
        draftChapter = chapter
        draftTitle = title
        draftContent = content
        draftType = type
        draftTags = ""
        showEditor = true
    }

    fun openExistingNote(note: StudyNoteEntity) {
        editingId = note.id
        draftSubject = note.subject
        draftChapter = note.chapter
        draftTitle = note.title
        draftContent = note.content
        draftType = NoteType.fromString(note.noteType)
        draftTags = note.tagsCsv
        showEditor = true
    }

    val quickImageOcrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.ocrIntoNote(context, uri, isPdf = false) { extracted ->
                openNewNote(
                    title = "Scanned Handwritten/Printed Note",
                    content = extracted,
                    type = NoteType.OCR_CAPTURE,
                )
            }
        }
    }

    val quickPdfOcrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.ocrIntoNote(context, uri, isPdf = true) { extracted ->
                openNewNote(
                    title = "PDF Notes Capture",
                    content = extracted,
                    type = NoteType.OCR_CAPTURE,
                )
            }
        }
    }

    val filteredNotes = remember(allNotes, state.searchQuery, state.subjectFilter) {
        val q = state.searchQuery.trim().lowercase()
        allNotes.filter { note ->
            val matchesSubject = state.subjectFilter == "All" || note.subject.equals(state.subjectFilter, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                note.chapter.lowercase().contains(q) ||
                note.tagsCsv.lowercase().contains(q)
            matchesSubject && matchesQuery
        }
    }

    val filterSubjects = remember(enrolledSubjects, allNotes) {
        listOf("All") + (enrolledSubjects + allNotes.map { it.subject }).distinct()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.error != null) {
                item {
                    StatusBanner(state.error.orEmpty(), isError = true, onDismiss = { viewModel.clearNotesBanner() })
                }
            }
            if (state.statusMessage != null) {
                item {
                    StatusBanner(state.statusMessage.orEmpty(), isError = false, onDismiss = { viewModel.clearNotesBanner() })
                }
            }

            // Notebook Index Search + OCR Toolbar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NOTEBOOK INDEX", style = MonoLabelStyle, color = studyColors.mastery)
                            Text("${filteredNotes.size} notes saved", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    quickImageOcrLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !state.isGenerating,
                                modifier = Modifier.height(48.dp).testTag("notes_ocr_image_button"),
                            ) {
                                Icon(Icons.Rounded.DocumentScanner, contentDescription = "Scan image OCR", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("OCR")
                            }
                            OutlinedButton(
                                onClick = { quickPdfOcrLauncher.launch(arrayOf("application/pdf")) },
                                enabled = !state.isGenerating,
                                modifier = Modifier.height(48.dp).testTag("notes_ocr_pdf_button"),
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Scan PDF OCR", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.setNoteSearch(it) },
                        label = { Text("Search title, chapter, tags, or content") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("notes_search_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterSubjects) { subj ->
                            FilterChip(
                                selected = state.subjectFilter == subj,
                                onClick = { viewModel.setNoteSubjectFilter(subj) },
                                label = { Text(subj) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = studyColors.masteryContainer,
                                    selectedLabelColor = studyColors.mastery,
                                ),
                            )
                        }
                    }
                }
            }

            if (state.isGenerating) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = studyColors.mastery)
                        Spacer(Modifier.width(12.dp))
                        Text("Processing OCR or generating AI study notes...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item { HorizontalDivider(color = studyColors.hairlineBorder) }

            if (filteredNotes.isEmpty()) {
                item {
                    Text(
                        text = if (allNotes.isEmpty()) {
                            "No notes saved yet. Tap + New Note to write manually, generate AI revision notes, or scan handwritten pages."
                        } else {
                            "No notes match your current search or subject filter."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = studyColors.subtleText,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    val dateStr = remember(note.updatedAtMillis) {
                        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(note.updatedAtMillis))
                    }
                    val noteType = NoteType.fromString(note.noteType)
                    val accentColor = when (noteType) {
                        NoteType.MANUAL -> studyColors.sky
                        NoteType.OCR_CAPTURE -> studyColors.mastery
                        else -> studyColors.violet
                    }
                    val badgeContainer = when (noteType) {
                        NoteType.MANUAL -> studyColors.skyContainer
                        NoteType.OCR_CAPTURE -> studyColors.masteryContainer
                        else -> studyColors.violetContainer
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accentColor),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BadgePill(
                                        text = noteType.displayName,
                                        containerColor = badgeContainer,
                                        contentColor = accentColor,
                                    )
                                    Text(dateStr, style = MaterialTheme.typography.labelSmall, color = studyColors.subtleText)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${note.subject} · ${note.chapter}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Medium,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studyColors.subtleText,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (note.tagsCsv.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Tags: ${note.tagsCsv}", style = MaterialTheme.typography.labelSmall, color = studyColors.xpAmber)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = { openExistingNote(note) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit note")
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString("${note.title}\n${note.subject} - ${note.chapter}\n\n${note.content}"))
                                            Toast.makeText(context, "Copied note to clipboard", Toast.LENGTH_SHORT).show()
                                        },
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy note")
                                    }
                                    IconButton(
                                        onClick = { viewModel.exportPdf(context, note.title, "${note.subject} · ${note.chapter}\n\n${note.content}") },
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export note as PDF")
                                    }
                                    IconButton(
                                        onClick = {
                                            OcrAndPdfHelper.printTextDocument(
                                                context = context,
                                                jobName = note.title,
                                                title = "${note.title} (${note.subject})",
                                                body = note.content,
                                            )
                                        },
                                    ) {
                                        Icon(Icons.Rounded.Print, contentDescription = "Print note")
                                    }
                                    IconButton(onClick = { viewModel.deleteNote(note.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = studyColors.weak)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = studyColors.hairlineBorder)
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { openNewNote() },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("New Note", fontWeight = FontWeight.SemiBold) },
            containerColor = studyColors.mastery,
            contentColor = studyColors.mastery.contrastInk(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("notes_new_button"),
        )
    }

    if (showEditor) {
        val editorImageLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                viewModel.ocrIntoNote(context, uri, isPdf = false) { extracted ->
                    draftContent = if (draftContent.isBlank()) extracted else "$draftContent\n\n$extracted"
                    if (draftType == NoteType.MANUAL) draftType = NoteType.OCR_CAPTURE
                }
            }
        }

        Dialog(
            onDismissRequest = { showEditor = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                color = studyColors.cardSurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, studyColors.hairlineBorder),
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (editingId == null) "Create Study Note" else "Edit Note", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showEditor = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close note editor")
                        }
                    }

                    Text("Subject", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        enrolledSubjects.forEach { subj ->
                            FilterChip(
                                selected = draftSubject == subj,
                                onClick = {
                                    draftSubject = subj
                                    val firstChap = CurriculumCatalog.chaptersFor(board, level, subj).firstOrNull()?.title
                                    if (!firstChap.isNullOrBlank() && draftChapter == "Chapter 1") {
                                        draftChapter = firstChap
                                    }
                                },
                                label = { Text(subj) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftChapter,
                        onValueChange = { draftChapter = it },
                        label = { Text("Chapter / Topic") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Note Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
                    )

                    Text("Note Category", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            NoteType.MANUAL,
                            NoteType.AI_CHAPTER,
                            NoteType.AI_REVISION,
                            NoteType.AI_DETAILED,
                            NoteType.AI_QUESTIONS,
                            NoteType.AI_SIMPLIFIED,
                            NoteType.OCR_CAPTURE,
                        ).forEach { nt ->
                            FilterChip(
                                selected = draftType == nt,
                                onClick = { draftType = nt },
                                label = { Text(nt.displayName) },
                            )
                        }
                    }

                    Text("Generate with OpenRouter AI or OCR", style = MaterialTheme.typography.labelLarge, color = studyColors.violet)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            NoteType.AI_CHAPTER,
                            NoteType.AI_REVISION,
                            NoteType.AI_DETAILED,
                            NoteType.AI_QUESTIONS,
                            NoteType.AI_SIMPLIFIED,
                        ).forEach { aiType ->
                            OutlinedButton(
                                onClick = {
                                    viewModel.generateAiNote(
                                        board = board,
                                        level = level,
                                        subject = draftSubject,
                                        chapter = draftChapter.ifBlank { "Key Concepts" },
                                        noteType = aiType,
                                        seedText = draftContent,
                                    ) { genTitle, genBody ->
                                        if (draftTitle.isBlank()) draftTitle = genTitle
                                        draftContent = genBody
                                        draftType = aiType
                                    }
                                },
                                enabled = !state.isGenerating,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(aiType.displayName)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                editorImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !state.isGenerating,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Append OCR Photo")
                        }
                    }

                    if (state.isGenerating) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Generating note content...", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    OutlinedTextField(
                        value = draftContent,
                        onValueChange = { draftContent = it },
                        label = { Text("Note Content") },
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth().testTag("note_content_input"),
                    )

                    OutlinedTextField(
                        value = draftTags,
                        onValueChange = { draftTags = it },
                        label = { Text("Tags (comma separated, e.g. exam, formulas)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextButton(
                            onClick = { showEditor = false },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                viewModel.saveNote(
                                    id = editingId,
                                    subject = draftSubject,
                                    chapter = draftChapter.ifBlank { "General" },
                                    title = draftTitle.ifBlank { "$draftSubject - $draftChapter" },
                                    content = draftContent,
                                    noteType = draftType,
                                    tagsCsv = draftTags,
                                )
                                showEditor = false
                            },
                            enabled = draftContent.isNotBlank() && !state.isGenerating,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("save_note_button"),
                        ) {
                            Text("Save Note")
                        }
                    }
                }
            }
        }
    }
}
