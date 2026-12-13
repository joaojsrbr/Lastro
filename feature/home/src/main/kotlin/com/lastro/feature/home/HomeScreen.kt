package com.lastro.feature.home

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.CategoryGlyph
import com.lastro.core.designsystem.component.DonutChart
import com.lastro.core.designsystem.component.EmptyState
import com.lastro.core.designsystem.component.HeroCard
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.LastroIcons
import com.lastro.core.designsystem.component.LedgerRow
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.SecondaryButton
import com.lastro.core.designsystem.component.ProgressLine
import com.lastro.core.designsystem.component.RoundIconButton
import com.lastro.core.designsystem.component.SectionHeader
import com.lastro.core.designsystem.component.Slice
import com.lastro.core.designsystem.component.Sparkline
import com.lastro.core.designsystem.component.enterAnimation
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.domain.InvoiceStatus
import com.lastro.core.model.AccountType
import com.lastro.core.model.TransactionType
import com.lastro.core.model.todayEpochDay
import com.lastro.core.ui.TransactionRow
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable
internal fun HomeEntry(
    onOpenTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onOpenCard: (Long) -> Unit,
    onOpenBackupSettings: () -> Unit,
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
        onOpenCard = onOpenCard,
        onOpenBackupSettings = onOpenBackupSettings,
        onSnoozeBackup = viewModel::snoozeBackupReminder,
    )
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Bom dia"
    in 12..17 -> "Boa tarde"
    else -> "Boa noite"
}

private fun accountIcon(type: AccountType): ImageVector = when (type) {
    AccountType.CHECKING -> Icons.Rounded.AccountBalance
    AccountType.SAVINGS -> Icons.Rounded.Savings
    AccountType.CREDIT_CARD -> Icons.Rounded.CreditCard
    AccountType.CASH -> Icons.Rounded.Payments
    AccountType.INVESTMENT -> Icons.Rounded.ShowChart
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
    onOpenCard: (Long) -> Unit,
    onOpenBackupSettings: () -> Unit = {},
    onSnoozeBackup: () -> Unit = {},
) {
    val today = todayEpochDay()
    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 150.dp),
    ) {
        // ---- Saudação ---------------------------------------------------
        item(key = "greet") {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp).enterAnimation(0, 12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        Format.fullDate(today).replaceFirstChar { it.uppercase() },
                        style = LastroType.Caption,
                        color = LastroColors.Muted,
                    )
                    Text("${greeting()}!", style = MaterialTheme.typography.headlineMedium, color = LastroColors.Ink)
                }
                RoundIconButton(
                    icon = if (state.hideValues) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (state.hideValues) "Mostrar valores" else "Ocultar valores",
                    onClick = onToggleHide,
                )
            }
        }

        // ---- Patrimônio (cartão-herói) ---------------------------------
        item(key = "hero") {
            HeroCard(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(1),
                onClick = onOpenReports,
            ) {
                Text("PATRIMÔNIO TOTAL", style = LastroType.Overline, color = Color.White.copy(alpha = 0.75f))
                Spacer(Modifier.height(6.dp))
                MoneyText(state.netWorth, style = LastroType.Hero, color = Color.White, animate = true)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val up = state.historyChange >= 0
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (up) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        MoneyText(state.historyChange, signed = true, style = LastroType.FigureSmall, color = Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("desde o mês passado", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
                }
                if (state.history.size >= 2) {
                    Sparkline(
                        values = state.history,
                        color = Color.White,
                        halo = LastroColors.HeroEnd,
                        modifier = Modifier.fillMaxWidth().height(76.dp).padding(top = 14.dp),
                    )
                }
            }
        }

        // ---- Entrou / Saiu ---------------------------------------------
        item(key = "month") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowCard("Entrou", state.month.income, LastroColors.Income, Icons.Rounded.SouthWest, Modifier.weight(1f), onOpenReports)
                FlowCard("Saiu", state.month.expense, LastroColors.Expense, Icons.Rounded.NorthEast, Modifier.weight(1f), onOpenReports)
            }
            if (state.previousMonthExpense > 0) {
                val pace = state.month.expense.toFloat() / state.previousMonthExpense
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).enterAnimation(3)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Ritmo de gastos em ${Format.month(YearMonth.now()).lowercase(Format.locale)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = LastroColors.Ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(Format.percent(pace, signed = false), style = LastroType.Figure, color = if (pace > 1f) LastroColors.Expense else LastroColors.Ink)
                    }
                    Spacer(Modifier.height(10.dp))
                    ProgressLine(pace, LastroColors.Accent)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Até o dia ${LocalDate.now().dayOfMonth}, você gastou ${Format.percent(pace, signed = false)} do total do mês passado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LastroColors.Muted,
                    )
                }
            }
        }

        // ---- Contas -----------------------------------------------------
        item(key = "accounts-h") { SectionHeader("Suas contas", Modifier.padding(horizontal = 20.dp)) }
        item(key = "accounts") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(state.accounts, key = { _, ab -> "acc-${ab.account.id}" }) { i, ab ->
                    val color = Color(ab.account.color)
                    val isCard = ab.account.type == AccountType.CREDIT_CARD
                    LastroCard(
                        Modifier.width(170.dp).enterAnimation(i, 0),
                        onClick = if (isCard) ({ onOpenCard(ab.account.id) }) else null,
                    ) {
                        CategoryGlyph(accountIcon(ab.account.type), color, size = 38.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(ab.account.name, style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        val card = ab.card
                        if (card != null) {
                            // No cartão, o que importa no dia a dia é a fatura atual.
                            MoneyText(card.current.total, color = LastroColors.Ink, animate = true)
                            Text(
                                "Fatura atual · vence ${Format.shortDate(card.current.dueEpochDay)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LastroColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            MoneyText(ab.balance, color = if (ab.balance < 0) LastroColors.Expense else LastroColors.Ink, animate = true)
                        }
                    }
                }
                item(key = "acc-portfolio") {
                    LastroCard(Modifier.width(170.dp).enterAnimation(state.accounts.size, 0), onClick = onOpenPortfolio) {
                        CategoryGlyph(Icons.Rounded.ShowChart, LastroColors.Accent, size = 38.dp)
                        Spacer(Modifier.height(14.dp))
                        Text("Investimentos", style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted)
                        Spacer(Modifier.height(2.dp))
                        MoneyText(state.portfolioValue, color = LastroColors.Ink, animate = true)
                    }
                }
            }
        }

        // ---- Para onde foi ----------------------------------------------
        if (state.spending.isNotEmpty()) {
            item(key = "spending") {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(4), onClick = onOpenReports) {
                    Text("Para onde foi", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(
                            slices = state.spending.map { Slice(it.amount.toFloat(), it.color) },
                            modifier = Modifier.size(128.dp),
                            thickness = 16.dp,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("gasto", style = LastroType.Caption, color = LastroColors.Muted)
                                Text(Format.compact(state.month.expense), style = LastroType.Figure, color = LastroColors.Ink)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val total = state.spending.sumOf { it.amount }.coerceAtLeast(1)
                            state.spending.forEach { s ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(s.color))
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

        // ---- Lembrete de backup ----------------------------------------
        state.backupReminder?.let { r ->
            item(key = "backup") {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(4)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryGlyph(Icons.Rounded.CloudOff, if (r.autoFailed) LastroColors.Expense else LastroColors.Warning, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (r.autoFailed) "O backup automático falhou" else "Faça um backup dos seus dados",
                                style = MaterialTheme.typography.titleSmall,
                                color = LastroColors.Ink,
                            )
                            Text(
                                when {
                                    r.autoFailed -> "A pasta escolhida não está mais acessível."
                                    r.daysSinceLast == null -> "Seus dados ficam só neste aparelho. Se ele for perdido, não há como recuperar."
                                    else -> "O último foi há ${r.daysSinceLast} dias. Com o backup automático, isso fica em dia sozinho."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = LastroColors.Muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("Agora não", onSnoozeBackup, Modifier.weight(1f), color = LastroColors.Muted)
                        PrimaryButton(if (r.autoFailed) "Corrigir" else "Configurar", onOpenBackupSettings, Modifier.weight(1f))
                    }
                }
            }
        }

        // ---- Faturas a pagar -------------------------------------------
        if (state.invoiceAlerts.isNotEmpty()) {
            item(key = "invoices") {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(4), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.invoiceAlerts.forEach { alert ->
                        val overdue = alert.invoice.status == InvoiceStatus.OVERDUE
                        val tint = if (overdue) LastroColors.Expense else LastroColors.Warning
                        LastroCard(Modifier.fillMaxWidth(), onClick = { onOpenCard(alert.account.id) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryGlyph(Icons.Rounded.CreditCard, tint, size = 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Fatura ${alert.account.name}", style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                                    Text(
                                        if (overdue) {
                                            "Venceu ${Format.dayHeader(alert.invoice.dueEpochDay, today).lowercase(Format.locale)}"
                                        } else {
                                            "Vence ${Format.dayHeader(alert.invoice.dueEpochDay, today).lowercase(Format.locale)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tint,
                                    )
                                }
                                MoneyText(alert.invoice.remaining, color = LastroColors.Ink)
                            }
                        }
                    }
                }
            }
        }

        // ---- Alertas de orçamento ---------------------------------------
        if (state.budgetAlerts.isNotEmpty()) {
            item(key = "alerts") {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(5), onClick = onOpenPlanning) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryGlyph(Icons.Rounded.WarningAmber, LastroColors.Warning, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Orçamentos no limite", style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                    }
                    Spacer(Modifier.height(12.dp))
                    state.budgetAlerts.take(3).forEach { a ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.category.name, style = MaterialTheme.typography.bodySmall, color = LastroColors.Ink, modifier = Modifier.weight(1f))
                            Text(
                                Format.percent(a.fraction, signed = false),
                                style = LastroType.FigureSmall,
                                color = if (a.fraction > 1f) LastroColors.Expense else LastroColors.Warning,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        ProgressLine(a.fraction, LastroColors.Warning, height = 6.dp)
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }

        // ---- Próximos ---------------------------------------------------
        if (state.upcoming.isNotEmpty()) {
            item(key = "upcoming") {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    SectionHeader("Próximos", action = "Planos", onAction = onOpenPlanning)
                    LastroCard(Modifier.fillMaxWidth().enterAnimation(0), contentPadding = PaddingValues(vertical = 6.dp)) {
                        state.upcoming.forEach { r ->
                            LedgerRow(
                                icon = if (r.type == TransactionType.TRANSFER) LastroIcons.Transfer else LastroIcons.category(null),
                                iconColor = LastroColors.Accent,
                                title = r.name,
                                subtitle = Format.dayHeader(r.nextEpochDay, today),
                            ) {
                                MoneyText(
                                    if (r.type == TransactionType.EXPENSE) -r.amount else r.amount,
                                    signed = r.type == TransactionType.INCOME,
                                    color = LastroColors.Muted,
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---- Recentes ---------------------------------------------------
        item(key = "recent") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionHeader("Recentes", action = "Ver extrato", onAction = onSeeAllTransactions)
                if (state.recent.isEmpty() && !state.loading) {
                    LastroCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                        EmptyState(
                            title = "Nenhum lançamento ainda",
                            body = "Toque no + para registrar seu primeiro gasto ou receita.",
                        )
                    }
                } else if (state.recent.isNotEmpty()) {
                    LastroCard(Modifier.fillMaxWidth().enterAnimation(0), contentPadding = PaddingValues(vertical = 6.dp)) {
                        state.recent.forEach { item ->
                            TransactionRow(item, onClick = { onOpenTransaction(item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowCard(
    label: String,
    cents: Long,
    color: Color,
    icon: ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    LastroCard(modifier, onClick = onClick, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted)
        }
        Spacer(Modifier.height(12.dp))
        MoneyText(cents, style = LastroType.Amount, color = LastroColors.Ink, animate = true)
    }
}
