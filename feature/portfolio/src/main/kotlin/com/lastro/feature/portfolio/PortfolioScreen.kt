package com.lastro.feature.portfolio

import androidx.compose.foundation.lazy.itemsIndexed
import com.lastro.core.designsystem.component.enterAnimation
import com.lastro.core.designsystem.component.HeroCard
import com.lastro.core.designsystem.component.RoundIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.AllocationBar
import com.lastro.core.designsystem.component.EmptyState
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.Slice
import com.lastro.core.designsystem.component.Stat
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroFonts
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.designsystem.theme.LocalHideValues
import com.lastro.core.domain.Holding
import com.lastro.core.model.AssetKind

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
    AssetKind.STOCK -> Color(0xFF7FB7E8)
    AssetKind.REIT -> Color(0xFFB59CF0)
    AssetKind.ETF -> Color(0xFF6FCFC4)
    AssetKind.TREASURY -> Color(0xFFD9F26B)
    AssetKind.FIXED_INCOME -> Color(0xFF8FD3A6)
    AssetKind.CRYPTO -> Color(0xFFE9B872)
    AssetKind.OTHER -> Color(0xFF8E897D)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PortfolioEntry(onOpenAsset: (Long) -> Unit, viewModel: PortfolioViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    val p = state.portfolio

    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 150.dp),
    ) {
        item {
            ScreenHeader(
                title = "Carteira",
                subtitle = when {
                    state.refreshing -> "Atualizando cotações…"
                    state.refreshMessage != null -> state.refreshMessage
                    else -> "Ações, FIIs, Tesouro, renda fixa e cripto"
                },
            ) {
                if (p != null && p.holdings.isNotEmpty()) {
                    RoundIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar cotações",
                        onClick = { viewModel.refreshQuotes() },
                        tint = if (state.refreshing) LastroColors.Faint else LastroColors.Ink,
                    )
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
                        Text("VALOR DE MERCADO", style = LastroType.Overline, color = Color.White.copy(alpha = 0.75f))
                        Spacer(Modifier.height(6.dp))
                        MoneyText(p.marketValue, style = LastroType.Hero, color = Color.White, animate = true)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MoneyText(p.result, signed = true, style = LastroType.FigureSmall, color = Color.White)
                            if (!LocalHideValues.current) {
                                Text("  ·  " + Format.percent(p.resultPct), style = LastroType.FigureSmall, color = Color.White)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("resultado desde o custo", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Alocação", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                    Spacer(Modifier.height(10.dp))
                    val slices = p.allocation.entries.sortedByDescending { it.value }.map { Slice(it.value.toFloat(), kindColor(it.key)) }
                    AllocationBar(slices, height = 14.dp)
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        p.allocation.entries.sortedByDescending { it.value }.forEach { (kind, value) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(kindColor(kind)))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "${kindLabel(kind)} ${Format.percent(value.toFloat() / p.marketValue.coerceAtLeast(1), signed = false)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LastroColors.Muted,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    LastroCard(Modifier.fillMaxWidth().enterAnimation(1)) {
                        Row {
                            Stat("Investido", Modifier.weight(1f)) { MoneyText(p.invested) }
                            Stat("Proventos", Modifier.weight(1f)) { MoneyText(p.income, color = LastroColors.Income) }
                            Stat("Realizado", Modifier.weight(1f)) {
                                MoneyText(p.realized, signed = true, color = if (p.realized >= 0) LastroColors.Income else LastroColors.Expense)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Posições", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                    Spacer(Modifier.height(6.dp))
                }
            }
            itemsIndexed(p.holdings, key = { _, h -> h.asset.id }) { i, h ->
                Box(Modifier.enterAnimation(i + 2)) { HoldingRow(h, p.marketValue) { onOpenAsset(h.asset.id) } }
            }
        } else if (!state.loading) {
            item {
                EmptyState(
                    "Carteira vazia",
                    "Cadastre ações, FIIs, Tesouro, CDBs ou cripto e registre compras, vendas e proventos. O preço médio é calculado sozinho.",
                    action = "Adicionar ativo",
                    onAction = { adding = true },
                )
            }
        }
    }

    if (adding) {
        AssetSheet(asset = null, onSave = { viewModel.saveAsset(it); adding = false }, onDismiss = { adding = false })
    }
}

@Composable
private fun HoldingRow(h: Holding, total: Long, onClick: () -> Unit) {
    val color = kindColor(h.asset.kind)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                h.asset.ticker.take(4).uppercase(),
                style = LastroType.FigureSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                color = color,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(h.asset.ticker.uppercase(), style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
            Text(
                "${Format.quantity(h.quantity)} × ${Format.money(h.asset.currentPrice)} · ${Format.percent(h.marketValue.toFloat() / total.coerceAtLeast(1), signed = false)}",
                style = MaterialTheme.typography.bodySmall,
                color = LastroColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(h.marketValue, color = LastroColors.Ink)
            Text(
                Format.percent(h.resultPct),
                style = LastroType.FigureSmall,
                color = if (h.result >= 0) LastroColors.Income else LastroColors.Expense,
            )
        }
    }
}
