package pro.drsdgdbye.trackinn.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import pro.drsdgdbye.trackinn.domain.settings.model.ColorTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val ColorScheme.danger: Color
    get() = with(ColorTheme.POMEGRANATE.palette) { if (onSurface == Color.White) nightAccent else accent }
internal val ColorScheme.success: Color
    get() = if (onSurface == Color.White) Color(0xFF81C784) else Color(0xFF267438)
internal val ColorScheme.warning: Color
    get() = if (onSurface == Color.White) Color(0xFFFFB74D) else Color(0xFF995000)
internal val ColorScheme.proteinColor: Color
    @Composable get() = with(LocalPalette.current) { if (onSurface == Color.White) nightProtein else deep }
internal val ColorScheme.fatColor: Color
    @Composable get() = with(LocalPalette.current) { if (onSurface == Color.White) nightFat else vivid }
internal val ColorScheme.carbsColor: Color
    @Composable get() = with(LocalPalette.current) { if (onSurface == Color.White) nightCarbs else pale }
internal val ColorScheme.calorieScale: List<Color>
    @Composable get() = listOf(outlineVariant, carbsColor, fatColor, proteinColor)
internal val ColorScheme.practiceScale: List<Color>
    @Composable get() = with(LocalPalette.current) { listOf(outlineVariant, nightCarbs, soft, vivid, deep) }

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

private fun TrackinnPalette.scheme(dark: Boolean): ColorScheme {
    val surface = if (dark) Color(0xFF161616) else Color.White
    val card = if (dark) Color(0xFF252525) else Color(0xFFF5F5F5)
    val ink = if (dark) Color.White else Color(0xFF212121)
    val muted = if (dark) Color(0xFFCCCCCC) else Color(0xFF616161)
    val accent = if (dark) nightAccent else this.accent
    val tint = if (dark) nightTint else this.tint
    val onAccent = if (dark) deep else Color.White
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        background = surface, surface = surface, onSurface = ink, onBackground = ink,
        surfaceContainerLowest = surface, surfaceContainerLow = card, surfaceContainer = card,
        surfaceContainerHigh = card, surfaceContainerHighest = card, surfaceVariant = card,
        onSurfaceVariant = muted, outline = muted, surfaceTint = Color.Transparent,
        outlineVariant = if (dark) Color(0xFF424242) else Color(0xFFE0E0E0),
        primary = accent, onPrimary = onAccent, secondary = accent, onSecondary = onAccent,
        primaryContainer = tint, secondaryContainer = tint, onPrimaryContainer = accent,
        onSecondaryContainer = accent, tertiary = if (dark) nightTertiary else middle,
        onTertiary = onAccent, inversePrimary = if (dark) this.accent else nightAccent,
        tertiaryContainer = tint, onTertiaryContainer = accent
    )
}

@Composable
fun TrackinnTheme(darkTheme: Boolean = isSystemInDarkTheme(), colorTheme: ColorTheme = ColorTheme.POMEGRANATE,
                  content: @Composable () -> Unit) {
    val scheme = remember(darkTheme, colorTheme) { colorTheme.palette.scheme(darkTheme) }
    CompositionLocalProvider(LocalPalette provides colorTheme.palette) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}
