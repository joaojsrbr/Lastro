package com.lastro.feature.transactions.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.lastro.core.model.TransactionType
import com.lastro.feature.transactions.CardEntry
import com.lastro.feature.transactions.TransactionEditorEntry
import com.lastro.feature.transactions.TransactionsEntry
import kotlinx.serialization.Serializable

@Serializable
data object TransactionsRoute

/**
 * id = 0 cria um novo lançamento. [type] é o nome de [TransactionType].
 * Os demais campos pré-preenchem um lançamento novo (ex.: pagar fatura do cartão [accountId]).
 */
@Serializable
data class TransactionEditorRoute(
    val id: Long = 0L,
    val type: String = "EXPENSE",
    val accountId: Long = 0L,
    val amount: Long = 0L,
    val note: String = "",
)

/** Detalhe de um cartão de crédito: faturas, limite e pagamento. */
@Serializable
data class CardRoute(val accountId: Long)

fun NavController.navigateToTransactions(navOptions: NavOptions? = null) = navigate(TransactionsRoute, navOptions)

fun NavController.navigateToTransactionEditor(id: Long = 0L, type: TransactionType = TransactionType.EXPENSE) =
    navigate(TransactionEditorRoute(id, type.name))

/** Abre o editor já como transferência para o cartão, no valor da fatura. */
fun NavController.navigateToPayInvoice(cardId: Long, amount: Long, note: String) =
    navigate(TransactionEditorRoute(type = TransactionType.TRANSFER.name, accountId = cardId, amount = amount, note = note))

fun NavController.navigateToCard(accountId: Long) = navigate(CardRoute(accountId))

fun NavGraphBuilder.transactionsSection(
    onOpenTransaction: (Long) -> Unit,
    onPayInvoice: (cardId: Long, amount: Long, note: String) -> Unit,
    onBack: () -> Unit,
) {
    composable<TransactionsRoute> {
        TransactionsEntry(onOpenTransaction = onOpenTransaction)
    }
    composable<TransactionEditorRoute> {
        TransactionEditorEntry(onDone = onBack)
    }
    composable<CardRoute> {
        CardEntry(onBack = onBack, onOpenTransaction = onOpenTransaction, onPayInvoice = onPayInvoice)
    }
}
