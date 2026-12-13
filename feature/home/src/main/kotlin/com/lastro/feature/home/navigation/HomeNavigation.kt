package com.lastro.feature.home.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.lastro.feature.home.HomeEntry
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

fun NavController.navigateToHome(navOptions: NavOptions? = null) = navigate(HomeRoute, navOptions)

fun NavGraphBuilder.homeScreen(
    onOpenTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenPlanning: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onOpenCard: (Long) -> Unit,
    onOpenBackupSettings: () -> Unit,
) {
    composable<HomeRoute> {
        HomeEntry(
            onOpenTransaction = onOpenTransaction,
            onSeeAllTransactions = onSeeAllTransactions,
            onOpenReports = onOpenReports,
            onOpenPlanning = onOpenPlanning,
            onOpenPortfolio = onOpenPortfolio,
            onOpenCard = onOpenCard,
            onOpenBackupSettings = onOpenBackupSettings,
        )
    }
}
