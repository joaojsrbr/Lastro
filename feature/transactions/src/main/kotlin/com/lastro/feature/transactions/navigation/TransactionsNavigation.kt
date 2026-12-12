package com.lastro.feature.transactions.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.lastro.core.model.TransactionType
import com.lastro.feature.transactions.TransactionEditorEntry
import com.lastro.feature.transactions.TransactionsEntry
import kotlinx.serialization.Serializable

@Serializable
data object TransactionsRoute

/** id = 0 cria um novo lançamento. [type] é o nome de [TransactionType]. */
@Serializable
data class TransactionEditorRoute(val id: Long = 0L, val type: String = "EXPENSE")

fun NavController.navigateToTransactions(navOptions: NavOptions? = null) = navigate(TransactionsRoute, navOptions)

fun NavController.navigateToTransactionEditor(id: Long = 0L, type: TransactionType = TransactionType.EXPENSE) =
    navigate(TransactionEditorRoute(id, type.name))

fun NavGraphBuilder.transactionsSection(
    onOpenTransaction: (Long) -> Unit,
    onBack: () -> Unit,
) {
    composable<TransactionsRoute> {
        TransactionsEntry(onOpenTransaction = onOpenTransaction)
    }
    composable<TransactionEditorRoute> {
        TransactionEditorEntry(onDone = onBack)
    }
}
