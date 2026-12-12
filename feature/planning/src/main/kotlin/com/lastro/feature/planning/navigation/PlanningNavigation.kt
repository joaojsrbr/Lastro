package com.lastro.feature.planning.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.lastro.feature.planning.PlanningEntry
import kotlinx.serialization.Serializable

@Serializable
data object PlanningRoute

fun NavController.navigateToPlanning(navOptions: NavOptions? = null) = navigate(PlanningRoute, navOptions)

fun NavGraphBuilder.planningScreen() {
    composable<PlanningRoute> { PlanningEntry() }
}
