package com.lastro.core.data

import com.lastro.core.database.AccountDao
import com.lastro.core.database.BudgetDao
import com.lastro.core.database.CategoryDao
import com.lastro.core.database.DatabaseTransactor
import com.lastro.core.database.GoalDao
import com.lastro.core.database.RecurringDao
import com.lastro.core.database.TransactionDao
import com.lastro.core.database.asEntity
import com.lastro.core.database.asModel
import com.lastro.core.model.Account
import com.lastro.core.model.AccountType
import com.lastro.core.model.Budget
import com.lastro.core.model.Category
import com.lastro.core.model.Goal
import com.lastro.core.model.Recurring
import com.lastro.core.model.Transaction
import com.lastro.core.model.advance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class OfflineFinanceRepository @Inject constructor(
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val recurringDao: RecurringDao,
    private val budgetDao: BudgetDao,
    private val goalDao: GoalDao,
    private val transactor: DatabaseTransactor,
) : FinanceRepository {

    override val accounts: Flow<List<Account>> =
        accountDao.observeAll().map { list -> list.map { it.asModel() } }
    override val categories: Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.asModel() } }
    override val transactions: Flow<List<Transaction>> =
        transactionDao.observeAll().map { list -> list.map { it.asModel() } }
    override val recurring: Flow<List<Recurring>> =
        recurringDao.observeAll().map { list -> list.map { it.asModel() } }
    override val budgets: Flow<List<Budget>> =
        budgetDao.observeAll().map { list -> list.map { it.asModel() } }
    override val goals: Flow<List<Goal>> =
        goalDao.observeAll().map { list -> list.map { it.asModel() } }

    override suspend fun upsertAccount(account: Account): Long = accountDao.upsert(account.asEntity())

    override suspend fun deleteAccount(id: Long) {
        transactor.run {
            transactionDao.deleteByAccount(id)
            accountDao.delete(id)
        }
    }

    override suspend fun upsertCategory(category: Category): Long = categoryDao.upsert(category.asEntity())

    override suspend fun deleteCategory(id: Long) {
        transactor.run {
            transactionDao.clearCategory(id)
            budgetDao.deleteByCategory(id)
            categoryDao.delete(id)
        }
    }

    override suspend fun getTransaction(id: Long): Transaction? = transactionDao.get(id)?.asModel()

    override suspend fun upsertTransaction(transaction: Transaction): Long =
        transactionDao.upsert(transaction.asEntity())

    override suspend fun deleteTransaction(id: Long) = transactionDao.delete(id)

    override suspend fun insertTransactions(transactions: List<Transaction>) =
        transactionDao.upsertAll(transactions.map { it.asEntity() })

    override suspend fun deleteInstallmentGroup(groupId: String) = transactionDao.deleteInstallmentGroup(groupId)

    override suspend fun upsertRecurring(recurring: Recurring): Long = recurringDao.upsert(recurring.asEntity())

    override suspend fun deleteRecurring(id: Long) = recurringDao.delete(id)

    override suspend fun upsertBudget(budget: Budget): Long = budgetDao.upsert(budget.asEntity())

    override suspend fun deleteBudget(id: Long) = budgetDao.delete(id)

    override suspend fun upsertGoal(goal: Goal): Long = goalDao.upsert(goal.asEntity())

    override suspend fun deleteGoal(id: Long) = goalDao.delete(id)

    override suspend fun seedDefaultsIfEmpty() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(DefaultData.categories.map { it.asEntity() })
        }
        if (accountDao.count() == 0) {
            accountDao.upsert(
                Account(name = "Conta principal", type = AccountType.CHECKING, color = 0xFFD9F26BL).asEntity(),
            )
        }
    }

    override suspend fun materializeRecurring(todayEpochDay: Long): Int = transactor.run {
        var created = 0
        for (entity in recurringDao.due(todayEpochDay)) {
            val rec = entity.asModel()
            var next = rec.nextEpochDay
            var guard = 0
            while (next <= todayEpochDay && guard < 400) {
                transactionDao.upsert(
                    Transaction(
                        type = rec.type,
                        amount = rec.amount,
                        accountId = rec.accountId,
                        toAccountId = rec.toAccountId,
                        categoryId = rec.categoryId,
                        epochDay = next,
                        note = rec.name,
                        recurringId = rec.id,
                    ).asEntity(),
                )
                next = rec.frequency.advance(next)
                created++
                guard++
            }
            recurringDao.upsert(rec.copy(nextEpochDay = next).asEntity())
        }
        created
    }
}
