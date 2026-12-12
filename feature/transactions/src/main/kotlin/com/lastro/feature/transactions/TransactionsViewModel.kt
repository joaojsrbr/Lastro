package com.lastro.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastro.core.ui.TxItem
import com.lastro.core.ui.toItem
import com.lastro.core.domain.Calculations
import com.lastro.core.domain.MonthSummary
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.domain.Overview
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType
import com.lastro.core.data.FinanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

enum class TxFilter(val label: String) { ALL("Tudo"), EXPENSE("Gastos"), INCOME("Receitas"), TRANSFER("Transferências") }

data class DayGroup(val epochDay: Long, val net: Long, val items: List<TxItem>)

data class TransactionsUiState(
    val loading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    val query: String = "",
    val filter: TxFilter = TxFilter.ALL,
    val summary: MonthSummary = MonthSummary(0, 0),
    val days: List<DayGroup> = emptyList(),
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    private val finance: FinanceRepository,
) : ViewModel() {

    /** Último lançamento apagado por gesto, guardado para o "Desfazer". */
    private var lastDeleted: Transaction? = null

    private val month = MutableStateFlow(YearMonth.now())
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(TxFilter.ALL)

    val state: StateFlow<TransactionsUiState> =
        combine(observeOverview(), month, query, filter) { overview, m, q, f -> build(overview, m, q, f) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun previousMonth() { month.value = month.value.minusMonths(1) }
    fun nextMonth() { month.value = month.value.plusMonths(1) }
    fun setQuery(value: String) { query.value = value }
    fun setFilter(value: TxFilter) { filter.value = value }

    fun delete(id: Long) {
        viewModelScope.launch {
            lastDeleted = finance.getTransaction(id)
            finance.deleteTransaction(id)
        }
    }

    fun undoDelete() {
        val t = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { finance.upsertTransaction(t) }
    }

    private fun build(o: Overview, m: YearMonth, q: String, f: TxFilter): TransactionsUiState {
        val searching = q.isNotBlank()
        val base: List<Transaction> = if (searching) o.transactions else Calculations.inMonth(o.transactions, m)
        val filtered = base.filter { t ->
            val typeOk = when (f) {
                TxFilter.ALL -> true
                TxFilter.EXPENSE -> t.type == TransactionType.EXPENSE
                TxFilter.INCOME -> t.type == TransactionType.INCOME
                TxFilter.TRANSFER -> t.type == TransactionType.TRANSFER
            }
            typeOk && (!searching || matches(o, t, q.trim()))
        }
        val days = filtered.groupBy { it.epochDay }
            .toSortedMap(compareByDescending { it })
            .map { (day, list) ->
                val items = list.map { toItem(o, it) }
                DayGroup(day, items.sumOf { if (it.type == TransactionType.TRANSFER) 0L else it.amount }, items)
            }
        return TransactionsUiState(
            loading = false,
            month = m,
            query = q,
            filter = f,
            summary = Calculations.monthSummary(o.transactions, m),
            days = days,
        )
    }

    private fun matches(o: Overview, t: Transaction, q: String): Boolean {
        val cat = t.categoryId?.let { o.categoryById[it]?.name }.orEmpty()
        val acc = o.accountById[t.accountId]?.name.orEmpty()
        return t.note.contains(q, ignoreCase = true) || cat.contains(q, ignoreCase = true) || acc.contains(q, ignoreCase = true)
    }
}

