package com.lastro.core.domain

import com.lastro.core.model.Account
import com.lastro.core.model.AccountType
import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.Trade
import com.lastro.core.model.TradeSide
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType
import com.lastro.core.model.firstEpochDay
import com.lastro.core.model.lastEpochDay
import java.time.YearMonth
import kotlin.math.roundToLong

/*
 * Regras de negócio puras (sem Android), fáceis de testar.
 */

data class MonthSummary(val income: Long, val expense: Long) {
    val net: Long get() = income - expense
    /** Fração da receita que sobrou (0..1), ou null sem receita. */
    val savingsRate: Float? get() = if (income > 0) (net.toFloat() / income) else null
}

data class Holding(
    val asset: Asset,
    val quantity: Double,
    val averagePrice: Long,
    val invested: Long,
    val marketValue: Long,
    val income: Long,
    val realized: Long,
) {
    val result: Long get() = marketValue - invested
    val resultPct: Float get() = if (invested > 0) result.toFloat() / invested else 0f
}

data class Portfolio(
    val holdings: List<Holding>,
    val invested: Long,
    val marketValue: Long,
    val income: Long,
    val realized: Long,
    val allocation: Map<AssetKind, Long>,
) {
    val result: Long get() = marketValue - invested
    val resultPct: Float get() = if (invested > 0) result.toFloat() / invested else 0f
}

object Calculations {

    /** Saldo atual de cada conta: saldo inicial + entradas − saídas ± transferências. */
    fun balances(accounts: List<Account>, transactions: List<Transaction>): Map<Long, Long> {
        val map = accounts.associate { it.id to it.initialBalance }.toMutableMap()
        for (t in transactions) {
            when (t.type) {
                TransactionType.INCOME -> map[t.accountId] = (map[t.accountId] ?: 0L) + t.amount
                TransactionType.EXPENSE -> map[t.accountId] = (map[t.accountId] ?: 0L) - t.amount
                TransactionType.TRANSFER -> {
                    map[t.accountId] = (map[t.accountId] ?: 0L) - t.amount
                    val to = t.toAccountId
                    if (to != null) map[to] = (map[to] ?: 0L) + t.amount
                }
            }
        }
        return map
    }

    fun inMonth(transactions: List<Transaction>, month: YearMonth): List<Transaction> {
        val start = month.firstEpochDay()
        val end = month.lastEpochDay()
        return transactions.filter { it.epochDay in start..end }
    }

    fun monthSummary(transactions: List<Transaction>, month: YearMonth): MonthSummary {
        var income = 0L
        var expense = 0L
        for (t in inMonth(transactions, month)) {
            when (t.type) {
                TransactionType.INCOME -> income += t.amount
                TransactionType.EXPENSE -> expense += t.amount
                TransactionType.TRANSFER -> Unit
            }
        }
        return MonthSummary(income, expense)
    }

    /** Gastos por categoria no mês, do maior para o menor. Chave null = sem categoria. */
    fun expensesByCategory(transactions: List<Transaction>, month: YearMonth): List<Pair<Long?, Long>> =
        inMonth(transactions, month)
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .map { (cat, list) -> cat to list.sumOf { it.amount } }
            .sortedByDescending { it.second }

    fun lastMonths(transactions: List<Transaction>, count: Int, until: YearMonth): List<Pair<YearMonth, MonthSummary>> =
        (count - 1 downTo 0).map { back ->
            val m = until.minusMonths(back.toLong())
            m to monthSummary(transactions, m)
        }

    /** Posição de cada ativo com custo médio ponderado. */
    fun portfolio(assets: List<Asset>, trades: List<Trade>): Portfolio {
        val byAsset = trades.groupBy { it.assetId }
        val holdings = assets.map { asset ->
            var qty = 0.0
            var cost = 0.0 // custo total da posição em centavos
            var income = 0L
            var realized = 0L
            byAsset[asset.id].orEmpty().sortedWith(compareBy({ it.epochDay }, { it.id })).forEach { t ->
                when (t.side) {
                    TradeSide.BUY -> {
                        cost += t.quantity * t.unitPrice + t.fees
                        qty += t.quantity
                    }
                    TradeSide.SELL -> {
                        val avg = if (qty > 0) cost / qty else 0.0
                        val sold = minOf(t.quantity, qty)
                        realized += (sold * (t.unitPrice - avg) - t.fees).roundToLong()
                        cost -= avg * sold
                        qty -= sold
                    }
                    TradeSide.INCOME -> income += (t.quantity * t.unitPrice).roundToLong()
                }
            }
            if (qty < 1e-9) {
                qty = 0.0
                cost = 0.0
            }
            Holding(
                asset = asset,
                quantity = qty,
                averagePrice = if (qty > 0) (cost / qty).roundToLong() else 0,
                invested = cost.roundToLong(),
                marketValue = (qty * asset.currentPrice).roundToLong(),
                income = income,
                realized = realized,
            )
        }.sortedByDescending { it.marketValue }

        return Portfolio(
            holdings = holdings,
            invested = holdings.sumOf { it.invested },
            marketValue = holdings.sumOf { it.marketValue },
            income = holdings.sumOf { it.income },
            realized = holdings.sumOf { it.realized },
            allocation = holdings.filter { it.marketValue > 0 }
                .groupBy { it.asset.kind }
                .mapValues { (_, l) -> l.sumOf { it.marketValue } },
        )
    }

    /**
     * Patrimônio ao fim de cada mês: contas + valor investido (a custo) até a data.
     * O último ponto usa o valor de mercado atual da carteira.
     */
    fun netWorthHistory(
        accounts: List<Account>,
        transactions: List<Transaction>,
        trades: List<Trade>,
        currentPortfolioValue: Long,
        months: Int,
        until: YearMonth,
    ): List<Pair<YearMonth, Long>> {
        val initial = accounts.sumOf { it.initialBalance }
        return (months - 1 downTo 0).map { back ->
            val m = until.minusMonths(back.toLong())
            val end = m.lastEpochDay()
            val cash = initial + transactions.filter { it.epochDay <= end }.sumOf {
                when (it.type) {
                    TransactionType.INCOME -> it.amount
                    TransactionType.EXPENSE -> -it.amount
                    TransactionType.TRANSFER -> 0L
                }
            }
            val invested = if (back == 0) currentPortfolioValue else trades.filter { it.epochDay <= end }.sumOf {
                when (it.side) {
                    TradeSide.BUY -> (it.quantity * it.unitPrice).roundToLong() + it.fees
                    TradeSide.SELL -> -(it.quantity * it.unitPrice).roundToLong()
                    TradeSide.INCOME -> 0L
                }
            }.coerceAtLeast(0)
            m to (cash + invested)
        }
    }

    /** Cartão de crédito conta como dívida quando o saldo é negativo — já está no sinal. */
    fun isLiability(type: AccountType) = type == AccountType.CREDIT_CARD
}
