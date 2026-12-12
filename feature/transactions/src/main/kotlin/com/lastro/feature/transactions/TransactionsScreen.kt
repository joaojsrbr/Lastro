package com.lastro.feature.transactions

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.EmptyState
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.Pill
import com.lastro.core.designsystem.component.PillRow
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.Stat
import com.lastro.core.designsystem.component.enterAnimation
import com.lastro.core.designsystem.component.lastroFieldColors
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.model.todayEpochDay
import com.lastro.core.ui.MonthSwitcher
import com.lastro.core.ui.TransactionRow
import com.lastro.core.ui.TxItem
import kotlinx.coroutines.launch

@Composable
internal fun TransactionsEntry(
    onOpenTransaction: (Long) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TransactionsScreen(
        state = state,
        onOpenTransaction = onOpenTransaction,
        onPrevious = viewModel::previousMonth,
        onNext = viewModel::nextMonth,
        onQuery = viewModel::setQuery,
        onFilter = viewModel::setFilter,
        onDelete = viewModel::delete,
        onUndo = viewModel::undoDelete,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TransactionsScreen(
    state: TransactionsUiState,
    onOpenTransaction: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onQuery: (String) -> Unit,
    onFilter: (TxFilter) -> Unit,
    onDelete: (Long) -> Unit,
    onUndo: () -> Unit,
) {
    val today = todayEpochDay()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun deleteWithUndo(item: TxItem) {
        onDelete(item.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = "${item.title} apagado",
                actionLabel = "Desfazer",
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    Box(Modifier.fillMaxSize().background(LastroColors.Background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 150.dp),
        ) {
            item(key = "header") { ScreenHeader(title = "Extrato", subtitle = "Deslize um lançamento para a esquerda para apagar") }

            item(key = "search") {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQuery,
                    placeholder = { Text("Buscar descrição, categoria ou conta") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { onQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar busca", tint = LastroColors.Muted)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = RoundedCornerShape(20.dp),
                    colors = lastroFieldColors(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).enterAnimation(1),
                )
                Spacer(Modifier.height(12.dp))
            }

            item(key = "filters") {
                PillRow(Modifier.enterAnimation(2)) {
                    TxFilter.entries.forEach { f ->
                        Pill(text = f.label, selected = state.filter == f, onClick = { onFilter(f) })
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (state.query.isBlank()) {
                item(key = "summary") {
                    MonthSwitcher(state.month, onPrevious, onNext)
                    LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(3)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Stat("Entradas", Modifier.weight(1f)) { MoneyText(state.summary.income, color = LastroColors.Income, animate = true) }
                            Stat("Saídas", Modifier.weight(1f)) { MoneyText(state.summary.expense, color = LastroColors.Expense, animate = true) }
                            Stat("Saldo", Modifier.weight(1f)) {
                                MoneyText(state.summary.net, signed = true, color = LastroColors.Ink, animate = true)
                            }
                        }
                    }
                }
            } else {
                item(key = "count") {
                    Text(
                        "${state.days.sumOf { it.items.size }} resultados em todos os meses",
                        style = MaterialTheme.typography.bodySmall,
                        color = LastroColors.Muted,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }

            if (!state.loading && state.days.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = if (state.query.isBlank()) "Nada por aqui" else "Sem resultados",
                        body = if (state.query.isBlank()) "Nenhum lançamento em ${Format.month(state.month).lowercase(Format.locale)}. Toque em + para registrar." else "Tente outro termo ou limpe os filtros.",
                        icon = if (state.query.isBlank()) Icons.AutoMirrored.Rounded.ReceiptLong else Icons.Rounded.SearchOff,
                    )
                }
            }

            state.days.forEach { day ->
                item(key = "day-${day.epochDay}") {
                    Row(
                        Modifier.fillMaxWidth().animateItem().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(Format.dayHeader(day.epochDay, today), style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted, modifier = Modifier.weight(1f))
                        MoneyText(day.net, signed = true, style = LastroType.FigureSmall, color = LastroColors.Faint)
                    }
                }
                items(day.items, key = { "tx-${it.id}" }) { item ->
                    SwipeToDelete(
                        onDelete = { deleteWithUndo(item) },
                        modifier = Modifier.animateItem(),
                    ) {
                        TransactionRow(
                            item = item,
                            onClick = { onOpenTransaction(item.id) },
                            modifier = Modifier.background(LastroColors.Background),
                        )
                    }
                }
            }
            item { Column(Modifier.height(8.dp)) {} }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp, start = 12.dp, end = 12.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(18.dp),
                containerColor = LastroColors.Ink,
                contentColor = LastroColors.Background,
                actionColor = LastroColors.Accent,
            )
        }
    }
}

/** Arrastar para a esquerda revela a lixeira; soltar depois do limite apaga. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    // remember (e não rememberSaveable): se o "Desfazer" trouxer o item de volta, ele volta no lugar.
    val state = remember {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            density = density,
            confirmValueChange = { it != SwipeToDismissBoxValue.StartToEnd },
            positionalThreshold = { it * 0.35f },
        )
    }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SwipeToDismissBoxValue.EndToStart && !done) {
            done = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onDelete()
        }
    }
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val active = state.targetValue == SwipeToDismissBoxValue.EndToStart
            val bg by animateColorAsState(if (active) LastroColors.Expense else LastroColors.Expense.copy(alpha = 0.25f), label = "swipeBg")
            val scale by animateFloatAsState(if (active) 1.25f else 0.9f, label = "swipeIcon")
            Box(
                Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(bg).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Apagar",
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
                )
            }
        },
    ) {
        content()
    }
}
