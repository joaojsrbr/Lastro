package com.lastro.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType

data class Slice(val value: Float, val color: Color)

/** Rosca com fatias separadas por pequenos respiros; conteúdo livre no centro. */
@Composable
fun DonutChart(
    slices: List<Slice>,
    modifier: Modifier = Modifier,
    thickness: Dp = 18.dp,
    center: @Composable BoxScope.() -> Unit = {},
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = thickness.toPx()
            val d = size.minDimension - stroke
            val topLeft = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            val arcSize = Size(d, d)
            drawArc(LastroColors.SurfaceHigh, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            val total = slices.sumOf { it.value.toDouble() }.toFloat()
            if (total <= 0f) return@Canvas
            val gap = if (slices.size > 1) 3f else 0f
            var start = -90f
            slices.forEach { s ->
                val sweep = 360f * (s.value / total) * progress.value
                if (sweep > gap) {
                    drawArc(s.color, start + gap / 2, sweep - gap, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                }
                start += sweep
            }
        }
        center()
    }
}

/** Sparkline que se desenha da esquerda para a direita, com degradê e marcador pulsante. */
@Composable
fun Sparkline(
    values: List<Long>,
    color: Color,
    modifier: Modifier = Modifier,
    halo: Color = LastroColors.Surface,
    strokeWidth: Dp = 2.5.dp,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(values) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    val pulse = rememberInfiniteTransition(label = "sparkPulse")
    val ring by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Restart), label = "ring")
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min().toFloat()
        val max = values.max().toFloat()
        val range = (max - min).takeIf { it > 0f } ?: 1f
        val stepX = size.width / (values.size - 1)
        val pad = 8.dp.toPx()
        fun y(v: Long) = pad + (size.height - pad * 2) * (1f - (v - min) / range)
        // Curva suave (Bezier cúbica entre os pontos).
        val line = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            if (i == 0) {
                line.moveTo(x, y(v))
            } else {
                val px = (i - 1) * stepX
                val py = y(values[i - 1])
                val cx = (px + x) / 2f
                line.cubicTo(cx, py, cx, y(v), x, y(v))
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        clipRect(right = size.width * progress.value + 1f) {
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), Color.Transparent)))
            drawPath(line, color, style = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (progress.value >= 0.999f) {
            val last = Offset(size.width, y(values.last()))
            drawCircle(color.copy(alpha = 0.35f * (1f - ring)), 4.dp.toPx() + 10.dp.toPx() * ring, last)
            drawCircle(halo, 6.dp.toPx(), last)
            drawCircle(color, 4.dp.toPx(), last)
        }
    }
}

data class BarGroup(val label: String, val income: Long, val expense: Long)

/** Barras pareadas entrada × saída por mês. */
@Composable
fun MonthBars(groups: List<BarGroup>, modifier: Modifier = Modifier, height: Dp = 140.dp) {
    val max = (groups.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0L).coerceAtLeast(1L).toFloat()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(groups) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        groups.forEachIndexed { index, g ->
            val isLast = index == groups.lastIndex
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    Modifier.height(height).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Bar(g.income / max * progress.value, LastroColors.Income.copy(alpha = if (isLast) 1f else 0.55f))
                    Bar(g.expense / max * progress.value, LastroColors.Expense.copy(alpha = if (isLast) 1f else 0.55f))
                }
                Spacer(Modifier.height(6.dp))
                Text(g.label, style = LastroType.FigureSmall, color = if (isLast) LastroColors.Ink else LastroColors.Muted)
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    Box(
        Modifier
            .width(10.dp)
            .fillMaxHeight(fraction.coerceIn(0.02f, 1f))
            .clip(RoundedCornerShape(50))
            .background(color),
    )
}

/** Barra horizontal empilhada (alocação da carteira), cresce ao aparecer. */
@Composable
fun AllocationBar(slices: List<Slice>, modifier: Modifier = Modifier, height: Dp = 12.dp) {
    val total = slices.sumOf { it.value.toDouble() }.toFloat()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(LastroColors.SurfaceHigh)) {
        Row(
            Modifier.fillMaxWidth(progress.value.coerceAtLeast(0.001f)).height(height).clip(RoundedCornerShape(50)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (total > 0f) {
                slices.filter { it.value > 0f }.forEach { s ->
                    Box(Modifier.weight(s.value / total).fillMaxHeight().background(s.color))
                }
            }
        }
    }
}

/** Anel de progresso para metas, preenche com animação. */
@Composable
fun ProgressRing(fraction: Float, color: Color, modifier: Modifier = Modifier, size: Dp = 56.dp, thickness: Dp = 6.dp) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(1000, easing = FastOutSlowInEasing), label = "ring")
    Canvas(modifier.size(size)) {
        val stroke = thickness.toPx()
        val d = this.size.minDimension - stroke
        val tl = Offset(stroke / 2, stroke / 2)
        drawArc(LastroColors.SurfaceHigh, 0f, 360f, false, tl, Size(d, d), style = Stroke(stroke))
        drawArc(color, -90f, 360f * animated, false, tl, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
