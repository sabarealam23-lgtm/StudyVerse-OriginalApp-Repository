package com.example.core.model

import androidx.compose.ui.graphics.vector.ImageVector

enum class ThemePreference(val label: String) {
    DARK("Dark Navy"),
    LIGHT("Light Mode"),
    SYSTEM("System")
}

sealed interface ServiceStatus {
    data object Connected : ServiceStatus
    data class PendingConfiguration(
        val serviceName: String,
        val summary: String
    ) : ServiceStatus
}

enum class StudyCategoryGroup(val label: String) {
    ALL("All"),
    SCHOOL_BOARDS("School & Boards"),
    COMPETITIVE_EXAMS("Competitive Exams"),
    CORE_SKILLS("Core Skills")
}

data class StudyCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val group: StudyCategoryGroup,
    val icon: ImageVector,
    val syllabusTopics: List<String>,
    val isCompetitiveShortcut: Boolean = false
)

data class StudyGoalConfig(
    val targetMinutesPerDay: Int = 45,
    val completedMinutesToday: Int = 0,
    val activeFocusCategoryId: String? = null
)

data class BackendIntegrationItem(
    val id: String,
    val name: String,
    val purpose: String,
    val status: ServiceStatus
)

data class StudyLessonItem(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val durationMinutes: Int = 15
)

data class StudyMockTestItem(
    val id: String = "",
    val title: String = "",
    val questionCount: Int = 20,
    val durationMinutes: Int = 20,
    val difficulty: String = "Standard"
)

data class CategoryCurriculumContent(
    val categoryId: String = "",
    val title: String = "",
    val lessons: List<StudyLessonItem> = emptyList(),
    val mockTests: List<StudyMockTestItem> = emptyList(),
    val isFromFirestore: Boolean = true
)

