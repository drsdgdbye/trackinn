package pro.drsdgdbye.trackinn.domain.settings.model

enum class ThemeMode { LIGHT, DARK, SYSTEM }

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
)
