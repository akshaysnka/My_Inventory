package com.myinventory.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.myinventory.app.domain.Status

object Palette {
    val Black = Color(0xFF000000)
    /** Grouped rows and sheets. */
    val Surface = Color(0xFF1C1C1E)
    /** Fields, segmented tracks and pressed rows on top of [Surface]. */
    val SurfaceHigh = Color(0xFF2C2C2E)
    /** The selected segment of a segmented control. */
    val Selected = Color(0xFF636366)
    val Divider = Color(0xFF38383A)
    val Text = Color(0xFFF5F5F7)
    /** Secondary text: 7:1 on black, 6:1 on [Surface]. */
    val TextDim = Color(0xFFA1A1A6)
    /** Tertiary text and inactive tabs: still above 4.5:1 on black and on [Surface]. */
    val TextFaint = Color(0xFF8E8E93)
    /** Bottom bar: mostly opaque so labels stay readable over the list scrolling underneath. */
    val Bar = Color(0xF7161618)
    val Green = Color(0xFF30D158)
    val Amber = Color(0xFFFF9F0A)
    val Red = Color(0xFFFF453A)
    val Purple = Color(0xFFBF5AF2)
    val Cyan = Color(0xFF64D2FF)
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
    // Large titles: tight leading and negative tracking; small text gets a little positive tracking.
    headlineLarge = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp),
)

@Composable
fun InventoryTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = type) {
        // Compose's default text colour is black. Screens drawn straight on the black background, without a
        // Material Surface around them, would otherwise be black on black (bug 8).
        CompositionLocalProvider(LocalContentColor provides Palette.Text, content = content)
    }
