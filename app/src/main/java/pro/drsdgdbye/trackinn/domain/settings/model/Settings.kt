package pro.drsdgdbye.trackinn.domain.settings.model

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class ColorTheme { POMEGRANATE, BASIL, LAVENDER, MOCHA }

data class AppSettings(
    val caloriesDailyGoal: Int = 2000,
    val macroGoal: MacroGoal = MacroGoal(),
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val colorTheme: ColorTheme = ColorTheme.POMEGRANATE,
    val language: String? = null,
    val moduleTodo: Boolean = true,
    val moduleCalories: Boolean = true,
    val moduleMeditation: Boolean = true,
    val weightTarget: Float = 0f,
    val waistEnabled: Boolean = false,
    val waistTarget: Float = 0f,
    val weightWeighInDay: Int = java.util.Calendar.SUNDAY,
    val moduleWeight: Boolean = true,
)
