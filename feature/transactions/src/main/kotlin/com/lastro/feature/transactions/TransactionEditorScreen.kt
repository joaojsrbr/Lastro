package com.lastro.feature.transactions

import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import com.lastro.core.designsystem.component.RoundIconButton
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.AmountKeypad
import com.lastro.core.designsystem.component.CategoryGlyph
import com.lastro.core.designsystem.component.ConfirmDialog
import com.lastro.core.designsystem.component.FieldLabel
import com.lastro.core.designsystem.component.LastroDatePickerDialog
import com.lastro.core.designsystem.component.LastroIcons
import com.lastro.core.designsystem.component.LastroTextField
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.Pill
import com.lastro.core.designsystem.component.PillRow
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.Segmented
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.model.Frequency
import com.lastro.core.model.TransactionType
import com.lastro.core.model.todayEpochDay

@Composable
internal fun TransactionEditorEntry(
    onDone: () -> Unit,
    viewModel: TransactionEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.finished) { if (state.finished) onDone() }
    TransactionEditorScreen(
        state = state,
        onClose = onDone,
        onType = viewModel::setType,
        onDigits = viewModel::appendDigits,
        onBackspace = viewModel::backspace,
        onAccount = viewModel::setAccount,
        onToAccount = viewModel::setToAccount,
        onCategory = viewModel::setCategory,
        onDate = viewModel::setDate,
        onNote = viewModel::setNote,
        onRepeat = viewModel::setRepeat,
        onInstallments = viewModel::setInstallments,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onDeleteAllInstallments = viewModel::deleteAllInstallments,
    )
}

private val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER)

@Composable
internal fun TransactionEditorScreen(
    state: EditorState,
    onClose: () -> Unit,
    onType: (TransactionType) -> Unit,
    onDigits: (String) -> Unit,
    onBackspace: () -> Unit,
    onAccount: (Long) -> Unit,
    onToAccount: (Long) -> Unit,
    onCategory: (Long) -> Unit,
    onDate: (Long) -> Unit,
    onNote: (String) -> Unit,
    onRepeat: (Frequency?) -> Unit,
    onInstallments: (Int) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDeleteAllInstallments: () -> Unit,
) {
    var pickDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val today = todayEpochDay()
    val amountColor by animateColorAsState(
        when (state.type) {
            TransactionType.EXPENSE -> LastroColors.Expense
            TransactionType.INCOME -> LastroColors.Income
            TransactionType.TRANSFER -> LastroColors.Ink
        },
        label = "amountColor",
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(LastroColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.Rounded.Close, "Fechar", onClose)
            Text(
                if (state.isNew) "Novo lançamento" else "Editar lançamento",
                style = MaterialTheme.typography.titleMedium,
                color = LastroColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            if (!state.isNew) {
                RoundIconButton(Icons.Rounded.DeleteOutline, "Excluir", { confirmDelete = true }, tint = LastroColors.Expense)
            } else {
                Spacer(Modifier.size(44.dp))
            }
        }

        Segmented(
            options = listOf("Gasto", "Receita", "Transferência"),
            selected = types.indexOf(state.type),
            onSelect = { onType(types[it]) },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )

        // O número é o herói da tela: cada dígito dá um "pulo" ao ser digitado.
        val bump = remember { Animatable(1f) }
        LaunchedEffect(state.cents) {
            bump.snapTo(1.06f)
            bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        MoneyText(
            cents = state.cents,
            style = LastroType.Hero.copy(fontSize = 46.sp, lineHeight = 52.sp),
            color = amountColor,
            reveal = true,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 16.dp)
                .graphicsLayer { scaleX = bump.value; scaleY = bump.value },
        )

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Label(if (state.type == TransactionType.TRANSFER) "De" else "Conta")
            PillRow {
                state.accounts.forEach { a ->
                    Pill(a.name, selected = state.accountId == a.id, onClick = { onAccount(a.id) })
                }
            }
            if (state.type == TransactionType.TRANSFER) {
                Label("Para")
                PillRow {
                    state.accounts.filter { it.id != state.accountId }.forEach { a ->
                        Pill(a.name, selected = state.toAccountId == a.id, onClick = { onToAccount(a.id) })
                    }
                }
            } else {
                Label("Categoria")
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.visibleCategories.forEach { c ->
                        val on = state.categoryId == c.id
                        val color = Color(c.color)
                        Column(
                            Modifier
                                .width(76.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (on) color.copy(alpha = 0.10f) else Color.Transparent)
                                .border(1.5.dp, if (on) color else Color.Transparent, RoundedCornerShape(16.dp))
                                .clickable { onCategory(c.id) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val glyphScale by animateFloatAsState(if (on) 1.12f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "catScale")
                            CategoryGlyph(
                                LastroIcons.category(c.icon),
                                color,
                                size = 44.dp,
                                modifier = Modifier.graphicsLayer { scaleX = glyphScale; scaleY = glyphScale },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                c.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (on) LastroColors.Ink else LastroColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Label("Data")
            PillRow {
                Pill("Hoje", selected = state.epochDay == today, onClick = { onDate(today) })
                Pill("Ontem", selected = state.epochDay == today - 1, onClick = { onDate(today - 1) })
                val custom = state.epochDay != today && state.epochDay != today - 1
                Pill(
                    if (custom) Format.shortDate(state.epochDay) else "Outra data",
                    selected = custom,
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = { pickDate = true },
                )
            }

            LastroTextField(
                value = state.note,
                onValueChange = onNote,
                label = "Descrição (opcional)",
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            if (state.canSplit) {
                Label("Parcelas")
                InstallmentPicker(
                    count = state.installments,
                    totalCents = state.cents,
                    onChange = onInstallments,
                )
            }
            if (state.isInstallment) {
                Text(
                    "Parcela ${state.installmentNumber} de ${state.installmentCount}. As alterações valem só para esta parcela.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LastroColors.Muted,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            if (state.isNew && !(state.canSplit && state.installments > 1)) {
                Label("Repetir")
                PillRow {
                    Pill("Não", selected = state.repeat == null, onClick = { onRepeat(null) })
                    Pill("Semanal", selected = state.repeat == Frequency.WEEKLY, onClick = { onRepeat(Frequency.WEEKLY) })
                    Pill("Mensal", selected = state.repeat == Frequency.MONTHLY, onClick = { onRepeat(Frequency.MONTHLY) })
                    Pill("Anual", selected = state.repeat == Frequency.YEARLY, onClick = { onRepeat(Frequency.YEARLY) })
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            AmountKeypad(onDigits = onDigits, onBackspace = onBackspace)
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                text = when {
                    !state.isNew -> "Salvar alterações"
                    state.canSplit && state.installments > 1 -> "Registrar em ${state.installments}x"
                    else -> "Registrar"
                },
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (pickDate) {
        LastroDatePickerDialog(epochDay = state.epochDay, onPick = { onDate(it); pickDate = false }, onDismiss = { pickDate = false })
    }
    if (confirmDelete && state.isInstallment) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = LastroColors.Surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Excluir compra parcelada?", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink) },
            text = {
                Text(
                    "Esta é a parcela ${state.installmentNumber} de ${state.installmentCount}. Você pode apagar só ela ou a compra inteira.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LastroColors.Muted,
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteAllInstallments() }) {
                    Text("Todas as parcelas", color = LastroColors.Expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Só esta", color = LastroColors.Expense)
                }
            },
        )
    } else if (confirmDelete) {
        ConfirmDialog(
            title = "Excluir lançamento?",
            text = "Essa ação não pode ser desfeita.",
            confirmLabel = "Excluir",
            onConfirm = { confirmDelete = false; onDelete() },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Seletor de parcelas: − 3x + e o valor de cada parcela. */
@Composable
private fun InstallmentPicker(count: Int, totalCents: Long, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(Icons.Rounded.Remove, "Menos parcelas", { onChange(count - 1) }, tint = if (count > 1) LastroColors.Ink else LastroColors.Faint)
        Text(
            if (count == 1) "À vista" else "${count}x",
            style = MaterialTheme.typography.titleMedium,
            color = LastroColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(80.dp),
        )
        RoundIconButton(Icons.Rounded.Add, "Mais parcelas", { onChange(count + 1) })
        Spacer(Modifier.width(12.dp))
        if (count > 1 && totalCents > 0) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("cada parcela", style = MaterialTheme.typography.labelSmall, color = LastroColors.Muted)
                MoneyText(totalCents / count, style = LastroType.FigureSmall, color = LastroColors.Ink)
            }
        }
    }
    PillRow {
        listOf(2, 3, 6, 10, 12).forEach { n ->
            Pill("${n}x", selected = count == n, onClick = { onChange(if (count == n) 1 else n) })
        }
    }
}

@Composable
private fun Label(text: String) {
    Column(Modifier.padding(horizontal = 20.dp)) { FieldLabel(text) }
}
