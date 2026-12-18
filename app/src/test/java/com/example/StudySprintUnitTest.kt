package com.example

import com.example.model.AcademicLevel
import com.example.model.CurriculumCatalog
import com.example.model.DifficultyLevel
import com.example.model.EducationBoard
import com.example.model.OpenRouterCatalog
import com.example.model.PucStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudySprintUnitTest {

    @Test
    fun curriculumCatalog_class10AndPucSubjectsMatchRequirements() {
        val class10 = CurriculumCatalog.availableSubjects(AcademicLevel.CLASS_10, PucStream.NONE)
        assertTrue(class10.containsAll(listOf("Kannada", "English", "Hindi", "Sanskrit", "Mathematics", "Science", "Social Science")))

        val science = CurriculumCatalog.availableSubjects(AcademicLevel.FIRST_PUC, PucStream.SCIENCE)
        assertTrue(science.containsAll(listOf("Physics", "Chemistry", "Mathematics", "Biology", "Computer Science")))

        val commerce = CurriculumCatalog.availableSubjects(AcademicLevel.SECOND_PUC, PucStream.COMMERCE)
        assertTrue(commerce.containsAll(listOf("Accountancy", "Business Studies", "Economics", "Statistics")))

        val arts = CurriculumCatalog.availableSubjects(AcademicLevel.SECOND_PUC, PucStream.ARTS)
        assertTrue(arts.containsAll(listOf("History", "Political Science", "Economics", "Sociology", "Psychology")))
    }

    @Test
    fun sanskritTextbookHeadingsPreservedInUnicode() {
        val chapters = CurriculumCatalog.chaptersFor(
            EducationBoard.KARNATAKA,
            AcademicLevel.CLASS_10,
            "Sanskrit",
        )
        assertTrue(chapters.isNotEmpty())
        val headings = chapters.first().exercises.map { it.heading }
        assertTrue(headings.contains("अभ्यासः"))
        assertTrue(headings.contains("एकवाक्येन उत्तरं लिखत"))
        assertTrue(headings.contains("पूर्णवाक्येन उत्तरं लिखत"))
        assertTrue(headings.contains("रिक्तस्थानानि पूरयत"))
        assertTrue(headings.contains("सन्धिं कुरुत"))
    }

    @Test
    fun difficultyProgressionMovesUpAndCapsAtExam() {
        assertEquals(DifficultyLevel.MEDIUM, DifficultyLevel.EASY.nextHarder())
        assertEquals(DifficultyLevel.HARD, DifficultyLevel.MEDIUM.nextHarder())
        assertEquals(DifficultyLevel.EXAM, DifficultyLevel.HARD.nextHarder())
        assertEquals(DifficultyLevel.EXAM, DifficultyLevel.EXAM.nextHarder())
    }

    @Test
    fun openRouterVisionCapabilityDetectedAccurately() {
        assertTrue(OpenRouterCatalog.supportsVision("openai/gpt-4o-mini"))
        assertTrue(OpenRouterCatalog.supportsVision("google/gemini-2.0-flash-001"))
        assertFalse(OpenRouterCatalog.supportsVision("meta-llama/llama-3.3-70b-instruct"))
        assertFalse(OpenRouterCatalog.supportsVision("deepseek/deepseek-chat"))
    }
}
