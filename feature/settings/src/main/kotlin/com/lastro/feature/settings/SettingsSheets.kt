package com.lastro.feature.settings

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.lastro.core.designsystem.component.ChoiceGroup
import com.lastro.core.designsystem.component.ColorPicker
import com.lastro.core.designsystem.component.ConfirmDialog
import com.lastro.core.designsystem.component.FieldLabel
import com.lastro.core.designsystem.component.IconPicker
import com.lastro.core.designsystem.component.LastroSheet
import com.lastro.core.designsystem.component.LastroSwitch
import com.lastro.core.designsystem.component.LastroTextField
import com.lastro.core.designsystem.component.MoneyField
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.SecondaryButton
import com.lastro.core.designsystem.component.Segmented
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.model.Account
import com.lastro.core.model.AccountType
import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind
import com.lastro.core.ui.CardSetupFields
import com.lastro.core.ui.parseDay

internal fun accountTypeLabel(type: AccountType) = when (type) {
    AccountType.CHECKING -> "Conta corrente"
    AccountType.SAVINGS -> "Poupança"
    AccountType.CREDIT_CARD -> "Cartão de crédito"
    AccountType.CASH -> "Dinheiro"
    AccountType.INVESTMENT -> "Corretora"
}

internal fun accountIcon(account: Account) = when (account.type) {
    AccountType.CHECKING -> "bank"
    AccountType.SAVINGS -> "savings"
    AccountType.CREDIT_CARD -> "card"
    AccountType.CASH -> "wallet"
    AccountType.INVESTMENT -> "trending"
}

@Composable
internal fun AccountSheet(
    account: Account?,
    onSave: (Account) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(account?.name ?: "") }
    var type by remember { mutableStateOf(account?.type ?: AccountType.CHECKING) }
    var initial by remember { mutableLongStateOf(kotlin.math.abs(account?.initialBalance ?: 0L)) }
    var negative by remember { mutableStateOf((account?.initialBalance ?: 0L) < 0) }
    var color by remember { mutableLongStateOf(account?.color ?: LastroColors.Palette[3]) }
    var archived by remember { mutableStateOf(account?.archived ?: false) }
    var closing by remember { mutableStateOf(account?.closingDay?.toString() ?: "") }
    var due by remember { mutableStateOf(account?.dueDay?.toString() ?: "") }
    var limit by remember { mutableLongStateOf(account?.creditLimit ?: 0L) }
    var confirm by remember { mutableStateOf(false) }
    val isCard = type == AccountType.CREDIT_CARD
    // Dias vazios são aceitos (configura depois); preenchidos precisam ser válidos.
    val cardValid = !isCard || ((closing.isEmpty() || parseDay(closing) != null) && (due.isEmpty() || parseDay(due) != null))

    LastroSheet(title = if (account == null) "Nova conta" else "Editar conta", onDismiss = onDismiss) {
        LastroTextField(name, { name = it.take(32) }, "Nome (ex.: Nubank, Carteira)")
        FieldLabel("Tipo")
        ChoiceGroup(AccountType.entries.toList(), type, { accountTypeLabel(it) }, { type = it })
        MoneyField(initial, { initial = it }, if (isCard) "Fatura em aberto antes do app" else "Saldo inicial")
        if (isCard) {
            FieldLabel("Fatura")
            CardSetupFields(closing, { closing = it }, due, { due = it }, limit, { limit = it })
        } else {
            SwitchLine("Saldo inicial negativo (dívida/fatura)", negative) { negative = it }
        }
        FieldLabel("Cor")
        ColorPicker(color, { color = it })
        if (account != null) SwitchLine("Arquivar (esconde do dia a dia)", archived) { archived = it }
        PrimaryButton(
            "Salvar",
            onClick = {
                onSave(
                    Account(
                        id = account?.id ?: 0,
                        name = name.trim(),
                        type = type,
                        // No cartão, o valor informado é sempre dívida.
                        initialBalance = if (negative || isCard) -initial else initial,
                        color = color,
                        archived = archived,
                        closingDay = if (isCard) parseDay(closing) else null,
                        dueDay = if (isCard) parseDay(due) else null,
                        creditLimit = if (isCard) limit else 0L,
                    ),
                )
            },
            enabled = name.isNotBlank() && cardValid,
            modifier = Modifier.fillMaxWidth(),
        )
        if (account != null) {
            SecondaryButton("Excluir conta", { confirm = true }, Modifier.fillMaxWidth(), color = LastroColors.Expense)
        }
    }
    if (confirm && account != null) {
        ConfirmDialog(
            title = "Excluir ${account.name}?",
            text = "Todos os lançamentos desta conta também serão apagados. Para manter o histórico, prefira arquivar.",
            confirmLabel = "Excluir",
            onConfirm = { confirm = false; onDelete(account.id) },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
internal fun CategorySheet(
    category: Category?,
    onSave: (Category) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(category?.name ?: "") }
    var kind by remember { mutableStateOf(category?.kind ?: CategoryKind.EXPENSE) }
    var icon by remember { mutableStateOf(category?.icon ?: "dots") }
    var color by remember { mutableLongStateOf(category?.color ?: LastroColors.Palette[8]) }
    var confirm by remember { mutableStateOf(false) }

    LastroSheet(title = if (category == null) "Nova categoria" else "Editar categoria", onDismiss = onDismiss) {
        if (category == null) {
            Segmented(listOf("Despesa", "Receita"), if (kind == CategoryKind.EXPENSE) 0 else 1, {
                kind = if (it == 0) CategoryKind.EXPENSE else CategoryKind.INCOME
            })
        }
        LastroTextField(name, { name = it.take(28) }, "Nome")
        FieldLabel("Ícone")
        IconPicker(icon, Color(color), { icon = it })
        FieldLabel("Cor")
        ColorPicker(color, { color = it })
        PrimaryButton(
            "Salvar",
            onClick = { onSave(Category(id = category?.id ?: 0, name = name.trim(), kind = kind, icon = icon, color = color)) },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (category != null) {
            SecondaryButton("Excluir categoria", { confirm = true }, Modifier.fillMaxWidth(), color = LastroColors.Expense)
        }
    }
    if (confirm && category != null) {
        ConfirmDialog(
            title = "Excluir ${category.name}?",
            text = "Os lançamentos ficam sem categoria e o orçamento dela é removido.",
            confirmLabel = "Excluir",
            onConfirm = { confirm = false; onDelete(category.id) },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
private fun SwitchLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LastroColors.Ink, modifier = Modifier.weight(1f))
        LastroSwitch(checked, onChange)
    }
}

@Composable
internal fun QuoteTokenSheet(current: String?, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    var token by remember { mutableStateOf(current ?: "") }
    LastroSheet(title = "Cotações", onDismiss = onDismiss) {
        Text(
            "As cotações de ações, FIIs, ETFs e cripto vêm do Yahoo Finance, sem cadastro. " +
                "Se ele falhar, o app pode usar a brapi.dev (B3) como reserva. Para isso, crie uma conta grátis em brapi.dev, " +
                "copie seu token no painel e cole aqui. O token fica só neste aparelho.",
            style = MaterialTheme.typography.bodyMedium,
            color = LastroColors.Muted,
        )
        LastroTextField(token, { token = it.trim().take(200) }, "Token da brapi (opcional)")
        PrimaryButton("Salvar", { onSave(token.ifBlank { null }) }, Modifier.fillMaxWidth())
        if (!current.isNullOrBlank()) {
            SecondaryButton("Remover token", { onSave(null) }, Modifier.fillMaxWidth(), color = LastroColors.Expense)
        }
    }
}
