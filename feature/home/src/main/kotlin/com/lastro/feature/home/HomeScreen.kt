package com.lastro.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.lastro.core.designsystem.component.LastroIcons
import com.lastro.core.designsystem.component.LedgerRow
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.SectionHeader
import com.lastro.core.designsystem.component.SecondaryButton
import com.lastro.core.designsystem.component.Slice
import com.lastro.core.designsystem.component.Sparkline
import com.lastro.core.designsystem.component.Stat
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.model.TransactionType
import com.lastro.core.model.todayEpochDay
import com.lastro.core.ui.TransactionRow
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun HomeEntry(
    onOpenTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenPortfolio: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onToggleHide = viewModel::toggleHideValues,
        onOpenTransaction = onOpenTransaction,
        onSeeAllTransactions = onSeeAllTransactions,
        onOpenReports = onOpenReports,
        onOpenPlanning = onOpenPlanning,
        onOpenPortfolio = onOpenPortfolio,
    )
}

@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onToggleHide: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenPortfolio: () -> Unit,
) {
    val today = todayEpochDay()
    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 120.dp),
    ) {
        // ---- Patrimônio -------------------------------------------------
        item {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp)) {
                Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        Format.dayHeader(today, today + 99).lowercase(Format.locale),
                        style = LastroType.FigureSmall,
                        color = LastroColors.Muted,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onToggleHide) {
                        Icon(
                            if (state.hideValues) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (state.hideValues) "Mostrar valores" else "Ocultar valores",
                            tint = LastroColors.Muted,
                        )
                    }
                }
                Text("Patrimônio", style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted, modifier = Modifier.padding(horizontal = 20.dp))
                MoneyText(state.netWorth, style = LastroType.Hero, color = LastroColors.Ink, modifier = Modifier.padding(horizontal = 20.dp))
                Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    MoneyText(
                        state.historyChange,
                        signed = true,
                        color = if (state.historyChange >= 0) LastroColors.Income else LastroColors.Expense,
                    )
                    Text("  em relação ao fim do mês passado", style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted)
                }
                if (state.history.size >= 2) {
                    Sparkline(
                        values = state.history,
                        color = LastroColors.Accent,
                        modifier = Modifier.fillMaxWidth().height(84.dp).padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // ---- Contas -----------------------------------------------------
        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                state.accounts.forEach { ab ->
                    LastroCard(Modifier.width(168.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(ab.account.color)))
                            Spacer(Modifier.width(8.dp))
                            Text(ab.account.name, style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(10.dp))
                        MoneyText(ab.balance, color = if (ab.balance < 0) LastroColors.Expense else LastroColors.Ink)
                    }
                }
                LastroCard(Modifier.width(168.dp), onClick = onOpenPortfolio) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(LastroColors.Accent))
                        Spacer(Modifier.width(8.dp))
                        Text("Investimentos", style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted)
                    }
                    Spacer(Modifier.height(10.dp))
                    MoneyText(state.portfolioValue, color = LastroColors.Ink)
                }
            }
        }

        // ---- Mês --------------------------------------------------------
        item {
            val monthName = Format.month(YearMonth.now())
            LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), onClick = onOpenReports) {
                Text(monthName, style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                Spacer(Modifier.height(12.dp))
                Row {
                    Stat("Entrou", Modifier.weight(1f)) { MoneyText(state.month.income, style = LastroType.Amount, color = LastroColors.Income) }
                    Stat("Saiu", Modifier.weight(1f)) { MoneyText(state.month.expense, style = LastroType.Amount, color = LastroColors.Expense) }
                }
                if (state.previousMonthExpense > 0) {
                    Spacer(Modifier.height(10.dp))
                    val day = LocalDate.now().dayOfMonth.toFloat()
                    val pace = state.month.expense.toFloat() / state.previousMonthExpense
                    Text(
                        "Até o dia ${day.toInt()}, você gastou ${Format.percent(pace, signed = false)} do total do mês passado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LastroColors.Muted,
                    )
                }
            }
        }

        // ---- Para onde foi ----------------------------------------------
        if (state.spending.isNotEmpty()) {
            item {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), onClick = onOpenReports) {
                    Text("Para onde foi", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(
                            slices = state.spending.map { Slice(it.amount.toFloat(), it.color) },
                            modifier = Modifier.size(132.dp),
                            thickness = 14.dp,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("gasto", style = LastroType.Caption, color = LastroColors.Muted)
                                Text(Format.compact(state.month.expense), style = LastroType.Figure, color = LastroColors.Ink)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val total = state.spending.sumOf { it.amount }.coerceAtLeast(1)
                            state.spending.forEach { s ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(s.color))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        s.category?.name ?: "Outros",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LastroColors.Ink,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(Format.percent(s.amount.toFloat() / total, signed = false), style = LastroType.FigureSmall, color = LastroColors.Muted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- Alertas de orçamento ---------------------------------------
        if (state.budgetAlerts.isNotEmpty()) {
            item {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), onClick = onOpenPlanning) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = LastroColors.Warning)
                        Spacer(Modifier.width(10.dp))
                        Text("Orçamentos no limite", style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                    }
                    Spacer(Modifier.height(8.dp))
                    state.budgetAlerts.take(3).forEach { a ->
                        Text(
                            "${a.category.name}: ${Format.percent(a.fraction, signed = false)} usado",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (a.fraction > 1f) LastroColors.Expense else LastroColors.Warning,
                        )
                    }
                }
            }
        }

        // ---- Próximos ---------------------------------------------------
        if (state.upcoming.isNotEmpty()) {
            item { SectionHeader("Próximos", Modifier.padding(horizontal = 20.dp), action = "Planos", onAction = onOpenPlanning) }
            items(state.upcoming, key = { "up-${it.id}" }) { r ->
                LedgerRow(
                    icon = if (r.type == TransactionType.TRANSFER) LastroIcons.Transfer else LastroIcons.category(null),
                    iconColor = LastroColors.Muted,
                    title = r.name,
                    subtitle = Format.dayHeader(r.nextEpochDay, today),
                ) {
                    MoneyText(if (r.type == TransactionType.EXPENSE) -r.amount else r.amount, signed = r.type == TransactionType.INCOME, color = LastroColors.Muted)
                }
            }
        }

        // ---- Recentes ---------------------------------------------------
        item { SectionHeader("Recentes", Modifier.padding(horizontal = 20.dp), action = "Ver extrato", onAction = onSeeAllTransactions) }
        if (state.recent.isEmpty() && !state.loading) {
            item {
                Text(
                    "Toque no + para registrar o primeiro lançamento.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LastroColors.Muted,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        items(state.recent, key = { "rec-${it.id}" }) { item ->
            TransactionRow(item, onClick = { onOpenTransaction(item.id) })
        }
        item {
            SecondaryButton(
                "Relatórios completos",
                onOpenReports,
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }
    }
}
