package com.lastro.core.data

import com.lastro.core.model.Account
import com.lastro.core.model.Budget
import com.lastro.core.model.Category
import com.lastro.core.model.Goal
import com.lastro.core.model.Recurring
import com.lastro.core.model.Transaction
import kotlinx.coroutines.flow.Flow

/** Fonte única de verdade para contas, categorias, lançamentos e planejamento. */
interface FinanceRepository {
    val accounts: Flow<List<Account>>
    val categories: Flow<List<Category>>
    val transactions: Flow<List<Transaction>>
    val recurring: Flow<List<Recurring>>
    val budgets: Flow<List<Budget>>
    val goals: Flow<List<Goal>>

    suspend fun upsertAccount(account: Account): Long
    suspend fun deleteAccount(id: Long)

    suspend fun upsertCategory(category: Category): Long
    suspend fun deleteCategory(id: Long)

    suspend fun getTransaction(id: Long): Transaction?
    suspend fun upsertTransaction(transaction: Transaction): Long
    suspend fun deleteTransaction(id: Long)

    /** Grava vários lançamentos de uma vez (ex.: todas as parcelas de uma compra). */
    suspend fun insertTransactions(transactions: List<Transaction>)

    /** Apaga todas as parcelas de uma compra parcelada. */
    suspend fun deleteInstallmentGroup(groupId: String)

    suspend fun upsertRecurring(recurring: Recurring): Long
    suspend fun deleteRecurring(id: Long)

    suspend fun upsertBudget(budget: Budget): Long
    suspend fun deleteBudget(id: Long)

    suspend fun upsertGoal(goal: Goal): Long
    suspend fun deleteGoal(id: Long)

    /** Cria categorias e uma conta padrão na primeira execução. */
    suspend fun seedDefaultsIfEmpty()

    /** Gera os lançamentos das recorrências vencidas até [todayEpochDay]. Retorna quantos criou. */
    suspend fun materializeRecurring(todayEpochDay: Long): Int
}
