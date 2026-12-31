@file:OptIn(ExperimentalTextApi::class)
package app.project.habitura.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.project.habitura.R

val Lagoon = Color(0xFF285640)
val Coral = Color(0xFFEFEBD8)
val Sunny = Color(0xFFD8B65B)
val Aqua = Color(0xFFD6E7D5)
val DeepSea = Color(0xFF285640)

private val Light = lightColorScheme(
    primary = Lagoon, onPrimary = Color(0xFFFAF8EF),
    primaryContainer = Color(0xFFD6E7D5), onPrimaryContainer = DeepSea,
    secondary = Color(0xFFEFEBD8), onSecondary = Color(0xFF285640),
    secondaryContainer = Color(0xFFEFEBD8), onSecondaryContainer = Color(0xFF285640),
    tertiary = Color(0xFF47765A), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E7D5), onTertiaryContainer = Color(0xFF285640),
    background = Color(0xFFFAF6EA), onBackground = DeepSea,
    surface = Color(0xFFFCFAF4), onSurface = DeepSea,
    surfaceVariant = Color(0xFFEFEBD8), onSurfaceVariant = Color(0xFF4D6457),
    surfaceContainer = Color(0xFFFCFAF4), surfaceContainerHigh = Color(0xFFF4F0E4),
    surfaceContainerHighest = Color(0xFFEFEBD8),
    outline = Color(0xFF7F8D7D), outlineVariant = Color(0xFFDCD8C6),
    error = Color(0xFFC9302D), onError = Color.White,
)
private val Dark = darkColorScheme(
    primary = Color(0xFF60BB83), onPrimary = Color(0xFF0A1710),
    primaryContainer = Color(0xFF264D35), onPrimaryContainer = Color(0xFFD6E7D5),
    secondary = Color(0xFF303A30), onSecondary = Color(0xFFEEEBDE),
    secondaryContainer = Color(0xFF303A30), onSecondaryContainer = Color(0xFFEEEBDE),
    tertiary = Color(0xFF9BCDA5), onTertiary = Color(0xFF102117),
    tertiaryContainer = Color(0xFF264D35), onTertiaryContainer = Color(0xFFD6E7D5),
    background = Color(0xFF0A1710), onBackground = Color(0xFFEEEBDE),
    surface = Color(0xFF16231A), onSurface = Color(0xFFEEEBDE),
    surfaceVariant = Color(0xFF303A30), onSurfaceVariant = Color(0xFFA1AFA1),
    surfaceContainer = Color(0xFF16231A), surfaceContainerHigh = Color(0xFF202D23),
    surfaceContainerHighest = Color(0xFF303A30),
    outline = Color(0xFF829186), outlineVariant = Color(0xFF414D43),
    error = Color(0xFFFF8F86), onError = Color(0xFF490E0E),
)

private val Jakarta = FontFamily(listOf(400, 500, 700, 800).map {
    Font(R.font.plus_jakarta_sans, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})

private fun type(): Typography {
    val t = Typography()
    fun s(x: TextStyle) = x.copy(fontFamily = Jakarta)
    return Typography(
        displaySmall = s(t.displaySmall).copy(fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold),
        headlineSmall = s(t.headlineSmall).copy(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold),
        titleLarge = s(t.titleLarge).copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
        titleMedium = s(t.titleMedium).copy(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
        titleSmall = s(t.titleSmall).copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
        bodyLarge = s(t.bodyLarge).copy(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = s(t.bodyMedium).copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = s(t.bodySmall).copy(fontSize = 12.sp, lineHeight = 18.sp),
        labelLarge = s(t.labelLarge).copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
        labelMedium = s(t.labelMedium).copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
        labelSmall = s(t.labelSmall).copy(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    )
}

@Composable
fun HabituraTheme(dark: Boolean, content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = if (dark) Dark else Light,
    typography = type(),
    shapes = Shapes(medium = RoundedCornerShape(22.dp), large = RoundedCornerShape(26.dp)),
    content = content,
)
