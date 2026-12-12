package com.lastro.feature.reports

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.BarGroup
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.domain.Calculations
import com.lastro.core.domain.MonthSummary
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.model.Category
import com.lastro.core.model.TransactionType
import com.lastro.core.ui.TxItem
import com.lastro.core.ui.toItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

data class CategoryLine(val category: Category?, val amount: Long, val share: Float, val color: Color, val previous: Long)

data class ReportsUiState(
    val loading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val summary: MonthSummary = MonthSummary(0, 0),
    val bars: List<BarGroup> = emptyList(),
    val averageExpense: Long = 0,
    val categories: List<CategoryLine> = emptyList(),
    val netWorth: List<Long> = emptyList(),
    val netWorthLabels: List<String> = emptyList(),
    val biggest: List<TxItem> = emptyList(),
)

@HiltViewModel
class ReportsViewModel @Inject constructor(observeOverview: ObserveOverviewUseCase) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    val state: StateFlow<ReportsUiState> = combine(observeOverview(), month) { o, m ->
        val six = Calculations.lastMonths(o.transactions, 6, m)
        val prev = Calculations.expensesByCategory(o.transactions, m.minusMonths(1)).toMap()
        val current = Calculations.expensesByCategory(o.transactions, m)
        val total = current.sumOf { it.second }.coerceAtLeast(1)
        val nw = Calculations.netWorthHistory(o.accounts, o.transactions, o.trades, o.portfolio.marketValue, 12, YearMonth.now())
        ReportsUiState(
            loading = false,
            month = m,
            summary = Calculations.monthSummary(o.transactions, m),
            bars = six.map { (ym, s) -> BarGroup(Format.monthShort(ym), s.income, s.expense) },
            averageExpense = six.map { it.second.expense }.average().toLong(),
            categories = current.map { (id, amount) ->
                val cat = id?.let { o.categoryById[it] }
                CategoryLine(cat, amount, amount.toFloat() / total, cat?.let { Color(it.color) } ?: LastroColors.Muted, prev[id] ?: 0L)
            },
            netWorth = nw.map { it.second },
            netWorthLabels = nw.map { Format.monthShort(it.first) },
            biggest = Calculations.inMonth(o.transactions, m)
                .filter { it.type == TransactionType.EXPENSE }
                .sortedByDescending { it.amount }
                .take(5)
                .map { toItem(o, it) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun previous() { month.value = month.value.minusMonths(1) }
    fun next() { month.value = month.value.plusMonths(1) }
}
