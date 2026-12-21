package pro.drsdgdbye.trackinn.domain.settings.model

data class MacroGoal(val enabled: Boolean = false, val protein: Int = 30, val fat: Int = 30, val carbs: Int = 40) {
    val percentages get() = listOf(protein, fat, carbs)

    init {
        require(percentages.all { it in 0..100 } && percentages.sum() == 100)
    }

    fun grams(calories: Int) = percentages.zip(macroEnergyFactors) { percent, factor ->
        calories * (percent / 100.0) / factor
    }
}

internal val macroEnergyFactors = listOf(4, 9, 4)
