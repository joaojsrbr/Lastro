package com.lastro.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.lastro.core.designsystem.component.LastroIcons
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.domain.Overview
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType

/** Lançamento pronto para exibir (título, cor, ícone e valor com sinal). */
data class TxItem(
    val id: Long,
    val title: String,
    val subtitle: String,
    val amount: Long,
    val color: Color,
    val icon: ImageVector,
    val type: TransactionType,
)

fun toItem(o: Overview, t: Transaction): TxItem {
    val account = o.accountById[t.accountId]?.name ?: "Conta removida"
    return when (t.type) {
        TransactionType.TRANSFER -> {
            val to = t.toAccountId?.let { o.accountById[it]?.name ?: "Conta removida" } ?: "Carteira"
            TxItem(t.id, t.note.ifBlank { "Transferência" }, "$account → $to", t.amount, LastroColors.Muted, LastroIcons.Transfer, t.type)
        }
        else -> {
            val cat = t.categoryId?.let { o.categoryById[it] }
            val title = cat?.name ?: if (t.type == TransactionType.INCOME) "Receita" else "Gasto"
            val parcel = if (t.isInstallment) "${t.installmentNumber}/${t.installmentCount}" else ""
            val subtitle = listOf(t.note, parcel, account).filter { it.isNotBlank() }.joinToString(" · ")
            val signed = if (t.type == TransactionType.EXPENSE) -t.amount else t.amount
            TxItem(
                id = t.id,
                title = title,
                subtitle = subtitle,
                amount = signed,
                color = cat?.let { Color(it.color) } ?: LastroColors.Muted,
                icon = LastroIcons.category(cat?.icon),
                type = t.type,
            )
        }
    }
}
