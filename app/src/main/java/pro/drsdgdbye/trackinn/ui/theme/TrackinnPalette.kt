package pro.drsdgdbye.trackinn.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.settings.model.ColorTheme

internal class TrackinnPalette(
    val label: Int,
    val deep: Color, val middle: Color, val vivid: Color,
    val accent: Color, val nightAccent: Color,
    val tint: Color, val nightTint: Color,
    val soft: Color, val pale: Color,
    val nightProtein: Color, val nightFat: Color, val nightCarbs: Color,
    val nightTertiary: Color = nightCarbs
) {
    val gradient = Brush.linearGradient(listOf(deep, middle, vivid))
}

private val pomegranate = TrackinnPalette(
    R.string.palette_pomegranate,
    Color(0xFF641017), Color(0xFFA23042), Color(0xFFE02639),
    Color(0xFFC51D2D), Color(0xFFFF909C),
    Color(0xFFFFE9EC), Color(0xFF501D25),
    Color(0xFFF97887), Color(0xFFF59CA9),
    Color(0xFFB63B53), Color(0xFFFF6478), Color(0xFFFFC5CD), Color(0xFFFFB0B9)
)
private val basil = TrackinnPalette(
    R.string.palette_basil,
    Color(0xFF123B32), Color(0xFF235D47), Color(0xFF32805B),
    Color(0xFF246947), Color(0xFF92D9AB),
    Color(0xFFE3F3E9), Color(0xFF183D30),
    Color(0xFF65AD83), Color(0xFF92D9AB),
    Color(0xFF398762), Color(0xFF6AC792), Color(0xFFB9EBD0)
)
private val lavender = TrackinnPalette(
    R.string.palette_lavender,
    Color(0xFF38245C), Color(0xFF61438F), Color(0xFF8060BB),
    Color(0xFF6946A6), Color(0xFFCFB6FF),
    Color(0xFFF0E9FC), Color(0xFF3B2A55),
    Color(0xFFA489DB), Color(0xFFCFB6FF),
    Color(0xFF8865BF), Color(0xFFB498F0), Color(0xFFE3D4FF)
)
private val mocha = TrackinnPalette(
    R.string.palette_mocha,
    Color(0xFF432820), Color(0xFF744635), Color(0xFFA36040),
    Color(0xFF8A4D31), Color(0xFFF2BB98),
    Color(0xFFF9EDE5), Color(0xFF492F23),
    Color(0xFFCA8B67), Color(0xFFF2BB98),
    Color(0xFFAE7050), Color(0xFFE59B70), Color(0xFFFFD8BF)
)

internal val ColorTheme.palette: TrackinnPalette
    get() = when (this) {
        ColorTheme.POMEGRANATE -> pomegranate
        ColorTheme.BASIL -> basil
        ColorTheme.LAVENDER -> lavender
        ColorTheme.MOCHA -> mocha
    }

internal val LocalPalette = staticCompositionLocalOf { pomegranate }
