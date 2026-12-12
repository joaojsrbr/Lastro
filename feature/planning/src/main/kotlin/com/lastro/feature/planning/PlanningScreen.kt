package com.lastro.feature.planning

import com.lastro.core.designsystem.component.RoundIconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.CategoryGlyph
import com.lastro.core.designsystem.component.EmptyState
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.LastroIcons
import com.lastro.core.designsystem.component.LastroSwitch
import com.lastro.core.designsystem.component.LedgerRow
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.ProgressLine
import com.lastro.core.designsystem.component.ProgressRing
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.Segmented
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.model.Budget
import com.lastro.core.model.Frequency
import com.lastro.core.model.Goal
import com.lastro.core.model.Recurring
import com.lastro.core.model.TransactionType

private sealed interface PlanSheet {
    data class EditBudget(val budget: Budget?) : PlanSheet
    data class EditGoal(val goal: Goal?) : PlanSheet
    data class Deposit(val goal: Goal) : PlanSheet
    data class EditRecurring(val recurring: Recurring?) : PlanSheet
}

@Composable
internal fun PlanningEntry(viewModel: PlanningViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf<PlanSheet?>(null) }

    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 150.dp),
    ) {
        item {
            ScreenHeader(title = "Planos", subtitle = "Orçamentos, metas e contas fixas") {
                RoundIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Adicionar",
                    tint = LastroColors.OnAccent,
                    background = LastroColors.Accent,
                    onClick = {
                        sheet = when (tab) {
                            0 -> PlanSheet.EditBudget(null)
                            1 -> PlanSheet.EditGoal(null)
                            else -> PlanSheet.EditRecurring(null)
                        }
                    },
                )
            }
            Segmented(
                options = listOf("Orçamentos", "Metas", "Recorrentes"),
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(16.dp))
        }

        when (tab) {
            0 -> {
                if (state.budgets.isNotEmpty()) {
                    item { BudgetSummary(state) }
                }
                items(state.budgets, key = { "b-${it.budget.id}" }) { line ->
                    BudgetRow(line, state.monthProgress) { sheet = PlanSheet.EditBudget(line.budget) }
                }
                if (!state.loading && state.budgets.isEmpty()) {
                    item {
                        EmptyState(
                            "Sem orçamentos",
                            "Defina um teto mensal por categoria e acompanhe o ritmo de gasto ao longo do mês.",
                            action = "Criar orçamento",
                            onAction = { sheet = PlanSheet.EditBudget(null) },
                        )
                    }
                }
            }
            1 -> {
                items(state.goals, key = { "g-${it.id}" }) { goal ->
                    GoalCard(goal, onEdit = { sheet = PlanSheet.EditGoal(goal) }, onDeposit = { sheet = PlanSheet.Deposit(goal) })
                }
                if (!state.loading && state.goals.isEmpty()) {
                    item {
                        EmptyState(
                            "Nenhuma meta",
                            "Reserva de emergência, viagem, um PC novo: dê um nome, um valor e acompanhe.",
                            action = "Criar meta",
                            onAction = { sheet = PlanSheet.EditGoal(null) },
                        )
                    }
                }
            }
            else -> {
                if (state.recurring.isNotEmpty()) {
                    item {
                        LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                            Text("Custo fixo mensal estimado", style = LastroType.Caption, color = LastroColors.Muted)
                            MoneyText(state.monthlyRecurringExpense, style = LastroType.Amount, color = LastroColors.Ink)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                items(state.recurring, key = { "r-${it.id}" }) { r ->
                    val cat = state.categories.firstOrNull { it.id == r.categoryId }
                    LedgerRow(
                        icon = if (r.type == TransactionType.TRANSFER) LastroIcons.Transfer else cat?.let { LastroIcons.category(it.icon) } ?: Icons.Rounded.Repeat,
                        iconColor = cat?.let { Color(it.color) } ?: LastroColors.Muted,
                        title = r.name,
                        subtitle = "${frequencyLabel(r.frequency)} · próxima ${Format.shortDate(r.nextEpochDay)}" + if (!r.active) " · pausada" else "",
                        onClick = { sheet = PlanSheet.EditRecurring(r) },
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            MoneyText(
                                if (r.type == TransactionType.EXPENSE) -r.amount else r.amount,
                                signed = r.type == TransactionType.INCOME,
                                color = if (r.active) LastroColors.Ink else LastroColors.Faint,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        LastroSwitch(checked = r.active, onCheckedChange = { viewModel.toggleRecurring(r) })
                    }
                }
                if (!state.loading && state.recurring.isEmpty()) {
                    item {
                        EmptyState(
                            "Nada recorrente",
                            "Aluguel, salário, streaming: cadastre uma vez e o Lastro lança sozinho na data.",
                            action = "Adicionar recorrência",
                            onAction = { sheet = PlanSheet.EditRecurring(null) },
                        )
                    }
                }
            }
        }
    }

    when (val s = sheet) {
        is PlanSheet.EditBudget -> BudgetSheet(
            budget = s.budget,
            available = state.expenseCategoriesWithoutBudget,
            allCategories = state.categories,
            onSave = { viewModel.saveBudget(it); sheet = null },
            onDelete = { viewModel.deleteBudget(it); sheet = null },
            onDismiss = { sheet = null },
        )
        is PlanSheet.EditGoal -> GoalSheet(
            goal = s.goal,
            onSave = { viewModel.saveGoal(it); sheet = null },
            onDelete = { viewModel.deleteGoal(it); sheet = null },
            onDismiss = { sheet = null },
        )
        is PlanSheet.Deposit -> DepositSheet(
            goal = s.goal,
            onConfirm = { cents -> viewModel.deposit(s.goal, cents); sheet = null },
            onDismiss = { sheet = null },
        )
        is PlanSheet.EditRecurring -> RecurringSheet(
            recurring = s.recurring,
            accounts = state.accounts,
            categories = state.categories,
            onSave = { viewModel.saveRecurring(it); sheet = null },
            onDelete = { viewModel.deleteRecurring(it); sheet = null },
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun BudgetSummary(state: PlanningUiState) {
    val fraction = if (state.totalLimit > 0) state.totalSpent.toFloat() / state.totalLimit else 0f
    LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text("Gasto nas categorias orçadas", style = LastroType.Caption, color = LastroColors.Muted)
        Row(verticalAlignment = Alignment.Bottom) {
            MoneyText(state.totalSpent, style = LastroType.Amount, color = LastroColors.Ink)
            Spacer(Modifier.width(8.dp))
            Text("de ", style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted, modifier = Modifier.padding(bottom = 4.dp))
            MoneyText(state.totalLimit, color = LastroColors.Muted, modifier = Modifier.padding(bottom = 3.dp))
        }
        Spacer(Modifier.height(12.dp))
        ProgressLine(fraction, LastroColors.Accent)
        Spacer(Modifier.height(8.dp))
        val pace = fraction - state.monthProgress
        Text(
            when {
                fraction > 1f -> "Orçamento estourado este mês."
                pace > 0.1f -> "Ritmo acima do esperado para o dia ${java.time.LocalDate.now().dayOfMonth}."
                else -> "Dentro do ritmo: ${Format.percent(state.monthProgress, signed = false)} do mês já passou."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (fraction > 1f || pace > 0.1f) LastroColors.Warning else LastroColors.Muted,
        )
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun BudgetRow(line: BudgetLine, monthProgress: Float, onClick: () -> Unit) {
    val color = Color(line.category.color)
    LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryGlyph(LastroIcons.category(line.category.icon), color, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(line.category.name, style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                Text(
                    if (line.remaining >= 0) "Restam ${Format.money(line.remaining)}" else "Passou ${Format.money(-line.remaining)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (line.remaining >= 0) LastroColors.Muted else LastroColors.Expense,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(line.spent, color = LastroColors.Ink)
                MoneyText(line.budget.monthlyLimit, style = LastroType.FigureSmall, color = LastroColors.Faint)
            }
        }
        Spacer(Modifier.height(12.dp))
        ProgressLine(line.fraction, if (line.fraction > monthProgress + 0.1f) LastroColors.Warning else color)
    }
}

@Composable
private fun GoalCard(goal: Goal, onEdit: () -> Unit, onDeposit: () -> Unit) {
    val color = Color(goal.color)
    val fraction = if (goal.target > 0) goal.saved.toFloat() / goal.target else 0f
    LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), onClick = onEdit) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                ProgressRing(fraction, color, size = 64.dp)
                Text(Format.percent(fraction, signed = false), style = LastroType.FigureSmall, color = LastroColors.Ink)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MoneyText(goal.saved, color = color)
                    Text("  /  ", color = LastroColors.Faint, style = LastroType.FigureSmall)
                    MoneyText(goal.target, color = LastroColors.Muted, style = LastroType.FigureSmall)
                }
                val deadline = goal.deadlineEpochDay
                if (deadline != null) {
                    val months = java.time.Period.between(java.time.LocalDate.now(), java.time.LocalDate.ofEpochDay(deadline)).toTotalMonths()
                    val missing = (goal.target - goal.saved).coerceAtLeast(0)
                    val perMonth = if (months > 0) missing / months else missing
                    Text(
                        if (missing == 0L) "Meta atingida" else "Até ${Format.shortDate(deadline)} · ${Format.money(perMonth)}/mês",
                        style = MaterialTheme.typography.bodySmall,
                        color = LastroColors.Muted,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        com.lastro.core.designsystem.component.SecondaryButton("Movimentar", onDeposit, Modifier.fillMaxWidth())
    }
}

internal fun frequencyLabel(f: Frequency) = when (f) {
    Frequency.WEEKLY -> "Semanal"
    Frequency.MONTHLY -> "Mensal"
    Frequency.YEARLY -> "Anual"
}

@Suppress("unused")
private val spacing = Arrangement.spacedBy(8.dp)
