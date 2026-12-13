package com.lastro.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lastro.core.designsystem.component.LastroTextField
import com.lastro.core.designsystem.component.MoneyField
import com.lastro.core.designsystem.theme.LastroColors

/** Converte o texto de um campo de dia (1–31); null se vazio ou inválido. */
fun parseDay(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..31 }

/**
 * Campos de fatura do cartão de crédito: dia do fechamento, dia do vencimento e limite.
 * Usado no cadastro da conta e na tela do cartão.
 */
@Composable
fun CardSetupFields(
    closingText: String,
    onClosingChange: (String) -> Unit,
    dueText: String,
    onDueChange: (String) -> Unit,
    limit: Long,
    onLimitChange: (Long) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LastroTextField(
            closingText,
            { onClosingChange(it.filter(Char::isDigit).take(2)) },
            "Dia do fechamento",
            modifier = Modifier.weight(1f),
            keyboardType = KeyboardType.Number,
        )
        LastroTextField(
            dueText,
            { onDueChange(it.filter(Char::isDigit).take(2)) },
            "Dia do vencimento",
            modifier = Modifier.weight(1f),
            keyboardType = KeyboardType.Number,
        )
    }
    val closingInvalid = closingText.isNotEmpty() && parseDay(closingText) == null
    val dueInvalid = dueText.isNotEmpty() && parseDay(dueText) == null
    Text(
        if (closingInvalid || dueInvalid) {
            "Use um dia entre 1 e 31."
        } else {
            "Compras a partir do dia do fechamento entram na fatura seguinte."
        },
        style = MaterialTheme.typography.bodySmall,
        color = if (closingInvalid || dueInvalid) LastroColors.Expense else LastroColors.Muted,
    )
    MoneyField(limit, onLimitChange, "Limite do cartão (opcional)")
}
