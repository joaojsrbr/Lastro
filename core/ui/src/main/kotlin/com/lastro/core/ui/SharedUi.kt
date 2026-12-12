package com.lastro.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.LedgerRow
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.RoundIconButton
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.model.TransactionType
import java.time.YearMonth

@Composable
fun TransactionRow(item: TxItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    LedgerRow(
        icon = item.icon,
        iconColor = item.color,
        title = item.title,
        subtitle = item.subtitle,
        modifier = modifier,
        onClick = onClick,
    ) {
        MoneyText(
            cents = item.amount,
            signed = item.type == TransactionType.INCOME,
            color = when (item.type) {
                TransactionType.INCOME -> LastroColors.Income
                TransactionType.EXPENSE -> LastroColors.Ink
                TransactionType.TRANSFER -> LastroColors.Muted
            },
        )
    }
}

@Composable
fun MonthSwitcher(month: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Icons.Rounded.ChevronLeft, "Mês anterior", onPrevious, tint = LastroColors.Muted)
        // O nome do mês desliza na direção da navegação.
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { dir * it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -dir * it / 3 } + fadeOut())
            },
            label = "month",
            modifier = Modifier.weight(1f),
        ) { m ->
            Text(
                Format.month(m),
                style = MaterialTheme.typography.titleLarge,
                color = LastroColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        RoundIconButton(Icons.Rounded.ChevronRight, "Próximo mês", onNext, tint = LastroColors.Muted)
    }
}

fun transactionTypeLabel(type: TransactionType) = when (type) {
    TransactionType.EXPENSE -> "Gasto"
    TransactionType.INCOME -> "Receita"
    TransactionType.TRANSFER -> "Transferência"
}
