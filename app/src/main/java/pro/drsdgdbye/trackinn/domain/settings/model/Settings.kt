package pro.drsdgdbye.trackinn.domain.settings.model

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class ColorSettingKey {
    COMPLETED_TASK_COLOR,
    DEADLINE_SAFE_COLOR,
    DEADLINE_WARNING_COLOR,
    DEADLINE_DANGER_COLOR,
    PROGRESS_BAR_COLOR,
    APPROACHING_GOAL_COLOR,
    EXCEEDING_GOAL_COLOR
}

data class AppSettings(
    val caloriesDailyGoal: Int = 2000,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: String? = null,
    val moduleTodo: Boolean = true,
    val moduleCalories: Boolean = true,
    val moduleMeditation: Boolean = true,
    val weightTarget: Float = 0f,
    val weightWeighInDay: Int = java.util.Calendar.SUNDAY,
    val moduleWeight: Boolean = true,
    val completedTaskColor: String = "#9E9E9E",
    val deadlineSafeColor: String? = null,
    val deadlineWarningColor: String = "#FFC107",
    val deadlineDangerColor: String = "#F44336",
    val progressBarColor: String = "#4CAF50",
    val approachingGoalColor: String = "#FF9800",
    val exceedingGoalColor: String = "#F44336"
)
