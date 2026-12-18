package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.StudyNoteEntity
import com.example.data.local.YouTubeEntryEntity
import com.example.data.remote.OpenRouterService
import com.example.data.remote.YouTubeClient
import com.example.data.repository.StudyRepository
import com.example.model.AcademicLevel
import com.example.model.CurriculumCatalog
import com.example.model.EducationBoard
import com.example.model.NoteType
import com.example.model.TextbookExercise
import com.example.model.TextbookQuestion
import com.example.model.YouTubeVideoItem
import com.example.util.OcrAndPdfHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class NotesUiState(
    val searchQuery: String = "",
    val subjectFilter: String = "All",
    val isGenerating: Boolean = false,
    val statusMessage: String? = null,
    val error: String? = null,
)

data class TextbookUiState(
    val board: EducationBoard = EducationBoard.KARNATAKA,
    val level: AcademicLevel = AcademicLevel.CLASS_10,
    val subject: String = "Sanskrit",
    val chapterTitle: String = "प्रथमः पाठः — सुभाषितानि",
    val selectedExerciseHeading: String = "",
    val customExercises: List<TextbookExercise> = emptyList(),
    val isLoadingAi: Boolean = false,
    val error: String? = null,
    val statusMessage: String? = null,
)

data class YouTubeUiState(
    val query: String = "",
    val kindFilter: String = "video", // video, channel, playlist
    val results: List<YouTubeVideoItem> = emptyList(),
    val nextPageToken: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val activeVideo: YouTubeVideoItem? = null,
)

class LibraryViewModel(
    private val repository: StudyRepository,
    private val openRouterService: OpenRouterService,
    private val youTubeClient: YouTubeClient,
    private val uid: String,
) : ViewModel() {

    val notes: StateFlow<List<StudyNoteEntity>> = repository.observeNotes(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedVideos: StateFlow<List<YouTubeEntryEntity>> = repository.observeSavedVideos(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val watchHistory: StateFlow<List<YouTubeEntryEntity>> = repository.observeVideoHistory(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _notesState = MutableStateFlow(NotesUiState())
    val notesState: StateFlow<NotesUiState> = _notesState.asStateFlow()

    private val _textbookState = MutableStateFlow(TextbookUiState())
    val textbookState: StateFlow<TextbookUiState> = _textbookState.asStateFlow()

    private val _youtubeState = MutableStateFlow(YouTubeUiState())
    val youtubeState: StateFlow<YouTubeUiState> = _youtubeState.asStateFlow()

    // --- NOTES ---
    fun setNoteSearch(query: String) {
        _notesState.update { it.copy(searchQuery = query) }
    }

    fun setNoteSubjectFilter(subject: String) {
        _notesState.update { it.copy(subjectFilter = subject) }
    }

    fun saveNote(
        id: String?,
        subject: String,
        chapter: String,
        title: String,
        content: String,
        noteType: NoteType,
        tagsCsv: String,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = StudyNoteEntity(
                id = id ?: "note_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                userId = uid,
                subject = subject,
                chapter = chapter,
                title = title.ifBlank { "$subject Notes" },
                content = content,
                noteType = noteType.name,
                tagsCsv = tagsCsv,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            repository.saveNote(entity)
            _notesState.update { it.copy(statusMessage = "Note saved locally & synced.") }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch { repository.deleteNote(uid, noteId) }
    }

    fun generateAiNote(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
        chapter: String,
        noteType: NoteType,
        seedText: String,
        onGenerated: (String, String) -> Unit,
    ) {
        _notesState.update { it.copy(isGenerating = true, error = null) }
        viewModelScope.launch {
            val res = openRouterService.generateNoteContent(board, level, subject, chapter, noteType, seedText)
            res.fold(
                onSuccess = { generated ->
                    _notesState.update { it.copy(isGenerating = false) }
                    onGenerated("${noteType.displayName}: $chapter", generated)
                },
                onFailure = { e -> _notesState.update { it.copy(isGenerating = false, error = e.message) } }
            )
        }
    }

    fun ocrIntoNote(context: Context, uri: Uri, isPdf: Boolean, onTextExtracted: (String) -> Unit) {
        _notesState.update { it.copy(isGenerating = true, error = null) }
        viewModelScope.launch {
            val res = if (isPdf) OcrAndPdfHelper.processPdfUri(context, uri) else OcrAndPdfHelper.processImageUri(context, uri)
            res.fold(
                onSuccess = { att ->
                    _notesState.update { it.copy(isGenerating = false) }
                    onTextExtracted(att.extractedText.ifBlank { "No readable text found in ${att.fileName}." })
                },
                onFailure = { e -> _notesState.update { it.copy(isGenerating = false, error = e.localizedMessage) } }
            )
        }
    }

    fun exportPdf(context: Context, title: String, content: String) {
        viewModelScope.launch {
            val res = OcrAndPdfHelper.exportTextToPdfFile(context, title, content, title)
            res.fold(
                onSuccess = { file ->
                    _notesState.update { it.copy(statusMessage = "PDF saved: ${file.name}") }
                    _textbookState.update { it.copy(statusMessage = "PDF saved: ${file.name}") }
                },
                onFailure = { e ->
                    _notesState.update { it.copy(error = e.localizedMessage) }
                }
            )
        }
    }

    fun clearNotesBanner() {
        _notesState.update { it.copy(statusMessage = null, error = null) }
    }

    // --- TEXTBOOK SOLUTIONS ---
    fun selectTextbookParams(
        board: EducationBoard? = null,
        level: AcademicLevel? = null,
        subject: String? = null,
        chapterTitle: String? = null,
        exerciseHeading: String? = null,
    ) {
        _textbookState.update { cur ->
            val nextBoard = board ?: cur.board
            val nextLevel = level ?: cur.level
            val nextSubject = subject ?: cur.subject
            val chapters = CurriculumCatalog.chaptersFor(nextBoard, nextLevel, nextSubject)
            val nextChap = chapterTitle ?: if (subject != null || level != null) {
                chapters.firstOrNull()?.title ?: "Chapter 1"
            } else cur.chapterTitle
            val matchedChap = chapters.firstOrNull { it.title == nextChap }
            val nextEx = exerciseHeading ?: matchedChap?.exercises?.firstOrNull()?.heading.orEmpty()
            cur.copy(
                board = nextBoard,
                level = nextLevel,
                subject = nextSubject,
                chapterTitle = nextChap,
                selectedExerciseHeading = nextEx,
                customExercises = if (chapterTitle != null || subject != null || level != null) emptyList() else cur.customExercises,
                error = null,
                statusMessage = null,
            )
        }
    }

    fun uploadTextbookPageForSolutions(context: Context, uri: Uri, isPdf: Boolean) {
        val st = _textbookState.value
        _textbookState.update { it.copy(isLoadingAi = true, error = null) }
        viewModelScope.launch {
            val ocrRes = if (isPdf) OcrAndPdfHelper.processPdfUri(context, uri) else OcrAndPdfHelper.processImageUri(context, uri)
            ocrRes.fold(
                onSuccess = { att ->
                    if (att.extractedText.isBlank()) {
                        _textbookState.update {
                            it.copy(isLoadingAi = false, error = "Could not extract text from ${att.fileName}. Try a clearer textbook photo.")
                        }
                        return@fold
                    }
                    val solRes = openRouterService.generateTextbookSolutionsFromContext(
                        board = st.board,
                        level = st.level,
                        subject = st.subject,
                        chapter = st.chapterTitle,
                        exerciseHeading = st.selectedExerciseHeading.ifBlank { "Uploaded Textbook Exercise" },
                        uploadedQuestionsText = att.extractedText,
                    )
                    solRes.fold(
                        onSuccess = { questions: List<TextbookQuestion> ->
                            val newEx = TextbookExercise(
                                heading = "Uploaded: ${att.fileName}",
                                questions = questions,
                                isVerifiedBundled = false,
                            )
                            _textbookState.update {
                                it.copy(
                                    isLoadingAi = false,
                                    customExercises = it.customExercises + newEx,
                                    selectedExerciseHeading = newEx.heading,
                                    statusMessage = "Generated AI-labeled solutions from your uploaded textbook page.",
                                )
                            }
                        },
                        onFailure = { e -> _textbookState.update { it.copy(isLoadingAi = false, error = e.message) } }
                    )
                },
                onFailure = { e -> _textbookState.update { it.copy(isLoadingAi = false, error = e.localizedMessage) } }
            )
        }
    }

    // --- YOUTUBE LEARNING ---
    fun setYouTubeQuery(query: String) {
        _youtubeState.update { it.copy(query = query) }
    }

    fun setYouTubeFilter(kind: String) {
        _youtubeState.update { it.copy(kindFilter = kind) }
    }

    fun searchYouTube(customQuery: String? = null, loadMore: Boolean = false) {
        val st = _youtubeState.value
        val q = (customQuery ?: st.query).trim()
        if (q.isBlank()) return
        val token = if (loadMore) st.nextPageToken else null
        _youtubeState.update { it.copy(query = q, isLoading = true, error = null) }
        viewModelScope.launch {
            val res = youTubeClient.searchEducationalContent(
                query = q,
                kindFilter = st.kindFilter,
                pageToken = token,
            )
            res.fold(
                onSuccess = { page ->
                    _youtubeState.update {
                        it.copy(
                            isLoading = false,
                            results = if (loadMore) it.results + page.items else page.items,
                            nextPageToken = page.nextPageToken,
                        )
                    }
                },
                onFailure = { e -> _youtubeState.update { it.copy(isLoading = false, error = e.message) } }
            )
        }
    }

    fun openVideo(item: YouTubeVideoItem, boardContext: String) {
        _youtubeState.update { it.copy(activeVideo = item) }
        viewModelScope.launch {
            repository.recordYouTubeWatched(uid, item, boardContext)
            repository.awardXpAndContinue(uid, 5)
        }
    }

    fun closeVideo() {
        _youtubeState.update { it.copy(activeVideo = null) }
    }

    fun toggleSaveVideo(item: YouTubeVideoItem, boardContext: String) {
        viewModelScope.launch {
            repository.toggleSaveYouTube(uid, item, boardContext)
        }
    }
}
