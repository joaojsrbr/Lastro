package com.lastro.feature.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lastro.core.data.FinanceRepository
import com.lastro.core.domain.CardSummary
import com.lastro.core.domain.CreditCards
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.model.Account
import com.lastro.core.model.todayEpochDay
import com.lastro.core.ui.TxItem
import com.lastro.core.ui.toItem
import com.lastro.feature.transactions.navigation.CardRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CardUiState(
    val loading: Boolean = true,
    val account: Account? = null,
    val summary: CardSummary? = null,
    /** Índice da fatura exibida em [CardSummary.invoices]. */
    val selected: Int = 0,
    val items: List<TxItem> = emptyList(),
    /** Saldo do cartão quando ainda não há fechamento/vencimento configurados. */
    val balance: Long = 0,
)

@HiltViewModel
class CardViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeOverview: ObserveOverviewUseCase,
    private val finance: FinanceRepository,
) : ViewModel() {

    private val accountId = savedStateHandle.toRoute<CardRoute>().accountId

    /** Fatura escolhida pelo usuário (por data de fechamento), ou null para a padrão. */
    private val chosenClosing = MutableStateFlow<Long?>(null)

    val state: StateFlow<CardUiState> = combine(observeOverview(), chosenClosing) { o, chosen ->
        val account = o.accountById[accountId] ?: return@combine CardUiState(loading = false)
        val summary = CreditCards.summary(account, o.transactions, todayEpochDay())
        if (summary == null) {
            return@combine CardUiState(loading = false, account = account, balance = o.balances[account.id] ?: 0L)
        }
        // Por padrão mostra a fatura a pagar; se não houver, a aberta.
        val default = summary.toPay ?: summary.current
        val index = summary.invoices.indexOfFirst { it.closingEpochDay == chosen }
            .takeIf { it >= 0 } ?: summary.invoices.indexOf(default)
        val invoice = summary.invoices[index]
        CardUiState(
            loading = false,
            account = account,
            summary = summary,
            selected = index,
            items = invoice.transactions.map { toItem(o, it) },
            balance = o.balances[account.id] ?: 0L,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CardUiState())

    fun select(index: Int) {
        val invoices = state.value.summary?.invoices ?: return
        invoices.getOrNull(index)?.let { chosenClosing.value = it.closingEpochDay }
    }

    fun saveSetup(closingDay: Int, dueDay: Int, creditLimit: Long) {
        val account = state.value.account ?: return
        viewModelScope.launch {
            finance.upsertAccount(account.copy(closingDay = closingDay, dueDay = dueDay, creditLimit = creditLimit))
        }
    }
}
