package com.sarthakhp.pockettools.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sarthakhp.pockettools.ui.res.Res
import com.sarthakhp.pockettools.ui.res.inter_regular
import com.sarthakhp.pockettools.ui.res.inter_semibold
import org.jetbrains.compose.resources.Font

/** The two visual directions on offer. They differ in colour, shape and how videos are laid out. */
enum class Direction { GALLERY, LEDGER }

data class PtColors(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val textQuiet: Color,
    val accent: Color,
    val onAccent: Color,
    val warning: Color,
    val outline: Color,
)

data class PtShapes(val card: Dp, val button: Dp, val thumb: Dp, val chip: Dp)

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 40.dp
    val screen = 20.dp
    val touch = 48.dp
}

data class PtType(
    val hero: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val small: TextStyle,
)

private val galleryLight = PtColors(
    Color(0xFFFCFCFD), Color(0xFFF2F2F5), Color(0xFFE8E8EE), Color(0xFF121216), Color(0xFF6A6A76),
    Color(0xFF4A3AFF), Color(0xFFFFFFFF), Color(0xFFB4541A), Color(0xFFDFDFE6),
)
private val galleryDark = PtColors(
    Color(0xFF0C0C0F), Color(0xFF17171C), Color(0xFF222229), Color(0xFFF4F4F7), Color(0xFF9C9CA8),
    Color(0xFF9D93FF), Color(0xFF14104A), Color(0xFFFFA463), Color(0xFF2C2C35),
)
private val ledgerLight = PtColors(
    Color(0xFFF7F5F0), Color(0xFFFFFFFF), Color(0xFFEDEAE2), Color(0xFF17150F), Color(0xFF6D685C),
    Color(0xFF0B7A4B), Color(0xFFFFFFFF), Color(0xFFA8481B), Color(0xFFDDD8CC),
)
private val ledgerDark = PtColors(
    Color(0xFF0E0F0D), Color(0xFF171916), Color(0xFF22251F), Color(0xFFF1F0E8), Color(0xFF9A9C8E),
    Color(0xFFB9F25C), Color(0xFF14210A), Color(0xFFFF9B6A), Color(0xFF2E322A),
)

private val LocalColors = staticCompositionLocalOf { galleryLight }
private val LocalShapes = staticCompositionLocalOf { PtShapes(20.dp, 28.dp, 14.dp, 100.dp) }
private val LocalDirection = staticCompositionLocalOf { Direction.GALLERY }
private val LocalType = staticCompositionLocalOf<PtType> { error("no theme") }

object Pt {
    val colors: PtColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val shapes: PtShapes @Composable @ReadOnlyComposable get() = LocalShapes.current
    val type: PtType @Composable @ReadOnlyComposable get() = LocalType.current
    val direction: Direction @Composable @ReadOnlyComposable get() = LocalDirection.current
}

@Composable
fun PocketTheme(
    direction: Direction = Direction.GALLERY,
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = when (direction) {
        Direction.GALLERY -> if (dark) galleryDark else galleryLight
        Direction.LEDGER -> if (dark) ledgerDark else ledgerLight
    }
    val shapes = when (direction) {
        Direction.GALLERY -> PtShapes(card = 20.dp, button = 28.dp, thumb = 16.dp, chip = 100.dp)
        Direction.LEDGER -> PtShapes(card = 10.dp, button = 10.dp, thumb = 8.dp, chip = 8.dp)
    }
    val family = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )
    fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) = TextStyle(
        fontFamily = family,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = weight,
        letterSpacing = tracking.sp,
        fontFeatureSettings = "tnum",
    )
    val type = PtType(
        hero = style(if (direction == Direction.LEDGER) 56 else 44, 60, FontWeight.SemiBold, -1.5),
        title = style(26, 32, FontWeight.SemiBold, -0.5),
        heading = style(17, 24, FontWeight.SemiBold, -0.2),
        body = style(15, 22),
        label = style(15, 20, FontWeight.SemiBold),
        small = style(13, 18),
    )
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        background = colors.background,
        onBackground = colors.text,
        surface = colors.background,
        onSurface = colors.text,
        surfaceVariant = colors.surfaceHigh,
        onSurfaceVariant = colors.textQuiet,
        surfaceContainerLow = colors.surface,
        surfaceContainer = colors.surface,
        surfaceContainerHigh = colors.surfaceHigh,
        surfaceContainerHighest = colors.surfaceHigh,
        secondaryContainer = colors.surfaceHigh,
        onSecondaryContainer = colors.text,
        outline = colors.outline,
        outlineVariant = colors.outline,
    )
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalShapes provides shapes,
        LocalType provides type,
        LocalDirection provides direction,
    ) {
        MaterialTheme(colorScheme = scheme, typography = Typography(bodyLarge = type.body), content = content)
    }
}
