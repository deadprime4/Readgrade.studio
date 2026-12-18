package com.example.model

enum class ThemeMode(val label: String) {
    DARK("Dark Mode"),
    LIGHT("Light Mode"),
    SYSTEM("System Default");

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DARK
    }
}

enum class EducationBoard(val displayName: String, val shortName: String) {
    KARNATAKA("Karnataka State Board", "Karnataka"),
    CBSE("CBSE", "CBSE"),
    NCERT("NCERT", "NCERT");

    companion object {
        fun fromString(value: String?): EducationBoard =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: KARNATAKA
    }
}

enum class AcademicLevel(val displayName: String, val isPuc: Boolean) {
    CLASS_10("Class 10", false),
    FIRST_PUC("1st PUC (Class 11)", true),
    SECOND_PUC("2nd PUC (Class 12)", true);

    companion object {
        fun fromString(value: String?): AcademicLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CLASS_10
    }
}

enum class PucStream(val displayName: String) {
    NONE("General (Class 10)"),
    SCIENCE("Science"),
    COMMERCE("Commerce"),
    ARTS("Arts");

    companion object {
        fun fromString(value: String?): PucStream =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SCIENCE
    }
}

enum class QuestionType(val displayName: String) {
    MCQ("MCQ"),
    FILL_BLANK("Fill in the Blanks"),
    TRUE_FALSE("True / False"),
    ONE_WORD("One-Word"),
    SHORT_ANSWER("Short Answer"),
    LONG_ANSWER("Long Answer");

    companion object {
        fun fromString(value: String?): QuestionType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MCQ
    }
}

enum class DifficultyLevel(val displayName: String, val xpMultiplier: Int) {
    EASY("Easy", 1),
    MEDIUM("Medium", 2),
    HARD("Hard", 3),
    EXAM("Board Exam", 4);

    fun nextHarder(): DifficultyLevel = when (this) {
        EASY -> MEDIUM
        MEDIUM -> HARD
        HARD -> EXAM
        EXAM -> EXAM
    }

    companion object {
        fun fromString(value: String?): DifficultyLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EASY
    }
}

enum class NoteType(val displayName: String) {
    MANUAL("My Note"),
    AI_CHAPTER("AI Chapter Notes"),
    AI_REVISION("Short Revision"),
    AI_DETAILED("Detailed Explanation"),
    AI_QUESTIONS("Important Questions"),
    AI_SIMPLIFIED("Simplified Summary"),
    OCR_CAPTURE("OCR Scan");

    companion object {
        fun fromString(value: String?): NoteType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MANUAL
    }
}

enum class CognitiveExerciseType(val title: String, val subtitle: String, val xpReward: Int) {
    MEMORY("Memory Matrix", "Recall highlighted grid cells after a brief flash", 45),
    FOCUS("Stroop Focus", "Select the ink color, ignoring the printed word", 40),
    LOGIC("Logic Sequences", "Deduce the next number or symbolic rule", 50),
    PROCESSING_SPEED("Speed Sprint", "Solve rapid mental arithmetic under pressure", 45),
    PATTERN("Pattern Recognition", "Spot the next visual shape & symmetry step", 50);
}

data class OpenRouterModelOption(
    val id: String,
    val displayName: String,
    val supportsVision: Boolean,
    val note: String,
)

object OpenRouterCatalog {
    val models = listOf(
        OpenRouterModelOption(
            id = "openai/gpt-4o-mini",
            displayName = "GPT-4o Mini",
            supportsVision = true,
            note = "Fast, multimodal (text + images)"
        ),
        OpenRouterModelOption(
            id = "google/gemini-2.0-flash-001",
            displayName = "Gemini 2.0 Flash (OpenRouter)",
            supportsVision = true,
            note = "Multimodal textbook & diagram analysis"
        ),
        OpenRouterModelOption(
            id = "anthropic/claude-3.5-sonnet",
            displayName = "Claude 3.5 Sonnet",
            supportsVision = true,
            note = "Deep step-by-step STEM reasoning + vision"
        ),
        OpenRouterModelOption(
            id = "meta-llama/llama-3.3-70b-instruct",
            displayName = "Llama 3.3 70B Instruct",
            supportsVision = false,
            note = "Text-only strong academic tutor"
        ),
        OpenRouterModelOption(
            id = "deepseek/deepseek-chat",
            displayName = "DeepSeek Chat",
            supportsVision = false,
            note = "Text-only math & coding reasoning"
        ),
        OpenRouterModelOption(
            id = "qwen/qwen-2.5-vl-72b-instruct",
            displayName = "Qwen 2.5 VL 72B",
            supportsVision = true,
            note = "Multimodal OCR & math vision"
        ),
    )

    const val DEFAULT_TEXT_MODEL = "openai/gpt-4o-mini"
    const val DEFAULT_VISION_MODEL = "openai/gpt-4o-mini"

    fun supportsVision(modelId: String): Boolean {
        val known = models.firstOrNull { it.id == modelId }
        if (known != null) return known.supportsVision
        val lower = modelId.lowercase()
        return lower.contains("4o") || lower.contains("claude-3") || lower.contains("gemini") ||
            lower.contains("vl") || lower.contains("vision")
    }
}

data class QuizQuestion(
    val id: String,
    val type: QuestionType,
    val difficulty: DifficultyLevel,
    val topic: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val correctAnswer: String,
    val explanation: String,
)

data class AnswerEvaluation(
    val isCorrect: Boolean,
    val scorePercent: Int,
    val feedback: String,
    val correctAnswer: String,
    val explanation: String,
    val weakTopic: String?,
)

data class QuizMistakeItem(
    val question: String,
    val userAnswer: String,
    val correctAnswer: String,
    val explanation: String,
    val topic: String,
)

data class QuizResultSummary(
    val mode: String,
    val subject: String,
    val chapter: String,
    val totalAnswered: Int,
    val correctCount: Int,
    val accuracyPercent: Int,
    val xpEarned: Int,
    val weakTopics: List<String>,
    val mistakes: List<QuizMistakeItem>,
)

data class AnimatedVisualStep(
    val stepIndex: Int,
    val title: String,
    val explanation: String,
    val formulaOrHighlight: String = "",
    val nodes: List<VisualNode> = emptyList(),
    val edges: List<VisualEdge> = emptyList(),
    val plotPoints: List<Pair<Float, Float>> = emptyList(),
    val timelineEvents: List<Pair<String, String>> = emptyList(),
    val vectors: List<ForceVector> = emptyList(),
)

data class VisualNode(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val highlighted: Boolean = false,
)

data class VisualEdge(
    val fromId: String,
    val toId: String,
    val label: String = "",
)

data class ForceVector(
    val label: String,
    val angleDegrees: Float,
    val magnitudeFraction: Float,
    val colorRole: String = "primary",
)

data class AnimatedLessonSpec(
    val topic: String,
    val diagramType: String, // flowchart, timeline, graph, physics_vector, math_step
    val difficulty: String,
    val summary: String,
    val steps: List<AnimatedVisualStep>,
)

data class YouTubeVideoItem(
    val id: String,
    val kind: String, // "video", "channel", "playlist"
    val title: String,
    val channelTitle: String,
    val description: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val url: String,
)

data class BadgeItem(
    val id: String,
    val title: String,
    val description: String,
    val xpThreshold: Int,
    val unlocked: Boolean,
)

data class DailyChallenge(
    val id: String,
    val title: String,
    val targetCount: Int,
    val currentCount: Int,
    val xpReward: Int,
    val completed: Boolean,
)
