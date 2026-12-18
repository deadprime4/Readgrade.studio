package com.example.data.remote

import com.example.data.local.PreferencesManager
import com.example.model.AcademicLevel
import com.example.model.AnimatedLessonSpec
import com.example.model.AnimatedVisualStep
import com.example.model.AnswerEvaluation
import com.example.model.DifficultyLevel
import com.example.model.EducationBoard
import com.example.model.ForceVector
import com.example.model.NoteType
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.example.model.TextbookQuestion
import com.example.model.VisualEdge
import com.example.model.VisualNode
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class OpenRouterService(
    private val client: OpenRouterClient,
    private val preferencesManager: PreferencesManager,
) {
    private suspend fun textModel(): String = preferencesManager.settingsFlow.first().textModelId
    private suspend fun visionModel(): String = preferencesManager.settingsFlow.first().visionModelId

    suspend fun tutorChat(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
        history: List<ChatPromptMessage>,
        userPrompt: String,
        textbookContext: String,
        imageDataUrls: List<String> = emptyList(),
    ): Result<Pair<String, String>> {
        val model = if (imageDataUrls.isNotEmpty()) visionModel() else textModel()
        val sys = buildString {
            append("You are StudySprint's rigorous academic tutor for ${board.displayName}, ${level.displayName}, Subject: $subject. ")
            append("Solve mathematics step-by-step, explain science and languages clearly, give concrete examples, and recommend what to revise next. ")
            append("Support Kannada, Sanskrit, Hindi, and English Unicode accurately. ")
            append("Never claim AI answers are officially board-verified unless quoting user-provided textbook material.")
            if (textbookContext.isNotBlank()) {
                append("\n\nReference uploaded textbook/notes context:\n${textbookContext.take(6000)}")
            }
        }
        val messages = buildList {
            add(ChatPromptMessage("system", sys))
            addAll(history.takeLast(10))
            add(ChatPromptMessage("user", userPrompt, imageDataUrls))
        }
        return client.chatCompletion(
            messages = messages,
            modelOverride = model,
            requiresVision = imageDataUrls.isNotEmpty(),
            temperature = 0.35,
            maxTokens = 2200,
        )
    }

    suspend fun generateQuizQuestions(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
        chapter: String,
        difficulty: DifficultyLevel,
        questionTypes: List<QuestionType>,
        count: Int,
        sourceContext: String,
        previousPrompts: List<String>,
    ): Result<List<QuizQuestion>> {
        val typesStr = questionTypes.joinToString(", ") { it.name }
        val avoidStr = if (previousPrompts.isEmpty()) "None" else previousPrompts.takeLast(20).joinToString(" | ")
        val sys = """
            You are an academic assessment engine for ${board.displayName} ${level.displayName}.
            Generate $count unique, accurate questions for Subject: "$subject", Chapter: "$chapter", Difficulty: "${difficulty.displayName}".
            Allowed Question Types (use enum names): $typesStr.
            Avoid repeating any of these previously asked questions: $avoidStr.
            ${if (sourceContext.isNotBlank()) "Base questions strictly on this uploaded material:\n${sourceContext.take(5000)}" else ""}
            Return ONLY valid JSON with a top-level array under key "questions":
            {
              "questions": [
                {
                  "type": "MCQ | FILL_BLANK | TRUE_FALSE | ONE_WORD | SHORT_ANSWER | LONG_ANSWER",
                  "topic": "specific sub-topic name",
                  "prompt": "question text",
                  "options": ["A", "B", "C", "D"],
                  "correctAnswer": "exact answer or model answer",
                  "explanation": "clear educational explanation"
                }
              ]
            }
            For TRUE_FALSE use options ["True", "False"]. For non-MCQ/non-TRUE_FALSE types use empty options [].
        """.trimIndent()

        val result = client.chatCompletion(
            messages = listOf(
                ChatPromptMessage("system", sys),
                ChatPromptMessage("user", "Generate $count ${difficulty.displayName} questions now.")
            ),
            modelOverride = textModel(),
            temperature = 0.5,
            maxTokens = 2800,
        )
        return result.mapCatching { (raw, _) ->
            parseQuestionsJson(raw, difficulty)
        }
    }

    suspend fun evaluateStudentAnswer(
        question: QuizQuestion,
        studentAnswer: String,
    ): Result<AnswerEvaluation> {
        val sys = """
            Evaluate the student's answer fairly and accurately.
            Return ONLY valid JSON:
            {
              "isCorrect": true/false,
              "scorePercent": 0..100,
              "feedback": "specific constructive correction",
              "explanation": "concise solution explanation",
              "weakTopic": "short topic name if incorrect, else empty string"
            }
        """.trimIndent()
        val user = """
            Question (${question.type.displayName}): ${question.prompt}
            Expected Key/Answer: ${question.correctAnswer}
            Student Answer: $studentAnswer
        """.trimIndent()

        val result = client.chatCompletion(
            messages = listOf(ChatPromptMessage("system", sys), ChatPromptMessage("user", user)),
            modelOverride = textModel(),
            temperature = 0.1,
            maxTokens = 600,
        )
        return result.mapCatching { (raw, _) ->
            val obj = extractJsonObject(raw)
            val isCorrect = obj.optBoolean("isCorrect", false)
            AnswerEvaluation(
                isCorrect = isCorrect,
                scorePercent = obj.optInt("scorePercent", if (isCorrect) 100 else 0),
                feedback = obj.optString("feedback", "Evaluated against expected key."),
                correctAnswer = question.correctAnswer,
                explanation = obj.optString("explanation", question.explanation),
                weakTopic = obj.optString("weakTopic").takeIf { !isCorrect && it.isNotBlank() }
                    ?: if (!isCorrect) question.topic else null,
            )
        }
    }

    suspend fun generateAnimatedLesson(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
        topic: String,
        diagramType: String,
        difficulty: String,
    ): Result<AnimatedLessonSpec> {
        val sys = """
            Create a step-by-step interactive visual explanation for ${board.displayName} ${level.displayName} ($subject) on topic "$topic".
            Diagram type: "$diagramType" (one of: flowchart, timeline, graph, physics_vector, math_step).
            Difficulty level: "$difficulty".
            Return ONLY valid JSON:
            {
              "topic": "$topic",
              "diagramType": "$diagramType",
              "difficulty": "$difficulty",
              "summary": "2-sentence overview",
              "steps": [
                {
                  "stepIndex": 1,
                  "title": "Step title",
                  "explanation": "Clear explanation",
                  "formulaOrHighlight": "key formula or law",
                  "nodes": [{"id": "n1", "label": "Node", "xFraction": 0.25, "yFraction": 0.3, "highlighted": true}],
                  "edges": [{"fromId": "n1", "toId": "n2", "label": "causes"}],
                  "plotPoints": [[0.0, 0.0], [0.25, 0.5], [0.5, 0.8], [1.0, 1.0]],
                  "timelineEvents": [["1905", "Event description"]],
                  "vectors": [{"label": "F1", "angleDegrees": 30, "magnitudeFraction": 0.7, "colorRole": "primary"}]
                }
              ]
            }
            Include 4 to 6 progressive steps. Keep coordinates strictly between 0.1 and 0.9.
        """.trimIndent()

        val result = client.chatCompletion(
            messages = listOf(
                ChatPromptMessage("system", sys),
                ChatPromptMessage("user", "Generate animated lesson specification for $topic ($diagramType).")
            ),
            modelOverride = textModel(),
            temperature = 0.3,
            maxTokens = 2600,
        )
        return result.mapCatching { (raw, _) ->
            parseAnimatedSpec(raw, topic, diagramType, difficulty)
        }
    }

    suspend fun extractMetadataAndVisionOcr(
        rawOcrText: String,
        imageDataUrl: String?,
    ): Result<Triple<String, String, String>> {
        val useVision = !imageDataUrl.isNullOrBlank()
        val model = if (useVision) visionModel() else textModel()
        val sys = """
            Analyze this textbook/note page. Identify:
            1) detectedSubject
            2) detectedChapter
            3) questionNumbering (comma-separated question numbers found, or "Conceptual Notes")
            4) cleanText (clean corrected Unicode transcription including Kannada/Sanskrit/Hindi/math if image is provided).
            Return ONLY JSON: {"detectedSubject":"...","detectedChapter":"...","questionNumbering":"...","cleanText":"..."}
        """.trimIndent()
        val prompt = ChatPromptMessage(
            role = "user",
            text = "OCR draft text:\n${rawOcrText.take(4000)}",
            imageDataUrls = listOfNotNull(imageDataUrl)
        )
        return client.chatCompletion(
            messages = listOf(ChatPromptMessage("system", sys), prompt),
            modelOverride = model,
            requiresVision = useVision,
            temperature = 0.15,
            maxTokens = 1800,
        ).mapCatching { (raw, _) ->
            val obj = extractJsonObject(raw)
            val subj = obj.optString("detectedSubject", "General").ifBlank { "General" }
            val chap = obj.optString("detectedChapter", "Uploaded Material").ifBlank { "Uploaded Material" }
            val qNums = obj.optString("questionNumbering", "Detected").ifBlank { "Detected" }
            val clean = obj.optString("cleanText")
            Triple(subj, chap, if (clean.isNotBlank()) "$qNums|||$clean" else qNums)
        }
    }

    suspend fun generateNoteContent(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
        chapter: String,
        noteType: NoteType,
        seedText: String,
    ): Result<String> {
        val instruction = when (noteType) {
            NoteType.AI_CHAPTER -> "Write well-structured, comprehensive chapter study notes with definitions, key formulas, and bullet takeaways."
            NoteType.AI_REVISION -> "Write a crisp 1-page quick revision sheet with high-yield points and mnemonics."
            NoteType.AI_DETAILED -> "Write an in-depth conceptual explanation with worked examples and common exam pitfalls."
            NoteType.AI_QUESTIONS -> "List the 8 most important board exam questions (1-mark, 2-mark, 3-mark, and 5-mark) with concise model answers."
            NoteType.AI_SIMPLIFIED -> "Explain this chapter in simple everyday language with analogies for quick understanding."
            else -> "Organize and polish these study notes clearly."
        }
        val sys = "You are an academic notes author for ${board.displayName} ${level.displayName} ($subject - $chapter). $instruction"
        val user = if (seedText.isNotBlank()) "Source notes/context:\n${seedText.take(4000)}" else "Generate for $subject: $chapter"
        return client.chatCompletion(
            messages = listOf(ChatPromptMessage("system", sys), ChatPromptMessage("user", user)),
            modelOverride = textModel(),
            temperature = 0.35,
            maxTokens = 2200,
        ).map { it.first }
    }

    suspend fun generateTextbookSolutionsFromContext(
        board: EducationBoard,
        level: AcademicLevel,
        subject: String,
        chapter: String,
        exerciseHeading: String,
        uploadedQuestionsText: String,
    ): Result<List<TextbookQuestion>> {
        val sys = """
            You are solving ONLY the questions present in the student's uploaded textbook exercise for ${board.displayName} ${level.displayName} ($subject - $chapter, Heading: $exerciseHeading).
            Preserve the EXACT original question numbering, language (Kannada, Sanskrit, Hindi, English), and structure.
            Never invent missing exercises.
            Return ONLY JSON:
            {
              "questions": [
                {"numberLabel": "1.", "questionText": "...", "answerText": "..."}
              ]
            }
        """.trimIndent()
        return client.chatCompletion(
            messages = listOf(
                ChatPromptMessage("system", sys),
                ChatPromptMessage("user", "Uploaded exercise text:\n${uploadedQuestionsText.take(5500)}")
            ),
            modelOverride = textModel(),
            temperature = 0.2,
            maxTokens = 2600,
        ).mapCatching { (raw, _) ->
            val obj = extractJsonObject(raw)
            val arr = obj.optJSONArray("questions") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val q = arr.getJSONObject(i)
                    add(
                        TextbookQuestion(
                            numberLabel = q.optString("numberLabel", "${i + 1}."),
                            questionText = q.optString("questionText"),
                            answerText = q.optString("answerText"),
                            isVerified = false,
                        )
                    )
                }
            }
        }
    }

    private fun parseQuestionsJson(raw: String, fallbackDifficulty: DifficultyLevel): List<QuizQuestion> {
        val obj = extractJsonObject(raw)
        val arr = obj.optJSONArray("questions") ?: throw IllegalStateException("No questions array returned by AI")
        val list = mutableListOf<QuizQuestion>()
        for (i in 0 until arr.length()) {
            val q = arr.getJSONObject(i)
            val type = QuestionType.fromString(q.optString("type"))
            val optsArr = q.optJSONArray("options")
            val opts = buildList {
                if (optsArr != null) {
                    for (j in 0 until optsArr.length()) add(optsArr.optString(j))
                }
            }.let {
                if (type == QuestionType.TRUE_FALSE && it.isEmpty()) listOf("True", "False") else it
            }
            list.add(
                QuizQuestion(
                    id = UUID.randomUUID().toString(),
                    type = type,
                    difficulty = fallbackDifficulty,
                    topic = q.optString("topic", "Core Concept").ifBlank { "Core Concept" },
                    prompt = q.optString("prompt"),
                    options = opts,
                    correctAnswer = q.optString("correctAnswer"),
                    explanation = q.optString("explanation"),
                )
            )
        }
        return list.filter { it.prompt.isNotBlank() }
    }

    private fun parseAnimatedSpec(
        raw: String,
        topic: String,
        diagramType: String,
        difficulty: String,
    ): AnimatedLessonSpec {
        val obj = extractJsonObject(raw)
        val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
        val steps = mutableListOf<AnimatedVisualStep>()
        for (i in 0 until stepsArr.length()) {
            val s = stepsArr.getJSONObject(i)
            val nodes = mutableListOf<VisualNode>()
            s.optJSONArray("nodes")?.let { nArr ->
                for (j in 0 until nArr.length()) {
                    val n = nArr.getJSONObject(j)
                    nodes.add(
                        VisualNode(
                            id = n.optString("id", "n$j"),
                            label = n.optString("label", "Step"),
                            xFraction = n.optDouble("xFraction", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                            yFraction = n.optDouble("yFraction", 0.5).toFloat().coerceIn(0.1f, 0.9f),
                            highlighted = n.optBoolean("highlighted", false),
                        )
                    )
                }
            }
            val edges = mutableListOf<VisualEdge>()
            s.optJSONArray("edges")?.let { eArr ->
                for (j in 0 until eArr.length()) {
                    val e = eArr.getJSONObject(j)
                    edges.add(VisualEdge(e.optString("fromId"), e.optString("toId"), e.optString("label")))
                }
            }
            val plotPoints = mutableListOf<Pair<Float, Float>>()
            s.optJSONArray("plotPoints")?.let { pArr ->
                for (j in 0 until pArr.length()) {
                    val pt = pArr.optJSONArray(j)
                    if (pt != null && pt.length() >= 2) {
                        plotPoints.add(pt.optDouble(0).toFloat() to pt.optDouble(1).toFloat())
                    }
                }
            }
            val timelineEvents = mutableListOf<Pair<String, String>>()
            s.optJSONArray("timelineEvents")?.let { tArr ->
                for (j in 0 until tArr.length()) {
                    val ev = tArr.optJSONArray(j)
                    if (ev != null && ev.length() >= 2) {
                        timelineEvents.add(ev.optString(0) to ev.optString(1))
                    }
                }
            }
            val vectors = mutableListOf<ForceVector>()
            s.optJSONArray("vectors")?.let { vArr ->
                for (j in 0 until vArr.length()) {
                    val v = vArr.getJSONObject(j)
                    vectors.add(
                        ForceVector(
                            label = v.optString("label", "F"),
                            angleDegrees = v.optDouble("angleDegrees", 0.0).toFloat(),
                            magnitudeFraction = v.optDouble("magnitudeFraction", 0.6).toFloat().coerceIn(0.15f, 0.95f),
                            colorRole = v.optString("colorRole", "primary"),
                        )
                    )
                }
            }
            steps.add(
                AnimatedVisualStep(
                    stepIndex = s.optInt("stepIndex", i + 1),
                    title = s.optString("title", "Step ${i + 1}"),
                    explanation = s.optString("explanation"),
                    formulaOrHighlight = s.optString("formulaOrHighlight"),
                    nodes = nodes,
                    edges = edges,
                    plotPoints = plotPoints,
                    timelineEvents = timelineEvents,
                    vectors = vectors,
                )
            )
        }
        return AnimatedLessonSpec(
            topic = obj.optString("topic", topic),
            diagramType = obj.optString("diagramType", diagramType),
            difficulty = obj.optString("difficulty", difficulty),
            summary = obj.optString("summary"),
            steps = steps,
        )
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val cleaned = raw
            .replace("```json", "")
            .replace("```", "")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val slice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        return JSONObject(slice)
    }
}
