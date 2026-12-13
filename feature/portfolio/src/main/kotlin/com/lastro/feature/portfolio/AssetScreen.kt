package com.lastro.feature.portfolio

import com.lastro.core.data.isQuotable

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
import androidx.compose.ui.Modifier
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
                Column(Modifier.padding(horizontal = 20.dp)) {
                    MoneyText(h.marketValue, style = LastroType.Hero, color = LastroColors.Ink)
                    Row {
                        MoneyText(h.result, signed = true, color = if (h.result >= 0) LastroColors.Income else LastroColors.Expense)
                        Text(
                            "  ${Format.percent(h.resultPct)}",
                            style = LastroType.Figure,
                            color = if (h.result >= 0) LastroColors.Income else LastroColors.Expense,
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    LastroCard(Modifier.fillMaxWidth()) {
                        Row {
                            Stat("Quantidade", Modifier.weight(1f)) { Text(Format.quantity(h.quantity), style = LastroType.Figure, color = LastroColors.Ink) }
                            Stat("Preço médio", Modifier.weight(1f)) { MoneyText(h.averagePrice) }
                            Stat("Cotação", Modifier.weight(1f)) { MoneyText(h.asset.currentPrice) }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row {
                            Stat("Investido", Modifier.weight(1f)) { MoneyText(h.invested) }
                            Stat("Proventos", Modifier.weight(1f)) { MoneyText(h.income, color = LastroColors.Income) }
                            Stat("Realizado", Modifier.weight(1f)) { MoneyText(h.realized, signed = true) }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            h.asset.priceUpdatedEpochDay?.let { "Cotação atualizada em ${Format.shortDate(it)}" } ?: "Cotação ainda não atualizada",
                            style = MaterialTheme.typography.bodySmall,
                            color = LastroColors.Faint,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    if (h.asset.kind.isQuotable) {
                        val change = state.changePct
                        Text(
                            when {
                                state.fetching -> "Buscando cotação ao vivo…"
                                state.fetchError != null -> state.fetchError!!
                                change != null -> "Ao vivo · ${Format.percent(change.toFloat())} hoje"
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                state.fetchError != null -> LastroColors.Expense
                                change != null && change < 0 -> LastroColors.Expense
                                change != null -> LastroColors.Income
                                else -> LastroColors.Muted
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Cotação ao vivo", { viewModel.fetchLive() }, Modifier.weight(1f))
                            SecondaryButton("Digitar preço", { sheet = AssetSheetState.Price }, Modifier.weight(1f))
                        }
                    } else {
                        SecondaryButton("Atualizar cotação", { sheet = AssetSheetState.Price }, Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(10.dp))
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
            AssetSheet(asset = h.asset, onSave = { viewModel.saveAsset(it); sheet = null }, onDismiss = { sheet = null })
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
