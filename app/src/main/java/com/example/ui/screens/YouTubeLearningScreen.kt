package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.UserProfileEntity
import com.example.data.local.YouTubeEntryEntity
import com.example.model.AcademicLevel
import com.example.model.EducationBoard
import com.example.model.YouTubeVideoItem
import com.example.ui.components.BadgePill
import com.example.ui.components.StatusBanner
import com.example.ui.components.YouTubePlayerDialog
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.LibraryViewModel

private enum class YouTubeViewMode(val label: String) {
    SEARCH("Search"),
    SAVED("Saved"),
    HISTORY("History"),
}

@Composable
fun YouTubeLearningScreen(
    profile: UserProfileEntity?,
    viewModel: LibraryViewModel,
) {
    val state by viewModel.youtubeState.collectAsStateWithLifecycle()
    val savedVideos by viewModel.savedVideos.collectAsStateWithLifecycle()
    val history by viewModel.watchHistory.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val studyColors = LocalStudyColors.current

    var viewMode by remember { mutableStateOf(YouTubeViewMode.SEARCH) }

    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    val boardContext = "${board.shortName} · ${level.displayName} · ${profile?.lastSubject ?: "Study"}"

    LaunchedEffect(profile?.uid) {
        if (profile != null && state.query.isBlank()) {
            val defaultQuery = "${board.shortName} ${level.displayName} ${profile.lastSubject} ${profile.lastChapter}"
            viewModel.setYouTubeQuery(defaultQuery)
        }
    }

    val savedIds = remember(savedVideos) { savedVideos.map { it.externalId }.toSet() }

    state.activeVideo?.let { active ->
        YouTubePlayerDialog(
            item = active,
            onDismiss = { viewModel.closeVideo() },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("VIDEO LECTURE FEED", style = MonoLabelStyle, color = studyColors.weak)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(YouTubeViewMode.entries) { mode ->
                        val countSuffix = when (mode) {
                            YouTubeViewMode.SEARCH -> ""
                            YouTubeViewMode.SAVED -> " (${savedVideos.size})"
                            YouTubeViewMode.HISTORY -> " (${history.size})"
                        }
                        FilterChip(
                            selected = viewMode == mode,
                            onClick = { viewMode = mode },
                            label = { Text("${mode.label}$countSuffix") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.weakContainer,
                                selectedLabelColor = studyColors.weak,
                            ),
                        )
                    }
                    if (viewMode == YouTubeViewMode.SEARCH) {
                        items(listOf("video" to "Videos", "channel" to "Channels", "playlist" to "Playlists")) { (kind, label) ->
                            FilterChip(
                                selected = state.kindFilter == kind,
                                onClick = { viewModel.setYouTubeFilter(kind) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }

        when (viewMode) {
            YouTubeViewMode.SEARCH -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = { viewModel.setYouTubeQuery(it) },
                            label = { Text("Search lecture, board, chapter, or channel") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("youtube_search_input"),
                        )
                        Button(
                            onClick = { viewModel.searchYouTube(loadMore = false) },
                            enabled = !state.isLoading && state.query.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = studyColors.weak, contentColor = studyColors.weak.contrastInk()),
                            modifier = Modifier.height(54.dp).testTag("youtube_search_button"),
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = "Search YouTube")
                            }
                        }
                    }
                }

                if (state.error != null) {
                    item { StatusBanner(state.error.orEmpty(), isError = true) }
                }

                item { HorizontalDivider(color = studyColors.hairlineBorder) }

                if (state.results.isEmpty() && !state.isLoading && state.error == null) {
                    item {
                        Text(
                            text = "Tap the search button above to fetch lectures, playlists, and educational channels via YouTube Data API v3.",
                            style = MaterialTheme.typography.bodySmall,
                            color = studyColors.subtleText,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }

                items(state.results, key = { "${it.kind}_${it.id}" }) { item ->
                    YouTubeLectureRow(
                        item = item,
                        isSaved = savedIds.contains(item.id),
                        onPlay = { viewModel.openVideo(item, boardContext) },
                        onToggleSave = { viewModel.toggleSaveVideo(item, boardContext) },
                        onOpenExternal = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                        },
                    )
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = studyColors.hairlineBorder)
                }

                if (state.nextPageToken != null) {
                    item {
                        OutlinedButton(
                            onClick = { viewModel.searchYouTube(loadMore = true) },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Load More Results")
                        }
                    }
                }
            }

            YouTubeViewMode.SAVED -> {
                item { HorizontalDivider(color = studyColors.hairlineBorder) }
                if (savedVideos.isEmpty()) {
                    item {
                        Text(
                            "No saved videos or playlists yet. Tap the bookmark icon on any lecture.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = studyColors.subtleText,
                        )
                    }
                } else {
                    items(savedVideos, key = { it.id }) { entry ->
                        val item = entry.toVideoItem()
                        YouTubeLectureRow(
                            item = item,
                            isSaved = true,
                            onPlay = { viewModel.openVideo(item, boardContext) },
                            onToggleSave = { viewModel.toggleSaveVideo(item, boardContext) },
                            onOpenExternal = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                            },
                        )
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = studyColors.hairlineBorder)
                    }
                }
            }

            YouTubeViewMode.HISTORY -> {
                item { HorizontalDivider(color = studyColors.hairlineBorder) }
                if (history.isEmpty()) {
                    item {
                        Text(
                            "Your video watch history will appear here once you play a lesson.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = studyColors.subtleText,
                        )
                    }
                } else {
                    items(history, key = { "${it.id}_${it.updatedAtMillis}" }) { entry ->
                        val item = entry.toVideoItem()
                        YouTubeLectureRow(
                            item = item,
                            isSaved = entry.saved,
                            onPlay = { viewModel.openVideo(item, boardContext) },
                            onToggleSave = { viewModel.toggleSaveVideo(item, boardContext) },
                            onOpenExternal = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                            },
                        )
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = studyColors.hairlineBorder)
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeLectureRow(
    item: YouTubeVideoItem,
    isSaved: Boolean,
    onPlay: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    val studyColors = LocalStudyColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (item.thumbnailUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                ) {
                    Text(
                        text = item.kind.uppercase(),
                        style = MonoLabelStyle,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        } else {
            BadgePill(
                text = item.kind.uppercase(),
                containerColor = studyColors.weakContainer,
                contentColor = studyColors.weak,
            )
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildString {
                        append(item.channelTitle)
                        if (item.publishedAt.length >= 10) append(" · ${item.publishedAt.take(10)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = studyColors.subtleText,
                )
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = studyColors.subtleText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPlay) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = if (item.kind == "channel") "Open Channel" else "Watch", tint = studyColors.weak)
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove saved video" else "Save video",
                        tint = if (isSaved) studyColors.xpAmber else studyColors.subtleText,
                    )
                }
                IconButton(onClick = onOpenExternal) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Open in YouTube app")
                }
            }
        }
    }
}

private fun YouTubeEntryEntity.toVideoItem(): YouTubeVideoItem = YouTubeVideoItem(
    id = externalId,
    kind = kind,
    title = title,
    channelTitle = channelTitle,
    description = description,
    thumbnailUrl = thumbnailUrl,
    publishedAt = publishedAt,
    url = url,
)
