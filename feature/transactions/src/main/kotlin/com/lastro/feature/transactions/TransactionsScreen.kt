package com.lastro.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.lastro.core.designsystem.component.lastroFieldColors
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.model.todayEpochDay
import com.lastro.core.ui.MonthSwitcher
import com.lastro.core.ui.TransactionRow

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
    )
}

@Composable
internal fun TransactionsScreen(
    state: TransactionsUiState,
    onOpenTransaction: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onQuery: (String) -> Unit,
    onFilter: (TxFilter) -> Unit,
) {
    val today = todayEpochDay()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 120.dp),
    ) {
        item { ScreenHeader(title = "Extrato") }

        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQuery,
                placeholder = { Text("Buscar descrição, categoria ou conta") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LastroColors.Muted) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar busca", tint = LastroColors.Muted)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(16.dp),
                colors = lastroFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(12.dp))
        }

        item {
            PillRow {
                TxFilter.entries.forEach { f ->
                    Pill(text = f.label, selected = state.filter == f, onClick = { onFilter(f) })
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (state.query.isBlank()) {
            item {
                MonthSwitcher(state.month, onPrevious, onNext)
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Stat("Entradas", Modifier.weight(1f)) { MoneyText(state.summary.income, color = LastroColors.Income) }
                        Stat("Saídas", Modifier.weight(1f)) { MoneyText(state.summary.expense, color = LastroColors.Expense) }
                        Stat("Saldo", Modifier.weight(1f)) {
                            MoneyText(state.summary.net, signed = true, color = LastroColors.Ink)
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    "${state.days.sumOf { it.items.size }} resultados em todos os meses",
                    style = MaterialTheme.typography.bodySmall,
                    color = LastroColors.Muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }

        if (!state.loading && state.days.isEmpty()) {
            item {
                EmptyState(
                    title = if (state.query.isBlank()) "Nada por aqui" else "Sem resultados",
                    body = if (state.query.isBlank()) "Nenhum lançamento em ${Format.month(state.month).lowercase(Format.locale)}. Toque em + para registrar." else "Tente outro termo ou limpe os filtros.",
                )
            }
        }

        state.days.forEach { day ->
            item(key = "day-${day.epochDay}") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(Format.dayHeader(day.epochDay, today), style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted, modifier = Modifier.weight(1f))
                    MoneyText(day.net, signed = true, style = LastroType.FigureSmall, color = LastroColors.Faint)
                }
            }
            items(day.items, key = { "tx-${it.id}" }) { item ->
                TransactionRow(item = item, onClick = { onOpenTransaction(item.id) })
            }
        }
        item { Column(Modifier.height(8.dp)) {} }
    }
}
