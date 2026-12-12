package com.lastro.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lastro.core.designsystem.R

/*
 * Lastro — design system
 * IDEIA: um livro-razão impresso em papel preto. Números em serifa editorial
 * (Fraunces), texto em grotesca limpa (Manrope), valores de linha em mono
 * tabular (JetBrains Mono). Fios finos no lugar de sombras. Uma cor de ação
 * só (cítrico); verde e coral apenas para entrada e saída.
 */

object LastroColors {
    val Ink = Color(0xFFF3EFE6)
    val Muted = Color(0xFF8E897D)
    val Faint = Color(0xFF5A564E)
    val Background = Color(0xFF0D0D0B)
    val Surface = Color(0xFF161613)
    val SurfaceHigh = Color(0xFF1F1E1A)
    val Line = Color(0xFF2A2924)
    val Accent = Color(0xFFD9F26B)
    val OnAccent = Color(0xFF14160A)
    val Income = Color(0xFF8FD3A6)
    val Expense = Color(0xFFF08A6E)
    val Warning = Color(0xFFF2C14E)

    /** Paleta para contas, metas e categorias. */
    val Palette: List<Long> = listOf(
        0xFFD9F26BL, 0xFF8FD3A6L, 0xFF6FCFC4L, 0xFF7FB7E8L, 0xFF9AA7FFL, 0xFFB59CF0L,
        0xFFF5A3C7L, 0xFFEF7D95L, 0xFFF08A6EL, 0xFFE9B872L, 0xFFF2D06BL, 0xFFC9A27EL,
    )
}

object LastroFonts {
    val Serif = FontFamily(
        Font(R.font.fraunces_light, FontWeight.Light),
        Font(R.font.fraunces_regular, FontWeight.Normal),
        Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    )
    val Sans = FontFamily(
        Font(R.font.manrope_regular, FontWeight.Normal),
        Font(R.font.manrope_medium, FontWeight.Medium),
        Font(R.font.manrope_semibold, FontWeight.SemiBold),
        Font(R.font.manrope_bold, FontWeight.Bold),
    )
    val Mono = FontFamily(
        Font(R.font.jetbrains_regular, FontWeight.Normal),
        Font(R.font.jetbrains_medium, FontWeight.Medium),
    )
}

/** Estilos extras que o Material não cobre. */
object LastroType {
    val Hero = TextStyle(fontFamily = LastroFonts.Serif, fontWeight = FontWeight.Light, fontSize = 48.sp, lineHeight = 52.sp, letterSpacing = (-1).sp)
    val Amount = TextStyle(fontFamily = LastroFonts.Serif, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp)
    val Figure = TextStyle(fontFamily = LastroFonts.Mono, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp)
    val FigureSmall = TextStyle(fontFamily = LastroFonts.Mono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
    val Caption = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
}

private val typography = Typography(
    displayLarge = TextStyle(fontFamily = LastroFonts.Serif, fontWeight = FontWeight.Light, fontSize = 48.sp, lineHeight = 52.sp),
    headlineLarge = TextStyle(fontFamily = LastroFonts.Serif, fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = LastroFonts.Serif, fontWeight = FontWeight.Normal, fontSize = 26.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = LastroFonts.Serif, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

private val scheme = darkColorScheme(
    primary = LastroColors.Accent,
    onPrimary = LastroColors.OnAccent,
    secondary = LastroColors.Income,
    onSecondary = LastroColors.Background,
    tertiary = LastroColors.Expense,
    background = LastroColors.Background,
    onBackground = LastroColors.Ink,
    surface = LastroColors.Surface,
    onSurface = LastroColors.Ink,
    surfaceVariant = LastroColors.SurfaceHigh,
    onSurfaceVariant = LastroColors.Muted,
    surfaceContainer = LastroColors.Surface,
    surfaceContainerHigh = LastroColors.SurfaceHigh,
    surfaceContainerHighest = LastroColors.SurfaceHigh,
    outline = LastroColors.Line,
    outlineVariant = LastroColors.Line,
    error = LastroColors.Expense,
)

/** Quando true, valores monetários aparecem mascarados (modo discreto). */
val LocalHideValues = staticCompositionLocalOf { false }

@Composable
fun LastroTheme(hideValues: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHideValues provides hideValues) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
