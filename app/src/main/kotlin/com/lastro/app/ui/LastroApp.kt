package com.lastro.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.feature.home.navigation.HomeRoute
import com.lastro.feature.home.navigation.homeScreen
import com.lastro.feature.home.navigation.navigateToHome
import com.lastro.feature.planning.navigation.PlanningRoute
import com.lastro.feature.planning.navigation.navigateToPlanning
import com.lastro.feature.planning.navigation.planningScreen
import com.lastro.feature.portfolio.navigation.PortfolioRoute
import com.lastro.feature.portfolio.navigation.navigateToAsset
import com.lastro.feature.portfolio.navigation.navigateToPortfolio
import com.lastro.feature.portfolio.navigation.portfolioSection
import com.lastro.feature.reports.navigation.navigateToReports
import com.lastro.feature.reports.navigation.reportsScreen
import com.lastro.feature.settings.navigation.SettingsRoute
import com.lastro.feature.settings.navigation.navigateToSettings
import com.lastro.feature.settings.navigation.settingsScreen
import com.lastro.feature.transactions.navigation.TransactionsRoute
import com.lastro.feature.transactions.navigation.navigateToTransactionEditor
import com.lastro.feature.transactions.navigation.navigateToTransactions
import com.lastro.feature.transactions.navigation.transactionsSection
import kotlin.reflect.KClass

/** Destinos da barra inferior. */
enum class TopLevel(val label: String, val icon: ImageVector, val route: KClass<*>) {
    HOME("Início", Icons.Rounded.Home, HomeRoute::class),
    TRANSACTIONS("Extrato", Icons.Rounded.SwapVert, TransactionsRoute::class),
    PLANNING("Planos", Icons.Rounded.Flag, PlanningRoute::class),
    PORTFOLIO("Carteira", Icons.Rounded.Insights, PortfolioRoute::class),
    MORE("Mais", Icons.Rounded.MoreHoriz, SettingsRoute::class),
}

private fun NavDestination?.isIn(route: KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(route) } ?: false

private fun NavHostController.navigateTo(top: TopLevel) {
    val options = navOptions {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    when (top) {
        TopLevel.HOME -> navigateToHome(options)
        TopLevel.TRANSACTIONS -> navigateToTransactions(options)
        TopLevel.PLANNING -> navigateToPlanning(options)
        TopLevel.PORTFOLIO -> navigateToPortfolio(options)
        TopLevel.MORE -> navigateToSettings(options)
    }
}

@Composable
fun LastroApp(navController: NavHostController = rememberNavController()) {
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val current = TopLevel.entries.firstOrNull { destination.isIn(it.route) }
    val showFab = current == TopLevel.HOME || current == TopLevel.TRANSACTIONS

    Scaffold(
        containerColor = LastroColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = current != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                BottomBar(current = current, onSelect = { navController.navigateTo(it) })
            }
        },
        floatingActionButton = {
            AnimatedVisibility(visible = showFab, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                Box(
                    Modifier
                        .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = LastroColors.Accent, spotColor = LastroColors.Accent)
                        .size(64.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(LastroColors.Accent)
                        .clickable { navController.navigateToTransactionEditor() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Novo lançamento", tint = LastroColors.OnAccent, modifier = Modifier.size(30.dp))
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            homeScreen(
                onOpenTransaction = { navController.navigateToTransactionEditor(id = it) },
                onSeeAllTransactions = { navController.navigateTo(TopLevel.TRANSACTIONS) },
                onOpenReports = { navController.navigateToReports() },
                onOpenPlanning = { navController.navigateTo(TopLevel.PLANNING) },
                onOpenPortfolio = { navController.navigateTo(TopLevel.PORTFOLIO) },
            )
            transactionsSection(
                onOpenTransaction = { navController.navigateToTransactionEditor(id = it) },
                onBack = { navController.popBackStack() },
            )
            planningScreen()
            portfolioSection(
                onOpenAsset = { navController.navigateToAsset(it) },
                onBack = { navController.popBackStack() },
            )
            reportsScreen(
                onBack = { navController.popBackStack() },
                onOpenTransaction = { navController.navigateToTransactionEditor(id = it) },
            )
            settingsScreen(onOpenReports = { navController.navigateToReports() })
        }
    }
}

@Composable
private fun BottomBar(current: TopLevel?, onSelect: (TopLevel) -> Unit) {
    Column(Modifier.fillMaxWidth().background(LastroColors.Background)) {
        HorizontalDivider(color = LastroColors.Line, thickness = 1.dp)
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().height(68.dp).padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopLevel.entries.forEach { item ->
                val selected = item == current
                val source = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(interactionSource = source, indication = null) { onSelect(item) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (selected) LastroColors.Ink else LastroColors.Faint,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) LastroColors.Ink else LastroColors.Faint,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (selected) LastroColors.Accent else androidx.compose.ui.graphics.Color.Transparent),
                    )
                }
            }
        }
    }
}
