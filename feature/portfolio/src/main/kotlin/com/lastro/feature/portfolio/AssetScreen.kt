package com.lastro.feature.portfolio

import androidx.compose.foundation.layout.width
import com.lastro.core.designsystem.component.RoundIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import com.lastro.core.data.QuoteRange
import com.lastro.core.data.isQuotable
import com.lastro.core.designsystem.component.Segmented
import com.lastro.core.designsystem.component.Sparkline
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.ConfirmDialog
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.LedgerRow
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.SecondaryButton
import com.lastro.core.designsystem.component.Stat
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.model.Trade
import com.lastro.core.model.TradeSide

private sealed interface AssetSheetState {
    data object EditAsset : AssetSheetState
    data object Price : AssetSheetState
    data class EditTrade(val trade: Trade?, val side: TradeSide) : AssetSheetState
}

@Composable
internal fun AssetEntry(onBack: () -> Unit, viewModel: AssetViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<AssetSheetState?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    val h = state.holding
    val now = rememberNow()

    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 48.dp),
    ) {
        item {
            ScreenHeader(
                title = h?.asset?.ticker?.uppercase() ?: "",
                subtitle = h?.let { "${it.asset.name} · ${kindLabel(it.asset.kind)}" },
                onBack = onBack,
            ) {
                RoundIconButton(Icons.Rounded.Edit, "Editar ativo", { sheet = AssetSheetState.EditAsset }, tint = LastroColors.Muted)
                Spacer(Modifier.width(8.dp))
                RoundIconButton(Icons.Rounded.DeleteOutline, "Excluir ativo", { confirmDelete = true }, tint = LastroColors.Expense)
            }
        }
        if (h != null) {
            item {
                LaunchedEffect(h.asset.ticker, h.asset.kind) { viewModel.ensureHistory(h.asset) }
                Column(Modifier.padding(horizontal = 20.dp)) {
                    QuoteCard(
                        state = state,
                        now = now,
                        onRange = { viewModel.setRange(h.asset, it) },
                        onRefresh = viewModel::refreshQuote,
                        onManualPrice = { sheet = AssetSheetState.Price },
                    )
                    Spacer(Modifier.height(12.dp))
                    LastroCard(Modifier.fillMaxWidth()) {
                        Text("SUA POSIÇÃO", style = LastroType.Overline, color = LastroColors.Muted)
                        Spacer(Modifier.height(6.dp))
                        MoneyText(h.marketValue, style = LastroType.Amount, color = LastroColors.Ink, animate = true)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MoneyText(h.result, signed = true, style = LastroType.FigureSmall, color = changeColor(h.result))
                            Text("  ${Format.percent(h.resultPct)} desde a compra", style = LastroType.FigureSmall, color = changeColor(h.result))
                        }
                        Spacer(Modifier.height(16.dp))
                        Row {
                            Stat("Quantidade", Modifier.weight(1f)) { Text(Format.quantity(h.quantity), style = LastroType.Figure, color = LastroColors.Ink) }
                            Stat("Preço médio", Modifier.weight(1f)) { MoneyText(h.averagePrice) }
                            Stat("Hoje", Modifier.weight(1f)) {
                                val d = state.row?.dayChange
                                if (d != null) MoneyText(d, signed = true, color = changeColor(d))
                                else Text("—", style = LastroType.Figure, color = LastroColors.Faint)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row {
                            Stat("Investido", Modifier.weight(1f)) { MoneyText(h.invested) }
                            Stat("Proventos", Modifier.weight(1f)) { MoneyText(h.income, color = LastroColors.Income) }
                            Stat("Realizado", Modifier.weight(1f)) { MoneyText(h.realized, signed = true, color = changeColor(h.realized)) }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton("Comprar", { sheet = AssetSheetState.EditTrade(null, TradeSide.BUY) }, Modifier.weight(1f))
                        SecondaryButton("Vender", { sheet = AssetSheetState.EditTrade(null, TradeSide.SELL) }, Modifier.weight(1f))
                        SecondaryButton("Provento", { sheet = AssetSheetState.EditTrade(null, TradeSide.INCOME) }, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("Movimentações", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                    Spacer(Modifier.height(4.dp))
                }
            }
            items(state.trades, key = { it.id }) { t ->
                val (label, icon, color) = when (t.side) {
                    TradeSide.BUY -> Triple("Compra", Icons.Rounded.ArrowDownward, LastroColors.Income)
                    TradeSide.SELL -> Triple("Venda", Icons.Rounded.ArrowUpward, LastroColors.Expense)
                    TradeSide.INCOME -> Triple("Provento", Icons.Rounded.Payments, LastroColors.Accent)
                }
                LedgerRow(
                    icon = icon,
                    iconColor = color,
                    title = label,
                    subtitle = if (t.side == TradeSide.INCOME) Format.fullDate(t.epochDay)
                    else "${Format.quantity(t.quantity)} × ${Format.money(t.unitPrice)} · ${Format.shortDate(t.epochDay)}",
                    onClick = { sheet = AssetSheetState.EditTrade(t, t.side) },
                ) {
                    val total = Math.round(t.quantity * t.unitPrice)
                    MoneyText(total, color = LastroColors.Ink)
                }
            }
        }
    }

    when (val s = sheet) {
        AssetSheetState.EditAsset -> if (h != null) {
            AssetSheet(
                asset = h.asset,
                onSave = { viewModel.saveAsset(it); sheet = null },
                onDismiss = { sheet = null },
                lookup = viewModel::lookup,
            )
        }
        AssetSheetState.Price -> if (h != null) {
            PriceSheet(current = h.asset.currentPrice, onSave = { viewModel.updatePrice(it); sheet = null }, onDismiss = { sheet = null })
        }
        is AssetSheetState.EditTrade -> TradeSheet(
            trade = s.trade,
            side = s.side,
            maxSell = h?.quantity ?: 0.0,
            onSave = { viewModel.saveTrade(it); sheet = null },
            onDelete = { viewModel.deleteTrade(it); sheet = null },
            onDismiss = { sheet = null },
        )
        null -> Unit
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Excluir ativo?",
            text = "O ativo e todas as movimentações dele serão apagados.",
            confirmLabel = "Excluir",
            onConfirm = { confirmDelete = false; viewModel.deleteAsset() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun QuoteCard(
    state: AssetUiState,
    now: Long,
    onRange: (QuoteRange) -> Unit,
    onRefresh: () -> Unit,
    onManualPrice: () -> Unit,
) {
    val h = state.holding ?: return
    val asset = h.asset
    val live = asset.kind.isQuotable
    val quote = state.row?.quote
    LastroCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("COTAÇÃO", style = LastroType.Overline, color = LastroColors.Muted, modifier = Modifier.weight(1f))
            if (quote != null) {
                LiveDot(LastroColors.Income, pulsing = !state.refreshing)
                Spacer(Modifier.width(4.dp))
                Text(quote.symbol, style = LastroType.Overline, color = LastroColors.Muted)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MoneyText(asset.currentPrice, style = LastroType.Hero, color = LastroColors.Ink, animate = true, reveal = true)
            Spacer(Modifier.width(10.dp))
            if (quote?.dayChangePct != null) ChangeBadge(quote.dayChangePct, quote.dayChangePerUnit)
        }
        if (live) {
            Spacer(Modifier.height(14.dp))
            val values = state.history
            val up = values == null || values.size < 2 || values.last() >= values.first()
            Box(Modifier.fillMaxWidth().height(130.dp), contentAlignment = Alignment.Center) {
                when {
                    values != null && values.size >= 2 -> Sparkline(values, if (up) LastroColors.Income else LastroColors.Expense, Modifier.fillMaxSize())
                    state.historyLoading -> Text("Carregando gráfico…", style = MaterialTheme.typography.bodySmall, color = LastroColors.Faint)
                    else -> Text("Gráfico indisponível agora", style = MaterialTheme.typography.bodySmall, color = LastroColors.Faint)
                }
            }
            if (values != null && values.size >= 2) {
                val change = values.last() - values.first()
                Text(
                    "${Format.percent(change.toFloat() / values.first().coerceAtLeast(1))} em ${rangeLabel(state.range)}",
                    style = LastroType.FigureSmall,
                    color = changeColor(change),
                )
            }
            Spacer(Modifier.height(12.dp))
            Segmented(QuoteRange.entries.map { it.label }, state.range.ordinal, { onRange(QuoteRange.entries[it]) })
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    state.refreshing -> "Atualizando…"
                    state.row?.failed == true -> "Não achamos cotação para este código. Use o preço manual."
                    quote != null -> "${quote.source} · atualizado ${relativeTime(quote.fetchedAtMillis, now)}"
                    asset.priceUpdatedEpochDay != null -> "Preço informado em ${Format.shortDate(asset.priceUpdatedEpochDay!!)}"
                    else -> "Preço ainda não atualizado"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (state.row?.failed == true) LastroColors.Warning else LastroColors.Faint,
                modifier = Modifier.weight(1f),
            )
            if (live) {
                RefreshButton(state.refreshing, onRefresh)
                Spacer(Modifier.width(8.dp))
            }
            RoundIconButton(Icons.Rounded.Edit, "Informar preço à mão", onManualPrice, tint = LastroColors.Muted)
        }
    }
}

private fun rangeLabel(r: QuoteRange) = when (r) {
    QuoteRange.MONTH -> "1 mês"
    QuoteRange.SEMESTER -> "6 meses"
    QuoteRange.YEAR -> "1 ano"
    QuoteRange.FIVE_YEARS -> "5 anos"
}
