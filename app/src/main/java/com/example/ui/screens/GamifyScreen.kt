package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.CognitiveExerciseType
import com.example.model.CurriculumCatalog
import com.example.model.EducationBoard
import com.example.ui.components.BadgePill
import com.example.ui.components.SectionHeader
import com.example.ui.components.SolidColorBanner
import com.example.ui.components.StudioCard
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.DashboardOverviewState
import com.example.ui.viewmodel.PracticeViewModel
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun GamifyScreen(
    profile: UserProfileEntity?,
    overview: DashboardOverviewState,
    viewModel: PracticeViewModel,
    onStartBossBattle: () -> Unit,
) {
    val studyColors = LocalStudyColors.current
    val cognitiveScores by viewModel.cognitiveScores.collectAsStateWithLifecycle()
    var activeDrill by remember { mutableStateOf<CognitiveExerciseType?>(null) }

    val board = EducationBoard.fromString(profile?.board)
    val level = AcademicLevel.fromString(profile?.academicLevel)
    val subject = profile?.lastSubject ?: "Mathematics"
    val chapter = profile?.lastChapter ?: CurriculumCatalog.chaptersFor(board, level, subject).firstOrNull()?.title.orEmpty()

    if (activeDrill != null) {
        CognitiveDrillArena(
            type = activeDrill!!,
            onFinish = { score, max, ms ->
                viewModel.saveCognitiveResult(activeDrill!!, score, max, ms)
                activeDrill = null
            },
            onCancel = { activeDrill = null },
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Level & Streak Header Strip
        item {
            Surface(
                color = studyColors.xpAmberContainer,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Level ${profile?.level ?: 1} Scholar", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "${profile?.xp ?: 0} XP · ${profile?.streakDays ?: 1}-Day Streak",
                                style = MonoLabelStyle,
                                color = studyColors.xpAmber,
                            )
                        }
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = studyColors.xpAmber, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    val progress = ((profile?.xp ?: 0) % 250) / 250f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                        color = studyColors.xpAmber,
                        trackColor = Color.White.copy(alpha = 0.5f),
                    )
                }
            }
        }

        // Solid Crimson Boss Battle Spotlight
        item {
            SolidColorBanner(
                backgroundColor = Color(0xFFB91C1C),
                contentColor = Color.White,
            ) {
                Text("10 QUESTIONS · 6 MIN TIMER", style = MonoLabelStyle, color = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.height(6.dp))
                Text("Chapter Boss Battle", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    "Progressive challenge on $subject — $chapter",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.startBossBattle(board, level, subject, chapter)
                        onStartBossBattle()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFFB91C1C),
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_boss_battle_button"),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Enter Boss Battle", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Horizontal Achievements Shelf
        item {
            SectionHeader("Achievements", "Milestones earned from streaks & practice")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(overview.badges) { badge ->
                    Surface(
                        color = if (badge.unlocked) studyColors.masteryContainer else studyColors.cardSurface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            1.dp,
                            if (badge.unlocked) studyColors.mastery.copy(alpha = 0.5f) else studyColors.hairlineBorder,
                        ),
                        modifier = Modifier.width(172.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BadgePill(
                                text = if (badge.unlocked) "Unlocked" else "${badge.xpThreshold} XP",
                                containerColor = if (badge.unlocked) studyColors.mastery else studyColors.cardElevated,
                                contentColor = if (badge.unlocked) studyColors.mastery.contrastInk() else studyColors.subtleText,
                            )
                            Text(badge.title, style = MaterialTheme.typography.titleSmall)
                            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText, maxLines = 2)
                        }
                    }
                }
            }
        }

        // Daily Challenges Checklist
        item {
            SectionHeader("Daily Challenges")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = studyColors.cardSurface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, studyColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    overview.dailyChallenges.forEachIndexed { idx, dc ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = if (dc.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (dc.completed) "Completed" else "In progress",
                                tint = if (dc.completed) studyColors.mastery else studyColors.subtleText,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dc.title, style = MaterialTheme.typography.titleSmall)
                                Text("${dc.currentCount}/${dc.targetCount} · +${dc.xpReward} XP", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                            }
                        }
                        if (idx < overview.dailyChallenges.lastIndex) {
                            HorizontalDivider(color = studyColors.hairlineBorder)
                        }
                    }
                }
            }
        }

        // Cognitive Brain Drills List
        item {
            SectionHeader("Cognitive Drills", "Memory, Focus, Logic, Speed & Pattern")
            Spacer(Modifier.height(8.dp))
            Surface(
                color = studyColors.cardSurface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, studyColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    CognitiveExerciseType.entries.forEachIndexed { idx, drill ->
                        val best = cognitiveScores.filter { it.exerciseType == drill.name }.maxByOrNull { it.score }
                        val drillColor = when (drill) {
                            CognitiveExerciseType.MEMORY -> studyColors.violet
                            CognitiveExerciseType.FOCUS -> studyColors.pink
                            CognitiveExerciseType.LOGIC -> studyColors.sky
                            CognitiveExerciseType.PROCESSING_SPEED -> studyColors.orange
                            CognitiveExerciseType.PATTERN -> studyColors.mastery
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, tint = drillColor)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(drill.title, style = MaterialTheme.typography.titleSmall)
                                Text(drill.subtitle, style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                                if (best != null) {
                                    Text("Best: ${best.score}/${best.maxScore}", style = MonoLabelStyle, color = studyColors.mastery)
                                }
                            }
                            Button(
                                onClick = { activeDrill = drill },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = drillColor,
                                    contentColor = if (drill == CognitiveExerciseType.LOGIC || drill == CognitiveExerciseType.PROCESSING_SPEED || drill == CognitiveExerciseType.PATTERN) Color(0xFF090C12) else Color.White,
                                ),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${drill.title}")
                            }
                        }
                        if (idx < CognitiveExerciseType.entries.lastIndex) {
                            HorizontalDivider(color = studyColors.hairlineBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CognitiveDrillArena(
    type: CognitiveExerciseType,
    onFinish: (score: Int, maxScore: Int, reactionMs: Long) -> Unit,
    onCancel: () -> Unit,
) {
    val studyColors = LocalStudyColors.current
    var round by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    val maxRounds = 5
    val startMs = remember { System.currentTimeMillis() }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(type.title, style = MaterialTheme.typography.headlineSmall)
                Text("Round $round / $maxRounds · Score: $score", style = MonoLabelStyle, color = MaterialTheme.colorScheme.primary)
            }
            OutlinedButton(onClick = onCancel) { Text("Exit") }
        }

        when (type) {
            CognitiveExerciseType.MEMORY -> {
                val targetCells = remember(round) { (0 until 16).shuffled().take(4).toSet() }
                var showingTargets by remember(round) { mutableStateOf(true) }
                var picked by remember(round) { mutableStateOf(emptySet<Int>()) }

                LaunchedEffect(round) {
                    showingTargets = true
                    delay(1400L)
                    showingTargets = false
                }

                Text(
                    if (showingTargets) "Memorize the highlighted tiles..." else "Tap the 4 tiles you saw!",
                    style = MaterialTheme.typography.titleMedium,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0 until 4) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 4) {
                                val idx = r * 4 + c
                                val bg = when {
                                    showingTargets && idx in targetCells -> MaterialTheme.colorScheme.primary
                                    !showingTargets && idx in picked && idx in targetCells -> studyColors.mastery
                                    !showingTargets && idx in picked -> studyColors.weak
                                    else -> studyColors.cardSurface
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .clickable(enabled = !showingTargets && idx !in picked) {
                                            picked = picked + idx
                                            if (picked.size >= 4) {
                                                val roundSuccess = picked.intersect(targetCells).size >= 3
                                                if (roundSuccess) score++
                                                if (round < maxRounds) round++ else onFinish(score, maxRounds, System.currentTimeMillis() - startMs)
                                            }
                                        },
                                )
                            }
                        }
                    }
                }
            }

            CognitiveExerciseType.FOCUS -> {
                val colorPool = remember {
                    listOf("RED" to Color(0xFFEF4444), "BLUE" to Color(0xFF2563EB), "GREEN" to Color(0xFF0D9488), "AMBER" to Color(0xFFD97706))
                }
                val wordPair = remember(round) { colorPool.random() }
                val inkPair = remember(round) { colorPool.random() }

                StudioCard {
                    Text("Tap the INK COLOR of this word (not the text!):", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Text(wordPair.first, style = MaterialTheme.typography.displaySmall, color = inkPair.second)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorPool.forEach { (name, _) ->
                        Button(
                            onClick = {
                                if (name == inkPair.first) score++
                                if (round < maxRounds) round++ else onFinish(score, maxRounds, System.currentTimeMillis() - startMs)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(name, color = Color.White)
                        }
                    }
                }
            }

            CognitiveExerciseType.LOGIC -> {
                val step = remember(round) { (2..7).random() + round }
                val start = remember(round) { (3..15).random() }
                val seq = listOf(start, start + step, start + step * 2, start + step * 3)
                val answer = start + step * 4
                val choices = remember(round) {
                    listOf(answer, answer + step, answer - 2, answer + 3).distinct().shuffled()
                }
                StudioCard {
                    Text("What comes next in the sequence?", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("${seq.joinToString(", ")}, ?", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                }
                choices.forEach { opt ->
                    Button(
                        onClick = {
                            if (opt == answer) score++
                            if (round < maxRounds) round++ else onFinish(score, maxRounds, System.currentTimeMillis() - startMs)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text("$opt") }
                }
            }

            CognitiveExerciseType.PROCESSING_SPEED -> {
                val a = remember(round) { Random.nextInt(12, 48) }
                val b = remember(round) { Random.nextInt(7, 29) }
                val ans = a + b
                val opts = remember(round) { listOf(ans, ans + 4, ans - 3, ans + 10).shuffled() }
                StudioCard {
                    Text("Solve as fast as possible:", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("$a + $b = ?", style = MaterialTheme.typography.displaySmall, color = studyColors.xpAmber)
                }
                opts.forEach { opt ->
                    Button(
                        onClick = {
                            if (opt == ans) score++
                            if (round < maxRounds) round++ else onFinish(score, maxRounds, System.currentTimeMillis() - startMs)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text("$opt") }
                }
            }

            CognitiveExerciseType.PATTERN -> {
                val symbols = remember(round) {
                    val base = listOf("▲", "■", "●", "◆").shuffled()
                    Triple(base[0], base[1], base[2])
                }
                val answer = symbols.second
                val options = remember(round) { listOf("▲", "■", "●", "◆") }
                StudioCard {
                    Text("Identify the missing element in the repeating pattern:", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Text("${symbols.first}  ${symbols.second}  ${symbols.third}  ${symbols.first}  ?  ${symbols.third}", style = MaterialTheme.typography.headlineMedium)
                }
                options.forEach { opt ->
                    Button(
                        onClick = {
                            if (opt == answer) score++
                            if (round < maxRounds) round++ else onFinish(score, maxRounds, System.currentTimeMillis() - startMs)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text(opt, style = MaterialTheme.typography.titleLarge) }
                }
            }
        }
    }
}
