package com.lastro.core.domain

import com.lastro.core.data.FinanceRepository
import com.lastro.core.data.InvestmentRepository
import com.lastro.core.model.Account
import com.lastro.core.model.Category
import com.lastro.core.model.Trade
import com.lastro.core.model.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** Visão consolidada usada por várias telas: saldos, carteira e patrimônio. */
data class Overview(
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val trades: List<Trade>,
    val balances: Map<Long, Long>,
    val portfolio: Portfolio,
) {
    val cash: Long get() = accounts.filter { !it.archived }.sumOf { balances[it.id] ?: 0L }
    val netWorth: Long get() = cash + portfolio.marketValue
    val categoryById: Map<Long, Category> by lazy { categories.associateBy { it.id } }
    val accountById: Map<Long, Account> by lazy { accounts.associateBy { it.id } }
}

class ObserveOverviewUseCase @Inject constructor(
    private val finance: FinanceRepository,
    private val investments: InvestmentRepository,
) {
    operator fun invoke(): Flow<Overview> = combine(
        finance.accounts,
        finance.categories,
        finance.transactions,
        investments.assets,
        investments.trades,
    ) { accounts, categories, transactions, assets, trades ->
        Overview(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            trades = trades,
            balances = Calculations.balances(accounts, transactions),
            portfolio = Calculations.portfolio(assets, trades),
        )
    }
}

/** Inicialização do app: dados padrão + recorrências vencidas. */
class StartupUseCase @Inject constructor(
    private val finance: FinanceRepository,
) {
    suspend operator fun invoke(todayEpochDay: Long) {
        finance.seedDefaultsIfEmpty()
        finance.materializeRecurring(todayEpochDay)
    }
}
