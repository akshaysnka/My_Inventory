package com.myinventory.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.myinventory.app.domain.Status

object Palette {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF111111)
    val SurfaceHigh = Color(0xFF1A1A1A)
    val Divider = Color(0xFF222222)
    val Text = Color(0xFFEDEDED)
    val TextDim = Color(0xFF8A8A8A)
    val TextFaint = Color(0xFF5A5A5A)
    val Green = Color(0xFF3FB950)
    val Amber = Color(0xFFD29922)
    val Red = Color(0xFFF85149)
    val Purple = Color(0xFFA371F7)
}

val Status.color: Color
    get() = when (this) {
        Status.ENOUGH -> Palette.Green
        Status.LOW -> Palette.Amber
        Status.OUT -> Palette.Red
        Status.USE_FIRST -> Palette.Purple
    }

private val colors = darkColorScheme(
    primary = Palette.Text,
    onPrimary = Palette.Black,
    secondary = Palette.TextDim,
    onSecondary = Palette.Black,
    tertiary = Palette.Purple,
    background = Palette.Black,
    onBackground = Palette.Text,
    surface = Palette.Black,
    onSurface = Palette.Text,
    surfaceVariant = Palette.SurfaceHigh,
    onSurfaceVariant = Palette.TextDim,
    surfaceContainerLowest = Palette.Black,
    surfaceContainerLow = Palette.Surface,
    surfaceContainer = Palette.Surface,
    surfaceContainerHigh = Palette.SurfaceHigh,
    surfaceContainerHighest = Palette.SurfaceHigh,
    secondaryContainer = Palette.SurfaceHigh,
    onSecondaryContainer = Palette.Text,
    primaryContainer = Palette.SurfaceHigh,
    onPrimaryContainer = Palette.Text,
    outline = Palette.Divider,
    outlineVariant = Palette.Divider,
    error = Palette.Red,
    onError = Palette.Black,
)

private val type = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp),
)

@Composable
fun InventoryTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = type, content = content)
