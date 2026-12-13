package com.lastro.app.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShowChart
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import com.lastro.core.designsystem.component.lastroSurface
import com.lastro.core.designsystem.component.pressScale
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
import com.lastro.feature.transactions.navigation.TransactionEditorRoute
import com.lastro.feature.transactions.navigation.TransactionsRoute
import com.lastro.feature.transactions.navigation.navigateToCard
import com.lastro.feature.transactions.navigation.navigateToPayInvoice
import com.lastro.feature.transactions.navigation.navigateToTransactionEditor
import com.lastro.feature.transactions.navigation.navigateToTransactions
import com.lastro.feature.transactions.navigation.transactionsSection
import kotlin.reflect.KClass

/** Destinos da barra inferior. */
enum class TopLevel(val label: String, val icon: ImageVector, val route: KClass<*>) {
    HOME("Início", Icons.Rounded.Home, HomeRoute::class),
    TRANSACTIONS("Extrato", Icons.AutoMirrored.Rounded.ReceiptLong, TransactionsRoute::class),
    PLANNING("Planos", Icons.Rounded.Flag, PlanningRoute::class),
    PORTFOLIO("Carteira", Icons.Rounded.ShowChart, PortfolioRoute::class),
    MORE("Mais", Icons.Rounded.Apps, SettingsRoute::class),
}

private fun NavDestination?.isIn(route: KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(route) } ?: false

private fun NavDestination?.topLevelIndex(): Int = TopLevel.entries.indexOfFirst { this.isIn(it.route) }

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

// ---- Transições ---------------------------------------------------------
// Entre abas: "fade through" com leve deslize na direção da aba.
// Telas empilhadas (detalhes, relatórios): deslizam da direita.
// Editor de lançamento: sobe de baixo, como uma folha.

private const val NAV_MS = 380

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(): EnterTransition {
    val from = initialState.destination.topLevelIndex()
    val to = targetState.destination.topLevelIndex()
    return when {
        targetState.destination.isIn(TransactionEditorRoute::class) ->
            slideInVertically(tween(NAV_MS, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(NAV_MS))
        from >= 0 && to >= 0 -> {
            val dir = if (to > from) 1 else -1
            fadeIn(tween(NAV_MS, delayMillis = 60)) + slideInHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { dir * it / 10 }
        }
        to >= 0 -> fadeIn(tween(NAV_MS)) + scaleIn(tween(NAV_MS), initialScale = 0.96f)
        else -> slideInHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(NAV_MS))
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(): ExitTransition {
    val from = initialState.destination.topLevelIndex()
    val to = targetState.destination.topLevelIndex()
    return when {
        targetState.destination.isIn(TransactionEditorRoute::class) -> fadeOut(tween(NAV_MS)) + scaleOut(tween(NAV_MS), targetScale = 0.96f)
        from >= 0 && to >= 0 -> {
            val dir = if (to > from) 1 else -1
            fadeOut(tween(NAV_MS / 2)) + slideOutHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { -dir * it / 10 }
        }
        else -> fadeOut(tween(NAV_MS)) + scaleOut(tween(NAV_MS), targetScale = 0.96f)
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(): EnterTransition =
    fadeIn(tween(NAV_MS)) + scaleIn(tween(NAV_MS), initialScale = 0.96f)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition =
    if (initialState.destination.isIn(TransactionEditorRoute::class)) {
        slideOutVertically(tween(NAV_MS, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(NAV_MS))
    } else {
        slideOutHorizontally(tween(NAV_MS, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(NAV_MS))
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
                enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it * 2 } + fadeIn(),
                exit = slideOutVertically { it * 2 } + fadeOut(),
            ) {
                FloatingNavBar(current = current, onSelect = { navController.navigateTo(it) })
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showFab,
                enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                AddButton(onClick = { navController.navigateToTransactionEditor() })
            }
        },
    ) { _ ->
        // O conteúdo passa por trás da barra flutuante; as telas já reservam espaço no fim.
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.fillMaxSize().background(LastroColors.Background),
            enterTransition = { enter() },
            exitTransition = { exit() },
            popEnterTransition = { popEnter() },
            popExitTransition = { popExit() },
        ) {
            homeScreen(
                onOpenTransaction = { navController.navigateToTransactionEditor(id = it) },
                onSeeAllTransactions = { navController.navigateTo(TopLevel.TRANSACTIONS) },
                onOpenReports = { navController.navigateToReports() },
                onOpenPlanning = { navController.navigateTo(TopLevel.PLANNING) },
                onOpenPortfolio = { navController.navigateTo(TopLevel.PORTFOLIO) },
                onOpenCard = { navController.navigateToCard(it) },
                onOpenBackupSettings = { navController.navigateTo(TopLevel.MORE) },
            )
            transactionsSection(
                onOpenTransaction = { navController.navigateToTransactionEditor(id = it) },
                onPayInvoice = { card, amount, note -> navController.navigateToPayInvoice(card, amount, note) },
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

/** Botão "+" em degradê, gira ao ser pressionado. */
@Composable
private fun AddButton(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .pressScale(source, 0.9f)
            .shadow(16.dp, shape, ambientColor = LastroColors.HeroStart, spotColor = LastroColors.HeroStart)
            .size(62.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(LastroColors.HeroStart, LastroColors.HeroEnd)))
            .clickable(interactionSource = source, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Add, contentDescription = "Novo lançamento", tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/** Barra inferior flutuante: o item ativo vira uma cápsula com rótulo. */
@Composable
private fun FloatingNavBar(current: TopLevel?, onSelect: (TopLevel) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .lastroSurface(RoundedCornerShape(30.dp), LastroColors.Surface)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TopLevel.entries.forEach { item ->
                val selected = item == current
                val bg by animateColorAsState(if (selected) LastroColors.AccentSoft else Color.Transparent, tween(250), label = "navBg")
                val tint by animateColorAsState(if (selected) LastroColors.Accent else LastroColors.Muted, tween(250), label = "navTint")
                val iconScale by animateFloatAsState(
                    if (selected) 1.1f else 1f,
                    spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
                    label = "navScale",
                )
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(item)
                        }
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(23.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                    )
                    AnimatedVisibility(
                        visible = selected,
                        enter = expandHorizontally(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkHorizontally(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(tween(100)),
                    ) {
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = tint,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 7.dp),
                        )
                    }
                }
            }
        }
    }
}
