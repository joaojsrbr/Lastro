package com.lastro.feature.reports.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.lastro.feature.reports.ReportsEntry
import kotlinx.serialization.Serializable

@Serializable
data object ReportsRoute

fun NavController.navigateToReports() = navigate(ReportsRoute)

fun NavGraphBuilder.reportsScreen(onBack: () -> Unit, onOpenTransaction: (Long) -> Unit) {
    composable<ReportsRoute> { ReportsEntry(onBack = onBack, onOpenTransaction = onOpenTransaction) }
}
