package com.lastro.feature.reports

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.DonutChart
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.MonthBars
import com.lastro.core.designsystem.component.ProgressLine
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.SectionHeader
import com.lastro.core.designsystem.component.Slice
import com.lastro.core.designsystem.component.Sparkline
import com.lastro.core.designsystem.component.Stat
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.ui.MonthSwitcher
import com.lastro.core.ui.TransactionRow

@Composable
internal fun ReportsEntry(
    onBack: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    viewModel: ReportsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 48.dp),
    ) {
        item { ScreenHeader("Relatórios", onBack = onBack) }
        item { MonthSwitcher(state.month, viewModel::previous, viewModel::next) }

        // Resumo + taxa de poupança
        item {
            LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row {
                    Stat("Receitas", Modifier.weight(1f)) { MoneyText(state.summary.income, color = LastroColors.Income) }
                    Stat("Despesas", Modifier.weight(1f)) { MoneyText(state.summary.expense, color = LastroColors.Expense) }
                    Stat("Sobrou", Modifier.weight(1f)) { MoneyText(state.summary.net, signed = true) }
                }
                val rate = state.summary.savingsRate
                if (rate != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Taxa de poupança: ${Format.percent(rate, signed = false)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (rate >= 0.2f) LastroColors.Income else LastroColors.Muted,
                    )
                    Spacer(Modifier.height(6.dp))
                    ProgressLine(rate.coerceAtLeast(0f), LastroColors.Income)
                }
            }
        }

        // Entradas x saídas — 6 meses
        item {
            LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Últimos 6 meses", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)) {
                    Legend(LastroColors.Income, "Entradas")
                    Spacer(Modifier.width(14.dp))
                    Legend(LastroColors.Expense, "Saídas")
                    Spacer(Modifier.weight(1f))
                    Text("média ", style = MaterialTheme.typography.labelSmall, color = LastroColors.Muted)
                    MoneyText(state.averageExpense, style = LastroType.FigureSmall, color = LastroColors.Muted)
                }
                MonthBars(state.bars)
            }
        }

        // Categorias
        if (state.categories.isNotEmpty()) {
            item {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Despesas por categoria", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                    Spacer(Modifier.height(16.dp))
                    DonutChart(
                        slices = state.categories.map { Slice(it.amount.toFloat(), it.color) },
                        modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("total", style = LastroType.Caption, color = LastroColors.Muted)
                            MoneyText(state.summary.expense, style = LastroType.Figure, color = LastroColors.Ink)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        state.categories.forEach { line ->
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(line.color))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        line.category?.name ?: "Sem categoria",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = LastroColors.Ink,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    MoneyText(line.amount)
                                }
                                Spacer(Modifier.height(6.dp))
                                ProgressLine(line.share, line.color, height = 4.dp)
                                if (line.previous > 0) {
                                    val delta = (line.amount - line.previous).toFloat() / line.previous
                                    Text(
                                        "${Format.percent(delta)} vs. mês anterior",
                                        style = LastroType.FigureSmall,
                                        color = if (delta > 0) LastroColors.Expense else LastroColors.Income,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Patrimônio 12 meses
        if (state.netWorth.size >= 2) {
            item {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("Patrimônio · 12 meses", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                    Spacer(Modifier.height(4.dp))
                    MoneyText(state.netWorth.last(), style = LastroType.Amount, color = LastroColors.Ink)
                    Sparkline(state.netWorth, LastroColors.Accent, Modifier.fillMaxWidth().height(120.dp).padding(vertical = 10.dp))
                    Row {
                        Text(state.netWorthLabels.first(), style = LastroType.FigureSmall, color = LastroColors.Muted, modifier = Modifier.weight(1f))
                        Text(state.netWorthLabels.last(), style = LastroType.FigureSmall, color = LastroColors.Muted)
                    }
                }
            }
        }

        // Maiores gastos
        if (state.biggest.isNotEmpty()) {
            item { SectionHeader("Maiores gastos do mês", Modifier.padding(horizontal = 20.dp)) }
            items(state.biggest, key = { "big-${it.id}" }) { item ->
                TransactionRow(item, onClick = { onOpenTransaction(item.id) })
            }
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = LastroColors.Muted)
    }
}
