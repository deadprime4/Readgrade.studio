package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.AcademicLevel
import com.example.model.EducationBoard
import com.example.model.PucStream
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.DashboardOverviewState

enum class AppDestination {
    HOME,
    RANDOM_QUIZ,
    GAMIFY,
    FOCUS,
    AI_TUTOR,
    VOICE_LEARNING,
    ANIMATED_LEARNING,
    LOCK_IN,
    NOTES,
    TEXTBOOK_SOLUTIONS,
    YOUTUBE_LEARNING,
    SETTINGS,
}

private data class BentoTile(
    val dest: AppDestination,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val wash: Color,
    val tag: String? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: DashboardOverviewState,
    onNavigate: (AppDestination) -> Unit,
    onPracticeWeakTopic: (String, String) -> Unit,
) {
    val studyColors = LocalStudyColors.current
    val profile = state.profile
    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    val stream = PucStream.fromString(profile?.stream)
    val xp = profile?.xp ?: 0
    val userLevel = profile?.level ?: 1
    val levelProgress = ((xp % 250) / 250f).coerceIn(0.06f, 1f)
    val streakDays = profile?.streakDays ?: 0
    val chaptersPracticed = state.recentQuizzes.map { it.chapter }.distinct().size
    val dailyGoal = (profile?.dailyGoalMinutes ?: 60).coerceAtLeast(1)
    val todayFocus = profile?.todayFocusMinutes ?: 0

    val bentoTiles = listOf(
        BentoTile(
            dest = AppDestination.RANDOM_QUIZ,
            icon = Icons.Rounded.Shuffle,
            title = "Random Questions",
            subtitle = "Unlimited MCQs across chapters",
            accent = studyColors.mastery,
            wash = studyColors.masteryContainer,
            tag = "continue_learning_quiz_button",
        ),
        BentoTile(
            dest = AppDestination.AI_TUTOR,
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            title = "AI Textbook Tutor",
            subtitle = "Upload pages, learn by chat",
            accent = studyColors.violet,
            wash = studyColors.violetContainer,
        ),
        BentoTile(
            dest = AppDestination.ANIMATED_LEARNING,
            icon = Icons.Rounded.Movie,
            title = "Animated Learning",
            subtitle = "Find animated explainers",
            accent = studyColors.sky,
            wash = studyColors.skyContainer,
        ),
        BentoTile(
            dest = AppDestination.LOCK_IN,
            icon = Icons.Rounded.TrackChanges,
            title = "Lock In",
            subtitle = "Written answers, graded by AI",
            accent = studyColors.xpAmber,
            wash = studyColors.xpAmberContainer,
        ),
        BentoTile(
            dest = AppDestination.NOTES,
            icon = Icons.Rounded.EditNote,
            title = "Notes & OCR",
            subtitle = "Photos to notes, export PDF",
            accent = studyColors.indigo,
            wash = studyColors.indigoContainer,
        ),
        BentoTile(
            dest = AppDestination.GAMIFY,
            icon = Icons.Rounded.SportsEsports,
            title = "Gamify",
            subtitle = "Boss battles & brain games",
            accent = studyColors.pink,
            wash = studyColors.pinkContainer,
        ),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Compact Profile & Encouraging Header Line
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.photoUrl,
                                contentDescription = "Profile photo",
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape),
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        val streamTag = if (level.isPuc && stream != PucStream.NONE) " · ${stream.displayName}" else ""
                        Column {
                            Text(
                                text = profile?.displayName ?: "Student",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${board.shortName} · ${level.displayName}$streamTag · ${profile?.lastSubject ?: "Study"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = studyColors.subtleText,
                            )
                        }
                    }
                    Surface(
                        color = studyColors.cardElevated,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, studyColors.hairlineBorder),
                        modifier = Modifier.clickable { onNavigate(AppDestination.SETTINGS) },
                    ) {
                        Text(
                            text = "${todayFocus}/${dailyGoal}m",
                            style = MonoLabelStyle,
                            color = studyColors.sky,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                Text(
                    text = "Every answer you attempt builds your streak, even the wrong ones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                )
            }
        }

        // Level / XP Hero Card matching screenshot
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, studyColors.hairlineBorder),
                color = studyColors.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    studyColors.masteryContainer.copy(alpha = 0.9f),
                                    studyColors.cardSurface,
                                    studyColors.cardSurface,
                                ),
                            ),
                        )
                        .padding(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "LEVEL $userLevel",
                                style = MonoLabelStyle,
                                color = studyColors.subtleText,
                            )
                            Surface(
                                color = studyColors.cardElevated.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, studyColors.hairlineBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = studyColors.xpAmber,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "$streakDays day streak",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                ) {
                                    append("$xp")
                                }
                                withStyle(
                                    SpanStyle(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = studyColors.subtleText,
                                    ),
                                ) {
                                    append("  XP")
                                }
                            },
                        )

                        // Gradient XP Progress Bar (emerald -> sky -> violet)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(studyColors.cardElevated),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(levelProgress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                studyColors.mastery,
                                                studyColors.sky,
                                                studyColors.violet,
                                            ),
                                        ),
                                    ),
                            )
                        }

                        HorizontalDivider(color = studyColors.hairlineBorder)

                        // 3-Column Stats Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeroStatItem(
                                icon = Icons.Rounded.LocalFireDepartment,
                                iconTint = studyColors.xpAmber,
                                value = "$streakDays",
                                label = "STREAK",
                                modifier = Modifier.weight(1f),
                            )
                            VerticalDivider(modifier = Modifier.height(34.dp), color = studyColors.hairlineBorder)
                            HeroStatItem(
                                icon = Icons.Rounded.EmojiEvents,
                                iconTint = studyColors.subtleText,
                                value = "$chaptersPracticed",
                                label = "CHAPTERS",
                                modifier = Modifier.weight(1f),
                            )
                            VerticalDivider(modifier = Modifier.height(34.dp), color = studyColors.hairlineBorder)
                            HeroStatItem(
                                icon = Icons.Rounded.TrackChanges,
                                iconTint = studyColors.sky,
                                value = "${state.averageAccuracy}%",
                                label = "ACCURACY",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 2x3 Tinted Module Grid matching screenshot
        bentoTiles.chunked(2).forEach { pair ->
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { tile ->
                        BentoModuleCard(
                            tile = tile,
                            onClick = { onNavigate(tile.dest) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .let { m -> if (tile.tag != null) m.testTag(tile.tag) else m },
                        )
                    }
                }
            }
        }

        // Full-Width Focus Sprint Banner matching screenshot
        item {
            Surface(
                color = studyColors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, studyColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(AppDestination.FOCUS) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(studyColors.xpAmberContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = studyColors.xpAmber,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start a focus sprint",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "25 minutes of deep work, then a break",
                            style = MaterialTheme.typography.bodySmall,
                            color = studyColors.subtleText,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open Focus Sprint",
                        tint = studyColors.subtleText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Quick Tools Row for Voice Learning, Textbook Solutions & YouTube Lectures
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickSecondaryChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = "Voice AI",
                    accent = studyColors.pink,
                    wash = studyColors.pinkContainer,
                    onClick = { onNavigate(AppDestination.VOICE_LEARNING) },
                    modifier = Modifier.weight(1f),
                )
                QuickSecondaryChip(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    label = "Solutions",
                    accent = studyColors.indigo,
                    wash = studyColors.indigoContainer,
                    onClick = { onNavigate(AppDestination.TEXTBOOK_SOLUTIONS) },
                    modifier = Modifier.weight(1f),
                )
                QuickSecondaryChip(
                    icon = Icons.Rounded.VideoLibrary,
                    label = "YouTube",
                    accent = studyColors.weak,
                    wash = studyColors.weakContainer,
                    onClick = { onNavigate(AppDestination.YOUTUBE_LEARNING) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Weak Topics Radar (when present)
        if (state.weakTopics.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "NEEDS REVISION · TAP TO DRILL",
                        style = MonoLabelStyle,
                        color = studyColors.weak,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.weakTopics.take(6).forEach { wt ->
                            Surface(
                                color = studyColors.weakContainer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, studyColors.weak.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable { onPracticeWeakTopic(wt.subject, wt.chapter) },
                            ) {
                                Text(
                                    text = "${wt.subject}: ${wt.topic} (${wt.missCount}x)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = studyColors.weak,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Footer Reassurance Line matching screenshot
        item {
            Text(
                text = "Progress is saved to your account. Clearing a chat never deletes it.",
                style = MaterialTheme.typography.bodySmall,
                color = studyColors.subtleText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun HeroStatItem(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val studyColors = LocalStudyColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = studyColors.subtleText,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun BentoModuleCard(
    tile: BentoTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val studyColors = LocalStudyColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.22f)),
        color = studyColors.cardSurface,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tile.wash,
                            studyColors.cardSurface,
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tile.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = null,
                            tint = tile.accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open ${tile.title}",
                        tint = studyColors.subtleText.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tile.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = studyColors.subtleText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickSecondaryChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    wash: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = wash,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
