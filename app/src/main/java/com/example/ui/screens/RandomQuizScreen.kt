package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.model.CurriculumCatalog
import com.example.model.DifficultyLevel
import com.example.model.EducationBoard
import com.example.model.PucStream
import com.example.model.QuestionType
import com.example.ui.components.BadgePill
import com.example.ui.components.SolidColorBanner
import com.example.ui.components.StatusBanner
import com.example.ui.components.contrastInk
import com.example.ui.theme.LocalStudyColors
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.viewmodel.PracticeViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RandomQuizScreen(
    profile: UserProfileEntity?,
    viewModel: PracticeViewModel,
) {
    val state by viewModel.quizState.collectAsStateWithLifecycle()
    val history by viewModel.quizHistory.collectAsStateWithLifecycle()
    val studyColors = LocalStudyColors.current

    LaunchedEffect(profile?.uid) {
        if (profile != null && !state.active && state.summary == null) {
            val b = EducationBoard.fromString(profile.board)
            val l = AcademicLevel.fromString(profile.academicLevel)
            val subjs = profile.subjectsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val subj = subjs.firstOrNull() ?: "Mathematics"
            val chap = CurriculumCatalog.chaptersFor(b, l, subj).firstOrNull()?.title ?: "Chapter 1"
            viewModel.configureQuiz(board = b, level = l, subject = subj, chapter = chap)
        }
    }

    val summary = state.summary
    if (summary != null) {
        val isGoodScore = summary.accuracyPercent >= 70
        val summaryBannerBg = if (isGoodScore) Color(0xFF065F46) else Color(0xFF3730A3)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SolidColorBanner(
                    backgroundColor = summaryBannerBg,
                    contentColor = Color.White,
                ) {
                    Text(
                        text = if (summary.mode == "BOSS_BATTLE") "BOSS BATTLE COMPLETE" else "ASSESSMENT COMPLETE",
                        style = MonoLabelStyle,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${summary.correctCount} / ${summary.totalAnswered} Correct",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${summary.accuracyPercent}% Accuracy · ${summary.subject} · ${summary.chapter}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "+${summary.xpEarned} XP EARNED",
                            style = MonoLabelStyle,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            if (summary.weakTopics.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "WEAK TOPICS & RETRY GUIDANCE",
                            style = MonoLabelStyle,
                            color = studyColors.weak,
                        )
                        summary.weakTopics.forEach { topic ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(studyColors.weakContainer, RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(studyColors.weak),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Revise $topic and retry a focused quiz or Lock In drill.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                }
            }

            if (summary.mistakes.isNotEmpty()) {
                item {
                    Column {
                        HorizontalDivider(color = studyColors.hairlineBorder)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "ANSWER KEY & EXPLANATIONS (${summary.mistakes.size})",
                            style = MonoLabelStyle,
                            color = studyColors.subtleText,
                        )
                    }
                }
                items(summary.mistakes) { m ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(m.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text("Your answer: ${m.userAnswer}", style = MaterialTheme.typography.bodySmall, color = studyColors.weak)
                        Text("Correct answer: ${m.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = studyColors.mastery, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(m.explanation, style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = studyColors.hairlineBorder)
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.dismissQuizSummary() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text("Back to Quiz Setup", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        return
    }

    if (state.active) {
        val currentQ = state.questions.getOrNull(state.currentIndex)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Exam Header Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isBossBattle) "BOSS BATTLE · Q${state.currentIndex + 1} OF 10" else "QUESTION ${state.currentIndex + 1}",
                                style = MonoLabelStyle,
                                color = if (state.isBossBattle) studyColors.weak else studyColors.sky,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${state.currentDifficulty.displayName} · Score ${state.correctCount}/${state.answeredCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = studyColors.subtleText,
                            )
                        }
                        if (state.isBossBattle) {
                            Surface(
                                color = studyColors.xpAmberContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = studyColors.xpAmber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    val m = state.bossTimerSeconds / 60
                                    val s = state.bossTimerSeconds % 60
                                    Text("%02d:%02d".format(m, s), style = MonoLabelStyle, color = studyColors.xpAmber)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Button(
                            onClick = { viewModel.finishQuizSession() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.height(48.dp).testTag("quiz_end_button"),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "End Quiz", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("End")
                        }
                    }

                    if (state.isBossBattle && state.questions.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { (state.currentIndex + 1).toFloat() / state.questions.size.toFloat() },
                            color = studyColors.weak,
                            trackColor = studyColors.weakContainer,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                        )
                    } else {
                        HorizontalDivider(color = studyColors.hairlineBorder)
                    }
                }
            }

            if (state.error != null) {
                item { StatusBanner(state.error.orEmpty(), isError = true) }
            }

            if (state.isLoading && currentQ == null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = studyColors.sky)
                        Spacer(Modifier.width(12.dp))
                        Text("Preparing curriculum-aligned question...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (currentQ != null) {
                // Question Prompt directly on paper canvas
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BadgePill(currentQ.type.displayName, studyColors.skyContainer, studyColors.sky)
                            BadgePill(currentQ.topic, studyColors.cardElevated, studyColors.subtleText)
                        }
                        Text(
                            text = currentQ.prompt,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (currentQ.options.isNotEmpty()) {
                    val letters = listOf("A", "B", "C", "D", "E", "F")
                    itemsIndexed(currentQ.options) { idx, opt ->
                        val eval = state.currentEvaluation
                        val isChosen = state.userAnswerDraft.equals(opt, ignoreCase = true)
                        val isRightOpt = eval != null && opt.equals(currentQ.correctAnswer, ignoreCase = true)
                        val bgCol = when {
                            isRightOpt -> studyColors.masteryContainer
                            eval != null && isChosen && !eval.isCorrect -> studyColors.weakContainer
                            isChosen -> studyColors.skyContainer
                            else -> studyColors.cardSurface
                        }
                        val borderCol = when {
                            isRightOpt -> studyColors.mastery
                            eval != null && isChosen && !eval.isCorrect -> studyColors.weak
                            isChosen -> studyColors.sky
                            else -> studyColors.hairlineBorder
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = eval == null && !state.isLoading) {
                                    viewModel.submitAnswer(opt)
                                },
                            color = bgCol,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, borderCol),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(borderCol.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = letters.getOrElse(idx) { "${idx + 1}" },
                                        style = MonoLabelStyle,
                                        color = if (isRightOpt) studyColors.mastery else MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(opt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                if (isRightOpt) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct option", tint = studyColors.mastery)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        OutlinedTextField(
                            value = state.userAnswerDraft,
                            onValueChange = { viewModel.updateAnswerDraft(it) },
                            label = { Text("Write your answer") },
                            minLines = if (currentQ.type == QuestionType.LONG_ANSWER) 4 else 2,
                            enabled = state.currentEvaluation == null,
                            modifier = Modifier.fillMaxWidth().testTag("quiz_answer_input"),
                        )
                    }
                }

                if (state.currentEvaluation == null) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.revealIdk() },
                                enabled = !state.isLoading,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("quiz_idk_button"),
                            ) {
                                Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("IDK (Reveal)")
                            }
                            if (currentQ.options.isEmpty()) {
                                Button(
                                    onClick = { viewModel.submitAnswer() },
                                    enabled = !state.isLoading && state.userAnswerDraft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = studyColors.sky),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("quiz_submit_button"),
                                ) {
                                    Text(if (state.isLoading) "Checking..." else "Check Answer")
                                }
                            }
                        }
                    }
                } else {
                    val eval = state.currentEvaluation!!
                    item {
                        val accent = if (eval.isCorrect) studyColors.mastery else studyColors.weak
                        val container = if (eval.isCorrect) studyColors.masteryContainer else studyColors.weakContainer
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(container)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (eval.isCorrect) "CORRECT · ${eval.scorePercent}%" else "NEEDS REVIEW · ${eval.scorePercent}%",
                                style = MonoLabelStyle,
                                color = accent,
                            )
                            Text(eval.feedback, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Answer: ${eval.correctAnswer}", style = MaterialTheme.typography.bodySmall, color = studyColors.mastery, fontWeight = FontWeight.SemiBold)
                            Text(eval.explanation, style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = { viewModel.nextQuestionOrFetchMore() },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = accent.contrastInk()),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("quiz_next_button"),
                            ) {
                                Text(
                                    if (state.isBossBattle && state.currentIndex == state.questions.lastIndex) "Finish Boss Battle"
                                    else "Next Question",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Open-air Assessment Configuration Sheet + Tabular History
    val userStream = PucStream.fromString(profile?.stream)
    val subjects = profile?.subjectsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
        ?: CurriculumCatalog.availableSubjects(state.level, userStream)
    val chapters = CurriculumCatalog.chaptersFor(state.board, state.level, state.subject)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.error != null) {
            item { StatusBanner(state.error.orEmpty(), isError = true) }
        }

        item {
            Column {
                Text("PRACTICE EXAM SHEET", style = MonoLabelStyle, color = studyColors.sky)
                Spacer(Modifier.height(4.dp))
                Text("Random Questions", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Progressive difficulty with zero session repeats and instant AI grading.",
                    style = MaterialTheme.typography.bodySmall,
                    color = studyColors.subtleText,
                )
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("01  BOARD & LEVEL", style = MonoLabelStyle, color = studyColors.sky)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    EducationBoard.entries.forEach { b ->
                        FilterChip(
                            selected = state.board == b,
                            onClick = { viewModel.configureQuiz(board = b) },
                            label = { Text(b.shortName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.skyContainer,
                                selectedLabelColor = studyColors.sky,
                            ),
                        )
                    }
                    AcademicLevel.entries.forEach { l ->
                        FilterChip(
                            selected = state.level == l,
                            onClick = { viewModel.configureQuiz(level = l) },
                            label = { Text(l.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.indigoContainer,
                                selectedLabelColor = studyColors.indigo,
                            ),
                        )
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("02  SUBJECT & CHAPTER", style = MonoLabelStyle, color = studyColors.mastery)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    subjects.forEach { s ->
                        FilterChip(
                            selected = state.subject == s,
                            onClick = {
                                val firstChap = CurriculumCatalog.chaptersFor(state.board, state.level, s).firstOrNull()?.title ?: "Chapter 1"
                                viewModel.configureQuiz(subject = s, chapter = firstChap)
                            },
                            label = { Text(s) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.masteryContainer,
                                selectedLabelColor = studyColors.mastery,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    chapters.forEach { c ->
                        FilterChip(
                            selected = state.chapter == c.title,
                            onClick = { viewModel.configureQuiz(chapter = c.title) },
                            label = { Text(c.title) },
                        )
                    }
                }
            }
        }

        item { HorizontalDivider(color = studyColors.hairlineBorder) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("03  DIFFICULTY & QUESTION FORMATS", style = MonoLabelStyle, color = studyColors.xpAmber)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DifficultyLevel.entries.forEach { d ->
                        FilterChip(
                            selected = state.currentDifficulty == d,
                            onClick = { viewModel.configureQuiz(difficulty = d) },
                            label = { Text(d.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.xpAmberContainer,
                                selectedLabelColor = studyColors.xpAmber,
                            ),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    QuestionType.entries.forEach { qt ->
                        FilterChip(
                            selected = state.selectedTypes.contains(qt),
                            onClick = { viewModel.configureQuiz(toggleType = qt) },
                            label = { Text(qt.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = studyColors.violetContainer,
                                selectedLabelColor = studyColors.violet,
                            ),
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.startRandomQuiz() },
                colors = ButtonDefaults.buttonColors(containerColor = studyColors.sky, contentColor = studyColors.sky.contrastInk()),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_random_quiz_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Start Random Questions", fontWeight = FontWeight.SemiBold)
            }
        }

        if (history.isNotEmpty()) {
            item {
                Column {
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = studyColors.hairlineBorder)
                    Spacer(Modifier.height(14.dp))
                    Text("RECENT QUIZ HISTORY", style = MonoLabelStyle, color = studyColors.subtleText)
                }
            }
            items(history.take(10)) { item ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.subject} · ${item.chapter}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                            Text("${item.mode} · ${item.difficulty}", style = MaterialTheme.typography.bodySmall, color = studyColors.subtleText)
                        }
                        BadgePill(
                            text = "${item.score}/${item.totalQuestions} (${item.accuracyPercent}%)",
                            containerColor = if (item.accuracyPercent >= 70) studyColors.masteryContainer else studyColors.xpAmberContainer,
                            contentColor = if (item.accuracyPercent >= 70) studyColors.mastery else studyColors.xpAmber,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = studyColors.hairlineBorder)
                }
            }
        }
    }
}
