package com.lastro.feature.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastro.core.data.FinanceRepository
import com.lastro.core.domain.Calculations
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.model.Account
import com.lastro.core.model.Budget
import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind
import com.lastro.core.model.Goal
import com.lastro.core.model.Recurring
import com.lastro.core.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class BudgetLine(val budget: Budget, val category: Category, val spent: Long) {
    val fraction: Float get() = if (budget.monthlyLimit > 0) spent.toFloat() / budget.monthlyLimit else 0f
    val remaining: Long get() = budget.monthlyLimit - spent
}

data class PlanningUiState(
    val loading: Boolean = true,
    val budgets: List<BudgetLine> = emptyList(),
    val totalLimit: Long = 0,
    val totalSpent: Long = 0,
    val goals: List<Goal> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    /** Fração do mês já decorrida, para comparar com o ritmo de gasto. */
    val monthProgress: Float = 0f,
) {
    val expenseCategoriesWithoutBudget: List<Category>
        get() = categories.filter { c -> c.kind == CategoryKind.EXPENSE && budgets.none { it.category.id == c.id } }
    val monthlyRecurringExpense: Long
        get() = recurring.filter { it.active && it.type == TransactionType.EXPENSE }.sumOf {
            when (it.frequency) {
                com.lastro.core.model.Frequency.WEEKLY -> it.amount * 52 / 12
                com.lastro.core.model.Frequency.MONTHLY -> it.amount
                com.lastro.core.model.Frequency.YEARLY -> it.amount / 12
            }
        }
}

@HiltViewModel
class PlanningViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    private val finance: FinanceRepository,
) : ViewModel() {

    val state: StateFlow<PlanningUiState> = combine(
        observeOverview(),
        finance.budgets,
        finance.goals,
        finance.recurring,
    ) { o, budgets, goals, recurring ->
        val month = YearMonth.now()
        val spentByCat = Calculations.expensesByCategory(o.transactions, month).toMap()
        val lines = budgets.mapNotNull { b ->
            val cat = o.categoryById[b.categoryId] ?: return@mapNotNull null
            BudgetLine(b, cat, spentByCat[b.categoryId] ?: 0L)
        }.sortedByDescending { it.fraction }
        val day = java.time.LocalDate.now().dayOfMonth
        PlanningUiState(
            loading = false,
            budgets = lines,
            totalLimit = lines.sumOf { it.budget.monthlyLimit },
            totalSpent = lines.sumOf { it.spent },
            goals = goals,
            recurring = recurring,
            accounts = o.accounts,
            categories = o.categories,
            monthProgress = day.toFloat() / month.lengthOfMonth(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanningUiState())

    fun saveBudget(budget: Budget) = viewModelScope.launch { finance.upsertBudget(budget) }
    fun deleteBudget(id: Long) = viewModelScope.launch { finance.deleteBudget(id) }

    fun saveGoal(goal: Goal) = viewModelScope.launch { finance.upsertGoal(goal) }
    fun deleteGoal(id: Long) = viewModelScope.launch { finance.deleteGoal(id) }
    fun deposit(goal: Goal, cents: Long) = viewModelScope.launch {
        finance.upsertGoal(goal.copy(saved = (goal.saved + cents).coerceAtLeast(0)))
    }

    fun saveRecurring(recurring: Recurring) = viewModelScope.launch { finance.upsertRecurring(recurring) }
    fun deleteRecurring(id: Long) = viewModelScope.launch { finance.deleteRecurring(id) }
    fun toggleRecurring(recurring: Recurring) = viewModelScope.launch {
        finance.upsertRecurring(recurring.copy(active = !recurring.active))
    }
}
