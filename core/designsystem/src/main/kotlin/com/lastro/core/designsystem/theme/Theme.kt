package com.lastro.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lastro.core.designsystem.R
import com.lastro.core.model.AccentChoice
import com.lastro.core.model.ThemeMode

/*
 * Lastro — design system (v2)
 * IDEIA: app de banco moderno, leve e confiante. Uma família só (Manrope) com
 * algarismos tabulares nos valores, cartões bem arredondados, um cartão-herói
 * em degradê na cor de destaque e movimento em tudo que muda de estado.
 * Funciona em tema claro e escuro; a cor de destaque é escolha do usuário.
 */

@Immutable
data class LastroPalette(
    val isDark: Boolean,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val income: Color,
    val expense: Color,
    val warning: Color,
)

private data class AccentSpec(val dark: Color, val light: Color, val heroStart: Color, val heroEnd: Color)

private fun accentSpec(choice: AccentChoice) = when (choice) {
    AccentChoice.VIOLET -> AccentSpec(Color(0xFF9D8CFF), Color(0xFF5B4BEB), Color(0xFF5141E0), Color(0xFFA66BFF))
    AccentChoice.EMERALD -> AccentSpec(Color(0xFF34D399), Color(0xFF059669), Color(0xFF047857), Color(0xFF14B8A6))
    AccentChoice.BLUE -> AccentSpec(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF06B6D4))
    AccentChoice.ORANGE -> AccentSpec(Color(0xFFFB923C), Color(0xFFEA580C), Color(0xFFE2470B), Color(0xFFF43F5E))
    AccentChoice.LIME -> AccentSpec(Color(0xFFD9F26B), Color(0xFF65A30D), Color(0xFF3F6212), Color(0xFF84CC16))
}

/** Cor de exemplo de cada destaque (para o seletor). */
fun accentPreview(choice: AccentChoice): Color = accentSpec(choice).heroStart

fun accentLabel(choice: AccentChoice): String = when (choice) {
    AccentChoice.VIOLET -> "Violeta"
    AccentChoice.EMERALD -> "Esmeralda"
    AccentChoice.BLUE -> "Azul"
    AccentChoice.ORANGE -> "Laranja"
    AccentChoice.LIME -> "Lima"
}

fun lastroPalette(dark: Boolean, choice: AccentChoice): LastroPalette {
    val spec = accentSpec(choice)
    val accent = if (dark) spec.dark else spec.light
    val onAccent = if (accent.luminance() > 0.42f) Color(0xFF0B0D12) else Color.White
    return if (dark) {
        LastroPalette(
            isDark = true,
            ink = Color(0xFFF3F5F9),
            muted = Color(0xFF9199A8),
            faint = Color(0xFF5C6372),
            background = Color(0xFF0A0C11),
            surface = Color(0xFF14171F),
            surfaceHigh = Color(0xFF1D212B),
            line = Color(0xFF252A35),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.16f),
            heroStart = spec.heroStart,
            heroEnd = spec.heroEnd,
            income = Color(0xFF34D399),
            expense = Color(0xFFFB7185),
            warning = Color(0xFFFBBF24),
        )
    } else {
        LastroPalette(
            isDark = false,
            ink = Color(0xFF10131A),
            muted = Color(0xFF5E6575),
            faint = Color(0xFF9CA3AF),
            background = Color(0xFFF4F5F9),
            surface = Color(0xFFFFFFFF),
            surfaceHigh = Color(0xFFEDEFF4),
            line = Color(0xFFE3E6ED),
            accent = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            heroStart = spec.heroStart,
            heroEnd = spec.heroEnd,
            income = Color(0xFF059669),
            expense = Color(0xFFE11D48),
            warning = Color(0xFFD97706),
        )
    }
}

/**
 * Cores do app. Os valores vêm da paleta ativa, guardada em estado observável:
 * trocar tema ou destaque recompõe e redesenha tudo que leu a cor.
 */
object LastroColors {
    var current: LastroPalette by mutableStateOf(lastroPalette(dark = true, choice = AccentChoice.VIOLET))
        internal set

    val Ink: Color get() = current.ink
    val Muted: Color get() = current.muted
    val Faint: Color get() = current.faint
    val Background: Color get() = current.background
    val Surface: Color get() = current.surface
    val SurfaceHigh: Color get() = current.surfaceHigh
    val Line: Color get() = current.line
    val Accent: Color get() = current.accent
    val OnAccent: Color get() = current.onAccent
    val AccentSoft: Color get() = current.accentSoft
    val HeroStart: Color get() = current.heroStart
    val HeroEnd: Color get() = current.heroEnd
    val Income: Color get() = current.income
    val Expense: Color get() = current.expense
    val Warning: Color get() = current.warning
    val IsDark: Boolean get() = current.isDark

    /** Paleta para contas, metas e categorias. */
    val Palette: List<Long> = listOf(
        0xFF7C6CFFL, 0xFF34D399L, 0xFF2DD4BFL, 0xFF60A5FAL, 0xFF818CF8L, 0xFFC084FCL,
        0xFFF472B6L, 0xFFFB7185L, 0xFFFB923CL, 0xFFF59E0BL, 0xFFFACC15L, 0xFFA3E635L,
    )
}

object LastroFonts {
    val Sans = FontFamily(
        Font(R.font.manrope_regular, FontWeight.Normal),
        Font(R.font.manrope_medium, FontWeight.Medium),
        Font(R.font.manrope_semibold, FontWeight.SemiBold),
        Font(R.font.manrope_bold, FontWeight.Bold),
    )

    /** Mantidos por compatibilidade: tudo usa Manrope agora. */
    val Serif = Sans
    val Mono = Sans
}

private const val TABULAR = "tnum"

/** Estilos extras que o Material não cobre. Valores sempre com algarismos tabulares. */
object LastroType {
    val Hero = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-1.2).sp, fontFeatureSettings = TABULAR)
    val Amount = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.5).sp, fontFeatureSettings = TABULAR)
    val Figure = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, fontFeatureSettings = TABULAR)
    val FigureSmall = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = TABULAR)
    val Caption = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp)
    val Overline = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.2.sp)
}

private val typography = Typography(
    displayLarge = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = (-1.2).sp),
    headlineLarge = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = LastroFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp),
)

private fun LastroPalette.toScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = ink,
        secondary = income,
        onSecondary = background,
        tertiary = expense,
        background = background,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = muted,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHigh,
        inverseSurface = ink,
        inverseOnSurface = background,
        outline = line,
        outlineVariant = line,
        error = expense,
    )
}

/** Quando true, valores monetários aparecem mascarados (modo discreto). */
val LocalHideValues = staticCompositionLocalOf { false }

@Composable
fun resolveDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun LastroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentChoice = AccentChoice.VIOLET,
    hideValues: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = remember(darkTheme, accent) { lastroPalette(darkTheme, accent) }
    // A paleta é estado global: atualizar aqui recompõe só quem lê cores.
    if (LastroColors.current != palette) LastroColors.current = palette
    val scheme = remember(palette) { palette.toScheme() }
    CompositionLocalProvider(LocalHideValues provides hideValues) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
