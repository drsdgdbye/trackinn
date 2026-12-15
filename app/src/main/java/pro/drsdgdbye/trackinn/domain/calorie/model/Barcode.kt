package pro.drsdgdbye.trackinn.domain.calorie.model

internal fun normalizeBarcode(input: String): String? {
    val code = input.trim()
    if (code.length !in listOf(8, 12, 13) || code.any { it !in '0'..'9' }) return null
    val sum = code.reversed().mapIndexed { index, digit -> (digit - '0') * if (index % 2 == 0) 1 else 3 }.sum()
    if (sum % 10 != 0) return null
    return if (code.length == 12) "0$code" else code
}
