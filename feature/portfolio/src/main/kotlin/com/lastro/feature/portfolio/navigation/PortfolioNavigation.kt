package com.lastro.feature.portfolio.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.lastro.feature.portfolio.AssetEntry
import com.lastro.feature.portfolio.PortfolioEntry
import kotlinx.serialization.Serializable

@Serializable
data object PortfolioRoute

@Serializable
data class AssetRoute(val assetId: Long)

fun NavController.navigateToPortfolio(navOptions: NavOptions? = null) = navigate(PortfolioRoute, navOptions)

fun NavController.navigateToAsset(assetId: Long) = navigate(AssetRoute(assetId))

fun NavGraphBuilder.portfolioSection(onOpenAsset: (Long) -> Unit, onBack: () -> Unit) {
    composable<PortfolioRoute> { PortfolioEntry(onOpenAsset = onOpenAsset) }
    composable<AssetRoute> { AssetEntry(onBack = onBack) }
}
