package com.lastro.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.designsystem.theme.LocalHideValues
import kotlin.math.roundToLong

val CardShape = RoundedCornerShape(24.dp)

/** Sombra suave no tema claro, fio fino no escuro. */
fun Modifier.lastroSurface(shape: Shape = CardShape, color: Color = LastroColors.Surface): Modifier {
    val dark = LastroColors.IsDark
    val base = if (dark) this else this.shadow(10.dp, shape, ambientColor = Color(0x14101828), spotColor = Color(0x1F101828))
    return base
        .clip(shape)
        .background(color)
        .then(if (dark) Modifier.border(BorderStroke(1.dp, LastroColors.Line), shape) else Modifier)
}

/**
 * Valor monetário com "R$" e centavos menores — a assinatura visual do app.
 * Respeita o modo discreto ([LocalHideValues]). Com [animate], o número
 * "conta" do valor anterior até o novo.
 */
@Composable
fun MoneyText(
    cents: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LastroType.Figure,
    color: Color = LocalContentColor.current,
    signed: Boolean = false,
    reveal: Boolean = false,
    animate: Boolean = false,
) {
    val hidden = LocalHideValues.current && !reveal
    val shown = if (animate) animatedCents(cents) else cents
    val text = buildAnnotatedString {
        val sign = when {
            shown < 0 -> "−"
            signed && shown > 0 -> "+"
            else -> ""
        }
        if (sign.isNotEmpty()) append(sign)
        withStyle(SpanStyle(fontSize = 0.58.em, fontWeight = FontWeight.SemiBold)) {
            append("R$ ")
        }
        if (hidden) {
            append("••••")
        } else {
            val full = Format.amount(shown)
            val comma = full.lastIndexOf(',')
            append(full.substring(0, comma))
            withStyle(SpanStyle(fontSize = 0.64.em)) { append(full.substring(comma)) }
        }
    }
    Text(text = text, modifier = modifier, style = style, color = color, maxLines = 1, softWrap = false)
}

/** Interpola de forma precisa (Double) entre o valor anterior e o novo. */
@Composable
private fun animatedCents(target: Long): Long {
    val progress = remember { Animatable(1f) }
    var from by remember { mutableLongStateOf(0L) }
    var to by remember { mutableLongStateOf(0L) }
    LaunchedEffect(target) {
        val current = from + ((to - from) * progress.value.toDouble()).roundToLong()
        from = current
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    return from + ((to - from) * progress.value.toDouble()).roundToLong()
}

@Composable
fun LastroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = LastroColors.Surface,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val withPress = if (onClick != null) modifier.pressScale(source, 0.98f) else modifier
    val base = withPress.lastroSurface(CardShape, color)
    Column(
        modifier = (if (onClick != null) base.clickable(interactionSource = source, indication = ripple(), onClick = onClick) else base)
            .padding(contentPadding),
        content = content,
    )
}

/** Cartão-herói em degradê na cor de destaque, com círculos decorativos. */
@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    val start by animateColorAsState(LastroColors.HeroStart, tween(LastroMotion.Long), label = "heroStart")
    val end by animateColorAsState(LastroColors.HeroEnd, tween(LastroMotion.Long), label = "heroEnd")
    val drift = rememberInfiniteTransition(label = "heroDrift")
    val t by drift.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "t")
    val source = remember { MutableInteractionSource() }
    var m = modifier
    if (onClick != null) m = m.pressScale(source, 0.98f)
    m = m.shadow(18.dp, shape, ambientColor = start.copy(alpha = 0.5f), spotColor = start.copy(alpha = 0.6f))
        .clip(shape)
        .background(Brush.linearGradient(listOf(start, end)))
    if (onClick != null) m = m.clickable(interactionSource = source, indication = ripple(color = Color.White), onClick = onClick)
    Box(m) {
        // Bolhas de luz que flutuam devagar.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp - 30.dp * t, y = (-70).dp + 20.dp * t)
                .size(200.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-50).dp + 30.dp * t, y = 60.dp)
                .size(160.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f)),
        )
        Column(Modifier.fillMaxWidth().padding(22.dp), content = content)
    }
}

/** Cabeçalho de tela: título grande em negrito, sem barra pesada. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
            if (onBack != null) {
                RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", onBack)
            }
            Spacer(Modifier.weight(1f))
            actions()
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, color = LastroColors.Ink, modifier = Modifier.enterAnimation(offsetY = 12))
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted, modifier = Modifier.padding(top = 4.dp).enterAnimation(1, 12))
        }
    }
}

/** Botão de ícone redondo com fundo suave. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LastroColors.Ink,
    background: Color = LastroColors.SurfaceHigh,
) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(background)
            .bounceClick(pressed = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelMedium,
                color = LastroColors.Accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(LastroColors.AccentSoft)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun CategoryGlyph(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 42.dp) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(color.copy(alpha = if (LastroColors.IsDark) 0.18f else 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = LastroColors.Accent,
) {
    val shape = RoundedCornerShape(50)
    val bg by animateColorAsState(if (selected) accent else LastroColors.Surface, tween(LastroMotion.Short), label = "pillBg")
    val fg by animateColorAsState(
        if (selected) (if (accent == LastroColors.Accent) LastroColors.OnAccent else Color.White) else LastroColors.Ink,
        tween(LastroMotion.Short),
        label = "pillFg",
    )
    val border by animateColorAsState(if (selected) accent else LastroColors.Line, tween(LastroMotion.Short), label = "pillBorder")
    Row(
        modifier
            .bounceClick(pressed = 0.92f, onClick = onClick)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .heightIn(min = 40.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
    }
}

@Composable
fun PillRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Abas segmentadas com indicador que desliza entre as opções. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(LastroColors.SurfaceHigh)
            .padding(4.dp),
    ) {
        val itemWidth = maxWidth / options.size.coerceAtLeast(1)
        val offset by animateDpAsState(itemWidth * selected, LastroMotion.bouncy(), label = "segOffset")
        Box(
            Modifier
                .offset(x = offset)
                .width(itemWidth)
                .height(40.dp)
                .lastroSurface(shape, LastroColors.Surface),
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, label ->
                val on = i == selected
                val color by animateColorAsState(if (on) LastroColors.Ink else LastroColors.Muted, label = "segText")
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(shape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = RoundedCornerShape(20.dp)
    val bg by animateColorAsState(if (enabled) LastroColors.Accent else LastroColors.SurfaceHigh, label = "btnBg")
    val fg by animateColorAsState(if (enabled) LastroColors.OnAccent else LastroColors.Faint, label = "btnFg")
    Box(
        modifier
            .heightIn(min = 56.dp)
            .bounceClick(enabled = enabled, haptic = true, onClick = onClick)
            .clip(shape)
            .background(bg)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = LastroColors.Ink) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .heightIn(min = 52.dp)
            .bounceClick(onClick = onClick)
            .clip(shape)
            .background(LastroColors.SurfaceHigh)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Barra de progresso com animação; passa de 100% em vermelho. */
@Composable
fun ProgressLine(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing), label = "progress")
    val barColor by animateColorAsState(if (fraction > 1f) LastroColors.Expense else color, label = "progressColor")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(LastroColors.SurfaceHigh)) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.75f), barColor))),
        )
    }
}

/** Linha de lista: glifo + título/subtítulo + valor à direita. */
@Composable
fun LedgerRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val base = modifier.fillMaxWidth()
    Row(
        (if (onClick != null) base.clickable(onClick = onClick) else base)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryGlyph(icon, iconColor)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val base = modifier.fillMaxWidth()
    Row(
        (if (onClick != null) base.clickable(onClick = onClick) else base)
            .heightIn(min = 60.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(LastroColors.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = LastroColors.Accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted)
        }
        trailing()
    }
}

@Composable
fun LastroSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = LastroColors.OnAccent,
            checkedTrackColor = LastroColors.Accent,
            checkedBorderColor = LastroColors.Accent,
            uncheckedThumbColor = LastroColors.Faint,
            uncheckedTrackColor = LastroColors.SurfaceHigh,
            uncheckedBorderColor = LastroColors.Line,
        ),
    )
}

/** Estado vazio com ícone que flutua suavemente. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = Icons.Rounded.Inbox,
) {
    val float = rememberInfiniteTransition(label = "emptyFloat")
    val dy by float.animateFloat(-4f, 4f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy")
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 36.dp).enterAnimation(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .graphicsLayer { translationY = dy * density }
                .size(76.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(LastroColors.AccentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = LastroColors.Accent, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted, textAlign = TextAlign.Center)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            PrimaryButton(action, onAction)
        }
    }
}

/** Par rótulo/valor usado em grades de estatística. */
@Composable
fun Stat(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier) {
        Text(label, style = LastroType.Caption, color = LastroColors.Muted)
        Spacer(Modifier.height(4.dp))
        content()
    }
}

/** Troca de texto com deslize vertical (ex.: nome do mês). */
@Composable
fun AnimatedSwapText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, forward: Boolean = true) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            val dir = if (forward) 1 else -1
            (slideInVertically { it * dir / 2 } + fadeIn()) togetherWith (slideOutVertically { -it * dir / 2 } + fadeOut())
        },
        label = "swapText",
        modifier = modifier,
    ) { t ->
        Text(t, style = style, color = color, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}
