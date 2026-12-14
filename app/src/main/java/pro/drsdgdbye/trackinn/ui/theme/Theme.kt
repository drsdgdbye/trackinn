package pro.drsdgdbye.trackinn.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val Brand = Color(0xFFE02639)
internal val Burgundy = Color(0xFF641017)
internal val BrandLight = Color(0xFFA23042)
internal val ColorScheme.success: Color
    get() = if (onSurface == Color.White) Color(0xFF81C784) else Color(0xFF267438)
internal val ColorScheme.warning: Color
    get() = if (onSurface == Color.White) Color(0xFFFFB74D) else Color(0xFF995000)
internal val ColorScheme.proteinColor: Color
    get() = if (onSurface == Color.White) Color(0xFFB63B53) else Burgundy
internal val ColorScheme.fatColor: Color
    get() = if (onSurface == Color.White) Color(0xFFFF6478) else Brand
internal val ColorScheme.carbsColor: Color
    get() = if (onSurface == Color.White) Color(0xFFFFC5CD) else Color(0xFFF59CA9)
internal val ColorScheme.calorieScale: List<Color>
    get() = listOf(outlineVariant, carbsColor, fatColor, proteinColor)
internal val ColorScheme.practiceScale: List<Color>
    get() = listOf(outlineVariant, Color(0xFFFFC5CD), Color(0xFFF97887), Brand, Burgundy)

private val typography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)
)

private fun palette(dark: Boolean): ColorScheme {
    val surface = if (dark) Color(0xFF161616) else Color.White
    val card = if (dark) Color(0xFF252525) else Color(0xFFF5F5F5)
    val ink = if (dark) Color.White else Color(0xFF212121)
    val muted = if (dark) Color(0xFFCCCCCC) else Color(0xFF616161)
    val accent = if (dark) Color(0xFFFF909C) else Color(0xFFC51D2D)
    val tint = if (dark) Color(0xFF501D25) else Color(0xFFFFE9EC)
    val onAccent = if (dark) Burgundy else Color.White
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        background = surface, surface = surface, onSurface = ink, onBackground = ink,
        surfaceContainerLowest = surface, surfaceContainerLow = card, surfaceContainer = card,
        surfaceContainerHigh = card, surfaceContainerHighest = card, surfaceVariant = card,
        onSurfaceVariant = muted, outline = muted, surfaceTint = Color.Transparent,
        outlineVariant = if (dark) Color(0xFF424242) else Color(0xFFE0E0E0),
        primary = accent, onPrimary = onAccent, secondary = accent, onSecondary = onAccent,
        primaryContainer = tint, secondaryContainer = tint, onPrimaryContainer = accent,
        onSecondaryContainer = accent, tertiary = if (dark) Color(0xFFFFB0B9) else BrandLight,
        tertiaryContainer = tint, onTertiaryContainer = accent
    )
}

private val light = palette(false)
private val dark = palette(true)

@Composable
fun TrackinnTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) dark else light, typography = typography, shapes = shapes, content = content)
}
