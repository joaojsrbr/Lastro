package com.lastro.feature.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lastro.core.designsystem.component.ChoiceGroup
import com.lastro.core.designsystem.component.ColorPicker
import com.lastro.core.designsystem.component.DateField
import com.lastro.core.designsystem.component.FieldLabel
import com.lastro.core.designsystem.component.LastroSheet
import com.lastro.core.designsystem.component.LastroSwitch
import com.lastro.core.designsystem.component.LastroTextField
import com.lastro.core.designsystem.component.MoneyField
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.Segmented
import com.lastro.core.designsystem.component.SecondaryButton
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.model.Account
import com.lastro.core.model.Budget
import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind
import com.lastro.core.model.Frequency
import com.lastro.core.model.Goal
import com.lastro.core.model.Recurring
import com.lastro.core.model.TransactionType
import com.lastro.core.model.todayEpochDay

@Composable
internal fun BudgetSheet(
    budget: Budget?,
    available: List<Category>,
    allCategories: List<Category>,
    onSave: (Budget) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = if (budget == null) available else allCategories.filter { it.id == budget.categoryId }
    var categoryId by remember { mutableStateOf(budget?.categoryId ?: options.firstOrNull()?.id) }
    var limit by remember { mutableLongStateOf(budget?.monthlyLimit ?: 0L) }

    LastroSheet(title = if (budget == null) "Novo orçamento" else "Editar orçamento", onDismiss = onDismiss) {
        if (options.isEmpty()) {
            Text("Todas as categorias de gasto já têm orçamento.", style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted)
        } else {
            FieldLabel("Categoria")
            ChoiceGroup(options = options, selected = options.firstOrNull { it.id == categoryId }, label = { it.name }, onSelect = { categoryId = it.id })
            MoneyField(cents = limit, onChange = { limit = it }, label = "Limite mensal")
        }
        val cat = categoryId
        PrimaryButton(
            "Salvar",
            onClick = { if (cat != null) onSave(Budget(id = budget?.id ?: 0, categoryId = cat, monthlyLimit = limit)) },
            enabled = cat != null && limit > 0,
            modifier = Modifier.fillMaxWidth(),
        )
        if (budget != null) {
            SecondaryButton("Remover orçamento", { onDelete(budget.id) }, Modifier.fillMaxWidth(), color = LastroColors.Expense)
        }
    }
}

@Composable
internal fun GoalSheet(
    goal: Goal?,
    onSave: (Goal) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(goal?.name ?: "") }
    var target by remember { mutableLongStateOf(goal?.target ?: 0L) }
    var saved by remember { mutableLongStateOf(goal?.saved ?: 0L) }
    var hasDeadline by remember { mutableStateOf(goal?.deadlineEpochDay != null) }
    var deadline by remember { mutableLongStateOf(goal?.deadlineEpochDay ?: (todayEpochDay() + 365)) }
    var color by remember { mutableLongStateOf(goal?.color ?: LastroColors.Palette[1]) }

    LastroSheet(title = if (goal == null) "Nova meta" else "Editar meta", onDismiss = onDismiss) {
        LastroTextField(name, { name = it.take(40) }, "Nome")
        MoneyField(target, { target = it }, "Valor alvo")
        MoneyField(saved, { saved = it }, "Já guardado")
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Definir prazo", style = MaterialTheme.typography.bodyLarge, color = LastroColors.Ink)
            LastroSwitch(hasDeadline) { hasDeadline = it }
        }
        if (hasDeadline) DateField(deadline, { deadline = it }, "Prazo")
        FieldLabel("Cor")
        ColorPicker(color, { color = it })
        PrimaryButton(
            "Salvar",
            onClick = {
                onSave(
                    Goal(
                        id = goal?.id ?: 0,
                        name = name.trim(),
                        target = target,
                        saved = saved,
                        deadlineEpochDay = if (hasDeadline) deadline else null,
                        color = color,
                    ),
                )
            },
            enabled = name.isNotBlank() && target > 0,
            modifier = Modifier.fillMaxWidth(),
        )
        if (goal != null) {
            SecondaryButton("Excluir meta", { onDelete(goal.id) }, Modifier.fillMaxWidth(), color = LastroColors.Expense)
        }
    }
}

@Composable
internal fun DepositSheet(goal: Goal, onConfirm: (Long) -> Unit, onDismiss: () -> Unit) {
    var amount by remember { mutableLongStateOf(0L) }
    LastroSheet(title = goal.name, onDismiss = onDismiss) {
        MoneyField(amount, { amount = it }, "Valor")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SecondaryButton("Retirar", { onConfirm(-amount) }, Modifier.weight(1f))
            PrimaryButton("Guardar", { onConfirm(amount) }, Modifier.weight(1f), enabled = amount > 0)
        }
    }
}

@Composable
internal fun RecurringSheet(
    recurring: Recurring?,
    accounts: List<Account>,
    categories: List<Category>,
    onSave: (Recurring) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER)
    var name by remember { mutableStateOf(recurring?.name ?: "") }
    var type by remember { mutableStateOf(recurring?.type ?: TransactionType.EXPENSE) }
    var amount by remember { mutableLongStateOf(recurring?.amount ?: 0L) }
    var accountId by remember { mutableStateOf(recurring?.accountId ?: accounts.firstOrNull()?.id) }
    var toAccountId by remember { mutableStateOf(recurring?.toAccountId) }
    var categoryId by remember { mutableStateOf(recurring?.categoryId) }
    var frequency by remember { mutableStateOf(recurring?.frequency ?: Frequency.MONTHLY) }
    var next by remember { mutableLongStateOf(recurring?.nextEpochDay ?: todayEpochDay()) }

    val kind = if (type == TransactionType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
    val cats = categories.filter { it.kind == kind }

    LastroSheet(title = if (recurring == null) "Nova recorrência" else "Editar recorrência", onDismiss = onDismiss) {
        Segmented(listOf("Gasto", "Receita", "Transf."), types.indexOf(type), { type = types[it]; categoryId = null })
        LastroTextField(name, { name = it.take(40) }, "Nome (ex.: Aluguel)")
        MoneyField(amount, { amount = it }, "Valor")
        FieldLabel(if (type == TransactionType.TRANSFER) "De" else "Conta")
        ChoiceGroup(accounts, accounts.firstOrNull { it.id == accountId }, { it.name }, { accountId = it.id })
        if (type == TransactionType.TRANSFER) {
            FieldLabel("Para")
            val targets = accounts.filter { it.id != accountId }
            ChoiceGroup(targets, targets.firstOrNull { it.id == toAccountId }, { it.name }, { toAccountId = it.id })
        } else {
            FieldLabel("Categoria")
            ChoiceGroup(cats, cats.firstOrNull { it.id == categoryId }, { it.name }, { categoryId = it.id })
        }
        FieldLabel("Frequência")
        ChoiceGroup(Frequency.entries.toList(), frequency, { frequencyLabel(it) }, { frequency = it })
        DateField(next, { next = it }, "Próximo lançamento")

        val acc = accountId
        val valid = name.isNotBlank() && amount > 0 && acc != null &&
            (type != TransactionType.TRANSFER || (toAccountId != null && toAccountId != acc))
        PrimaryButton(
            "Salvar",
            onClick = {
                if (acc != null) {
                    onSave(
                        Recurring(
                            id = recurring?.id ?: 0,
                            name = name.trim(),
                            type = type,
                            amount = amount,
                            accountId = acc,
                            toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                            categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                            frequency = frequency,
                            nextEpochDay = next,
                            active = recurring?.active ?: true,
                        ),
                    )
                }
            },
            enabled = valid,
            modifier = Modifier.fillMaxWidth(),
        )
        if (recurring != null) {
            SecondaryButton("Excluir recorrência", { onDelete(recurring.id) }, Modifier.fillMaxWidth(), color = LastroColors.Expense)
        }
    }
}
