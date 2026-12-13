package com.lastro.feature.portfolio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.data.isQuotable
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.DonutChart
import com.lastro.core.designsystem.component.EmptyState
import com.lastro.core.designsystem.component.HeroCard
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.Pill
import com.lastro.core.designsystem.component.PillRow
import com.lastro.core.designsystem.component.RoundIconButton
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.Slice
import com.lastro.core.designsystem.component.Stat
import com.lastro.core.designsystem.component.bounceClick
import com.lastro.core.designsystem.component.enterAnimation
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.designsystem.theme.LocalHideValues
import com.lastro.core.model.AssetKind
import kotlinx.coroutines.delay

internal fun kindLabel(kind: AssetKind) = when (kind) {
    AssetKind.STOCK -> "Ações"
    AssetKind.REIT -> "FIIs"
    AssetKind.ETF -> "ETFs"
    AssetKind.TREASURY -> "Tesouro"
    AssetKind.FIXED_INCOME -> "Renda fixa"
    AssetKind.CRYPTO -> "Cripto"
    AssetKind.OTHER -> "Outros"
}

internal fun kindColor(kind: AssetKind) = when (kind) {
    AssetKind.STOCK -> Color(0xFF5B9BE6)
    AssetKind.REIT -> Color(0xFF9B7BEA)
    AssetKind.ETF -> Color(0xFF3FB8AA)
    AssetKind.TREASURY -> Color(0xFFB7C93A)
    AssetKind.FIXED_INCOME -> Color(0xFF55B67A)
    AssetKind.CRYPTO -> Color(0xFFE5A04B)
    AssetKind.OTHER -> Color(0xFF8E897D)
}

/** "agora", "há 5 min", "há 2 h", "em 12 dez". */
internal fun relativeTime(millis: Long, now: Long): String {
    val minutes = (now - millis) / 60_000
    return when {
        minutes < 1 -> "agora"
        minutes < 60 -> "há $minutes min"
        minutes < 24 * 60 -> "há ${minutes / 60} h"
        else -> "em " + Format.shortDate(Math.floorDiv(millis, 86_400_000L))
    }
}

/** Relógio que avança a cada 30 s, para "há X min" não ficar parado. */
@Composable
internal fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

internal fun changeColor(value: Long?) = when {
    value == null || value == 0L -> LastroColors.Muted
    value > 0 -> LastroColors.Income
    else -> LastroColors.Expense
}

@Composable
internal fun RefreshButton(refreshing: Boolean, onClick: () -> Unit) {
    val spin = rememberInfiniteTransition(label = "spin")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "angle")
    RoundIconButton(
        Icons.Rounded.Refresh,
        "Atualizar cotações",
        onClick = { if (!refreshing) onClick() },
        modifier = if (refreshing) Modifier.rotate(angle) else Modifier,
        tint = LastroColors.Ink,
    )
}

/** Ponto que pulsa enquanto as cotações estão ao vivo. */
@Composable
internal fun LiveDot(color: Color, pulsing: Boolean) {
    val pulse = rememberInfiniteTransition(label = "live")
    val s by pulse.animateFloat(1f, 1.9f, infiniteRepeatable(tween(1200), RepeatMode.Restart), label = "s")
    val a by pulse.animateFloat(0.5f, 0f, infiniteRepeatable(tween(1200), RepeatMode.Restart), label = "a")
    Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
        if (pulsing) Box(Modifier.size(8.dp).scale(s).clip(CircleShape).background(color.copy(alpha = a)))
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
    }
}

/** Selo colorido com a variação: "+1,2%" em verde, "−0,8%" em vermelho. */
@Composable
internal fun ChangeBadge(pct: Float?, value: Long?, modifier: Modifier = Modifier) {
    val color = changeColor(value)
    val text = pct?.let { Format.percent(it) } ?: "—"
    Text(
        text,
        style = LastroType.FigureSmall.copy(fontWeight = FontWeight.SemiBold),
        color = color,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 7.dp, vertical = 3.dp),
        maxLines = 1,
    )
}

@Composable
internal fun PortfolioEntry(onOpenAsset: (Long) -> Unit, viewModel: PortfolioViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    val p = state.portfolio
    val now = rememberNow()

    val statusLine = when {
        !state.hasLiveAssets -> "Ações, FIIs, Tesouro, renda fixa e cripto"
        state.refreshing -> "Atualizando cotações…"
        state.offline -> "Sem internet · mostrando a última cotação"
        state.lastRefreshMillis != null -> "Cotações atualizadas ${relativeTime(state.lastRefreshMillis!!, now)}"
        else -> "Cotações ainda não buscadas"
    }

    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 150.dp),
    ) {
        item {
            ScreenHeader(title = "Carteira", subtitle = statusLine) {
                if (state.hasLiveAssets) {
                    RefreshButton(state.refreshing, viewModel::refresh)
                    Spacer(Modifier.width(8.dp))
                }
                RoundIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Novo ativo",
                    tint = LastroColors.OnAccent,
                    background = LastroColors.Accent,
                    onClick = { adding = true },
                )
            }
        }
        if (p != null && p.holdings.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    HeroCard(Modifier.fillMaxWidth().enterAnimation(0)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("PATRIMÔNIO INVESTIDO", style = LastroType.Overline, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.weight(1f))
                            if (state.hasLiveAssets) {
                                LiveDot(if (state.offline) Color.White.copy(alpha = 0.5f) else Color(0xFF7CF2A8), pulsing = !state.offline)
                                Spacer(Modifier.width(4.dp))
                                Text(if (state.offline) "OFFLINE" else "AO VIVO", style = LastroType.Overline, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        MoneyText(p.marketValue, style = LastroType.Hero, color = Color.White, animate = true)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.dayChange != null) {
                                HeroFigure("Hoje", state.dayChange!!, state.dayChangePct, Modifier.weight(1f))
                            }
                            HeroFigure("Desde a compra", p.result, p.resultPct, Modifier.weight(1f))
                        }
                    }

                    AnimatedVisibility(state.failedTickers.isNotEmpty()) {
                        Row(
                            Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(LastroColors.Warning.copy(alpha = 0.12f)).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.WarningAmber, null, tint = LastroColors.Warning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Sem cotação para ${state.failedTickers.joinToString()}. Confira o código ou atualize o preço à mão.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LastroColors.Ink,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    AllocationCard(p.allocation, p.marketValue, Modifier.enterAnimation(1))
                    Spacer(Modifier.height(12.dp))
                    LastroCard(Modifier.fillMaxWidth().enterAnimation(2), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
                        Row {
                            Stat("Investido", Modifier.weight(1f)) { MoneyText(p.invested) }
                            Stat("Proventos", Modifier.weight(1f)) { MoneyText(p.income, color = LastroColors.Income) }
                            Stat("Realizado", Modifier.weight(1f)) {
                                MoneyText(p.realized, signed = true, color = changeColor(p.realized))
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Posições", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink, modifier = Modifier.weight(1f))
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).bounceClick {
                                viewModel.setSort(PortfolioSort.entries[(state.sort.ordinal + 1) % PortfolioSort.entries.size])
                            }.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.SwapVert, null, tint = LastroColors.Accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(state.sort.label, style = MaterialTheme.typography.labelMedium, color = LastroColors.Accent)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (state.kinds.size > 1) {
                item {
                    PillRow(Modifier.padding(bottom = 10.dp)) {
                        Pill("Todos", state.filter == null, { viewModel.setFilter(null) })
                        state.kinds.forEach { k ->
                            Pill(kindLabel(k), state.filter == k, { viewModel.setFilter(if (state.filter == k) null else k) }, accent = kindColor(k))
                        }
                    }
                }
            }
            itemsIndexed(state.rows, key = { _, r -> r.asset.id }) { i, r ->
                HoldingCard(
                    r,
                    p.marketValue,
                    Modifier.animateItem().padding(horizontal = 20.dp, vertical = 5.dp).enterAnimation(i + 3),
                ) { onOpenAsset(r.asset.id) }
            }
        } else if (!state.loading) {
            item {
                EmptyState(
                    "Carteira vazia",
                    "Cadastre ações, FIIs, ETFs ou cripto pelo código (PETR4, MXRF11, BTC) e as cotações chegam sozinhas. Tesouro e renda fixa você atualiza à mão.",
                    action = "Adicionar ativo",
                    onAction = { adding = true },
                )
            }
        }
    }

    if (adding) {
        AssetSheet(
            asset = null,
            onSave = { viewModel.saveAsset(it); adding = false },
            onDismiss = { adding = false },
            lookup = viewModel::lookup,
        )
    }
}

@Composable
private fun HeroFigure(label: String, value: Long, pct: Float?, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.height(2.dp))
        MoneyText(value, signed = true, style = LastroType.Figure, color = Color.White)
        if (pct != null && !LocalHideValues.current) {
            Text(Format.percent(pct), style = LastroType.FigureSmall, color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun AllocationCard(allocation: Map<AssetKind, Long>, total: Long, modifier: Modifier = Modifier) {
    val entries = allocation.entries.sortedByDescending { it.value }
    if (entries.isEmpty()) return
    LastroCard(modifier.fillMaxWidth()) {
        Text("Alocação", style = MaterialTheme.typography.titleMedium, color = LastroColors.Ink)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(
                entries.map { Slice(it.value.toFloat(), kindColor(it.key)) },
                Modifier.size(112.dp),
                thickness = 14.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${entries.size}", style = LastroType.Amount, color = LastroColors.Ink)
                    Text(if (entries.size == 1) "classe" else "classes", style = MaterialTheme.typography.labelSmall, color = LastroColors.Muted)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.forEach { (kind, value) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(kindColor(kind)))
                        Spacer(Modifier.width(8.dp))
                        Text(kindLabel(kind), style = MaterialTheme.typography.bodyMedium, color = LastroColors.Ink, modifier = Modifier.weight(1f))
                        Text(
                            Format.percent(value.toFloat() / total.coerceAtLeast(1), signed = false),
                            style = LastroType.FigureSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = LastroColors.Muted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TickerBadge(ticker: String, kind: AssetKind, size: androidx.compose.ui.unit.Dp = 46.dp) {
    val color = kindColor(kind)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(color.copy(alpha = if (LastroColors.IsDark) 0.22f else 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            ticker.filter { it.isLetter() }.take(4).uppercase().ifEmpty { ticker.take(4).uppercase() },
            style = LastroType.FigureSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun HoldingCard(r: HoldingUi, total: Long, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val h = r.holding
    val closed = h.quantity <= 0
    LastroCard(modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TickerBadge(h.asset.ticker, h.asset.kind)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(h.asset.ticker.uppercase(), style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink, maxLines = 1)
                    if (r.live) {
                        Spacer(Modifier.width(6.dp))
                        LiveDot(LastroColors.Income, pulsing = false)
                    }
                }
                Text(
                    if (h.asset.name.isNotBlank() && h.asset.name != h.asset.ticker) h.asset.name else kindLabel(h.asset.kind),
                    style = MaterialTheme.typography.bodySmall,
                    color = LastroColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (closed) "Posição encerrada"
                    else "${Format.quantity(h.quantity)} × ${if (LocalHideValues.current) "••" else Format.money(h.asset.currentPrice)}",
                    style = LastroType.FigureSmall,
                    color = LastroColors.Faint,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(h.marketValue, color = LastroColors.Ink)
                Spacer(Modifier.height(4.dp))
                if (r.dayChange != null) {
                    ChangeBadge(r.dayChangePct, r.dayChange)
                } else if (!h.asset.kind.isQuotable || closed) {
                    Text(
                        if (closed) "" else Format.percent(h.marketValue.toFloat() / total.coerceAtLeast(1), signed = false) + " da carteira",
                        style = LastroType.FigureSmall,
                        color = LastroColors.Faint,
                    )
                }
                if (!closed && h.invested > 0) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "total ${Format.percent(h.resultPct)}",
                        style = LastroType.FigureSmall,
                        color = changeColor(h.result),
                    )
                }
            }
        }
    }
}
