package com.lastro.feature.home

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastro.core.data.FinanceRepository
import com.lastro.core.data.SettingsRepository
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.domain.Calculations
import com.lastro.core.domain.CardSummary
import com.lastro.core.domain.CreditCards
import com.lastro.core.domain.Invoice
import com.lastro.core.domain.InvoiceStatus
import com.lastro.core.model.todayEpochDay
import com.lastro.core.domain.MonthSummary
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.model.Account
import com.lastro.core.model.Category
import com.lastro.core.model.Recurring
import com.lastro.core.ui.TxItem
import com.lastro.core.ui.toItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class AccountBalance(val account: Account, val balance: Long, val card: CardSummary? = null)

/** Fatura fechada que vence logo (ou já venceu) e ainda tem saldo a pagar. */
data class InvoiceAlert(val account: Account, val invoice: Invoice)

data class CategorySpend(val category: Category?, val amount: Long, val color: Color)

data class BudgetAlert(val category: Category, val fraction: Float)

data class HomeUiState(
    val loading: Boolean = true,
    val hideValues: Boolean = false,
    val netWorth: Long = 0,
    val portfolioValue: Long = 0,
    val history: List<Long> = emptyList(),
    val historyChange: Long = 0,
    val month: MonthSummary = MonthSummary(0, 0),
    val previousMonthExpense: Long = 0,
    val accounts: List<AccountBalance> = emptyList(),
    val spending: List<CategorySpend> = emptyList(),
    val upcoming: List<Recurring> = emptyList(),
    val recent: List<TxItem> = emptyList(),
    val budgetAlerts: List<BudgetAlert> = emptyList(),
    val invoiceAlerts: List<InvoiceAlert> = emptyList(),
    val backupReminder: BackupReminder? = null,
)

/** Lembrete para fazer backup: nunca feito, antigo ou o automático falhando. */
data class BackupReminder(val daysSinceLast: Long?, val autoFailed: Boolean)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    finance: FinanceRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        observeOverview(),
        finance.recurring,
        finance.budgets,
        settings.settings,
    ) { o, recurring, budgets, prefs ->
        val now = YearMonth.now()
        val history = Calculations.netWorthHistory(o.accounts, o.transactions, o.trades, o.portfolio.marketValue, 12, now).map { it.second }
        val byCat = Calculations.expensesByCategory(o.transactions, now)
        val top = byCat.take(4).map { (id, amount) ->
            val cat = id?.let { o.categoryById[it] }
            CategorySpend(cat, amount, cat?.let { Color(it.color) } ?: LastroColors.Muted)
        }
        val rest = byCat.drop(4).sumOf { it.second }
        val spending = if (rest > 0) top + CategorySpend(null, rest, LastroColors.Faint) else top
        val spentMap = byCat.toMap()
        val alerts = budgets.mapNotNull { b ->
            val cat = o.categoryById[b.categoryId] ?: return@mapNotNull null
            val f = if (b.monthlyLimit > 0) (spentMap[b.categoryId] ?: 0L).toFloat() / b.monthlyLimit else 0f
            if (f >= 0.8f) BudgetAlert(cat, f) else null
        }.sortedByDescending { it.fraction }

        val today = todayEpochDay()
        val accounts = o.accounts.filter { !it.archived }.map {
            AccountBalance(it, o.balances[it.id] ?: 0L, CreditCards.summary(it, o.transactions, today))
        }
        val invoiceAlerts = accounts.mapNotNull { ab ->
            val due = ab.card?.toPay ?: return@mapNotNull null
            val soon = due.status == InvoiceStatus.OVERDUE || due.dueEpochDay - today <= INVOICE_ALERT_DAYS
            if (soon) InvoiceAlert(ab.account, due) else null
        }.sortedBy { it.invoice.dueEpochDay }

        val nowMillis = System.currentTimeMillis()
        val last = prefs.lastBackupMillis
        val stale = last == null || nowMillis - last > BACKUP_STALE_MS
        val snoozed = (prefs.backupReminderSnoozedUntil ?: 0L) > nowMillis
        val backupReminder = if (o.transactions.isNotEmpty() && !snoozed && (stale || prefs.autoBackupFailed)) {
            BackupReminder(last?.let { (nowMillis - it) / DAY_MS }, prefs.autoBackupEnabled && prefs.autoBackupFailed)
        } else {
            null
        }

        HomeUiState(
            loading = false,
            hideValues = prefs.hideValues,
            netWorth = o.netWorth,
            portfolioValue = o.portfolio.marketValue,
            history = history,
            historyChange = if (history.size >= 2) history.last() - history[history.size - 2] else 0,
            month = Calculations.monthSummary(o.transactions, now),
            previousMonthExpense = Calculations.monthSummary(o.transactions, now.minusMonths(1)).expense,
            accounts = accounts,
            spending = spending,
            upcoming = recurring.filter { it.active }.sortedBy { it.nextEpochDay }.take(3),
            // Parcelas futuras do cartão não são "recentes".
            recent = o.transactions.asSequence().filter { it.epochDay <= today }.take(6).map { toItem(o, it) }.toList(),
            budgetAlerts = alerts,
            invoiceAlerts = invoiceAlerts,
            backupReminder = backupReminder,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private companion object {
        /** Avisa da fatura a partir de 5 dias antes do vencimento. */
        const val INVOICE_ALERT_DAYS = 5
        const val DAY_MS = 24L * 60 * 60 * 1000
        /** Sem backup há mais de 7 dias, a tela inicial lembra. */
        const val BACKUP_STALE_MS = 7 * DAY_MS
    }

    /** "Agora não": volta a lembrar em 7 dias. */
    fun snoozeBackupReminder() {
        viewModelScope.launch { settings.snoozeBackupReminder(System.currentTimeMillis() + BACKUP_STALE_MS) }
    }

    fun toggleHideValues() {
        viewModelScope.launch {
            val current = settings.settings.first().hideValues
            settings.setHideValues(!current)
        }
    }
}
