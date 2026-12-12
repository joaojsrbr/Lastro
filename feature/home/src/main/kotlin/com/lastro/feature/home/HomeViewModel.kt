package com.lastro.feature.home

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastro.core.data.FinanceRepository
import com.lastro.core.data.SettingsRepository
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.domain.Calculations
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

data class AccountBalance(val account: Account, val balance: Long)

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
)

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

        HomeUiState(
            loading = false,
            hideValues = prefs.hideValues,
            netWorth = o.netWorth,
            portfolioValue = o.portfolio.marketValue,
            history = history,
            historyChange = if (history.size >= 2) history.last() - history[history.size - 2] else 0,
            month = Calculations.monthSummary(o.transactions, now),
            previousMonthExpense = Calculations.monthSummary(o.transactions, now.minusMonths(1)).expense,
            accounts = o.accounts.filter { !it.archived }.map { AccountBalance(it, o.balances[it.id] ?: 0L) },
            spending = spending,
            upcoming = recurring.filter { it.active }.sortedBy { it.nextEpochDay }.take(3),
            recent = o.transactions.take(6).map { toItem(o, it) },
            budgetAlerts = alerts,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun toggleHideValues() {
        viewModelScope.launch {
            val current = settings.settings.first().hideValues
            settings.setHideValues(!current)
        }
    }
}
