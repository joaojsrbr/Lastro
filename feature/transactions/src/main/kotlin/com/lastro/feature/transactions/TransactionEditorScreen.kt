package com.lastro.feature.transactions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.data.QuoteHit
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.AmountKeypad
import com.lastro.core.designsystem.component.CategoryGlyph
import com.lastro.core.designsystem.component.ConfirmDialog
import com.lastro.core.designsystem.component.LastroDatePickerDialog
import com.lastro.core.designsystem.component.LastroIcons
import com.lastro.core.designsystem.component.LastroSheet
import com.lastro.core.designsystem.component.LastroTextField
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.Pill
import com.lastro.core.designsystem.component.PillRow
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.RoundIconButton
import com.lastro.core.designsystem.component.Segmented
import com.lastro.core.designsystem.component.bounceClick
import com.lastro.core.designsystem.component.lastroSurface
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.model.AssetKind
import com.lastro.core.model.Frequency
import com.lastro.core.model.TransactionType
import com.lastro.core.model.todayEpochDay

/** Tudo que a tela pode pedir ao ViewModel. */
internal class EditorActions(
    val onClose: () -> Unit,
    val onType: (TransactionType) -> Unit,
    val onInvest: () -> Unit,
    val onDigits: (String) -> Unit,
    val onBackspace: () -> Unit,
    val onAccount: (Long) -> Unit,
    val onToAccount: (Long) -> Unit,
    val onCategory: (Long) -> Unit,
    val onDate: (Long) -> Unit,
    val onNote: (String) -> Unit,
    val onRepeat: (Frequency?) -> Unit,
    val onInstallments: (Int) -> Unit,
    val onSave: () -> Unit,
    val onDelete: () -> Unit,
    val onDeleteAllInstallments: () -> Unit,
    val onSearch: (String) -> Unit,
    val onPickAsset: (QuoteHit) -> Unit,
    val onRefreshQuote: () -> Unit,
    val onByQuantity: (Boolean) -> Unit,
    val onPayFromAccount: (Boolean) -> Unit,
)

@Composable
internal fun TransactionEditorEntry(
    onDone: () -> Unit,
    viewModel: TransactionEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.finished) { if (state.finished) onDone() }
    TransactionEditorScreen(
        state = state,
        actions = remember(viewModel) {
            EditorActions(
                onClose = onDone,
                onType = viewModel::setType,
                onInvest = viewModel::startInvest,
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
                onSearch = viewModel::search,
                onPickAsset = viewModel::pickAsset,
                onRefreshQuote = viewModel::refreshQuote,
                onByQuantity = viewModel::setByQuantity,
                onPayFromAccount = viewModel::setPayFromAccount,
            )
        },
    )
}

private val types = listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER)

/** Qual folha inferior está aberta. */
private enum class EditorSheet { CATEGORY, ACCOUNT, TO_ACCOUNT, DATE, REPEAT, INSTALLMENTS, ASSET }

@Composable
internal fun TransactionEditorScreen(state: EditorState, actions: EditorActions) {
    var sheet by remember { mutableStateOf<EditorSheet?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val invest = state.invest
    val accent by animateColorAsState(
        when {
            invest.active -> LastroColors.Accent
            state.type == TransactionType.EXPENSE -> LastroColors.Expense
            state.type == TransactionType.INCOME -> LastroColors.Income
            else -> LastroColors.Ink
        },
        label = "editorAccent",
    )

    // Na aba Investir, abre a busca de ativos logo de cara.
    LaunchedEffect(invest.active) {
        if (invest.active && invest.hit == null) sheet = EditorSheet.ASSET
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(LastroColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.Rounded.Close, "Fechar", actions.onClose)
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

        val labels = if (state.isNew) listOf("Gasto", "Receita", "Transferir", "Investir") else listOf("Gasto", "Receita", "Transferir")
        Segmented(
            options = labels,
            selected = if (invest.active) 3 else types.indexOf(state.type),
            onSelect = { if (it == 3) actions.onInvest() else actions.onType(types[it]) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        AmountHeader(state, accent)

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (invest.active) {
                InvestSection(state, actions, openSheet = { sheet = it })
            } else {
                DetailsCard(state, actions, openSheet = { sheet = it })
            }
            Spacer(Modifier.height(4.dp))
        }

        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            AmountKeypad(onDigits = actions.onDigits, onBackspace = actions.onBackspace, keyHeight = 48.dp)
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                text = saveLabel(state),
                onClick = actions.onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    when (sheet) {
        EditorSheet.CATEGORY -> CategorySheet(state, onPick = { actions.onCategory(it); sheet = null }, onDismiss = { sheet = null })
        EditorSheet.ACCOUNT -> AccountSheet(
            title = when {
                invest.active -> "Pagar com"
                state.type == TransactionType.TRANSFER -> "Sair de qual conta?"
                else -> "Conta"
            },
            state = state,
            selected = if (invest.active && !invest.payFromAccount) null else state.accountId,
            excluded = null,
            allowNone = invest.active,
            onPick = { id ->
                if (id == null) {
                    actions.onPayFromAccount(false)
                } else {
                    actions.onAccount(id)
                    if (invest.active) actions.onPayFromAccount(true)
                }
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        EditorSheet.TO_ACCOUNT -> AccountSheet(
            title = "Para qual conta?",
            state = state,
            selected = state.toAccountId,
            excluded = state.accountId,
            allowNone = false,
            onPick = { id -> id?.let(actions.onToAccount); sheet = null },
            onDismiss = { sheet = null },
        )
        EditorSheet.DATE -> DateSheet(
            epochDay = state.epochDay,
            onPick = { actions.onDate(it); sheet = null },
            onCalendar = { sheet = null; pickDate = true },
            onDismiss = { sheet = null },
        )
        EditorSheet.REPEAT -> LastroSheet(title = "Repetir", onDismiss = { sheet = null }) {
            repeatOptions.forEach { (freq, label) ->
                OptionRow(label, selected = state.repeat == freq, onClick = { actions.onRepeat(freq); sheet = null })
            }
        }
        EditorSheet.INSTALLMENTS -> LastroSheet(title = "Parcelas", onDismiss = { sheet = null }) {
            InstallmentPicker(count = state.installments, totalCents = state.cents, onChange = actions.onInstallments)
            PrimaryButton("Pronto", { sheet = null }, Modifier.fillMaxWidth())
        }
        EditorSheet.ASSET -> AssetSearchSheet(state, actions, onDismiss = { sheet = null })
        null -> Unit
    }

    if (pickDate) {
        LastroDatePickerDialog(epochDay = state.epochDay, onPick = { actions.onDate(it); pickDate = false }, onDismiss = { pickDate = false })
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
                TextButton(onClick = { confirmDelete = false; actions.onDeleteAllInstallments() }) {
                    Text("Todas as parcelas", color = LastroColors.Expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false; actions.onDelete() }) {
                    Text("Só esta", color = LastroColors.Expense)
                }
            },
        )
    } else if (confirmDelete) {
        ConfirmDialog(
            title = "Excluir lançamento?",
            text = "Essa ação não pode ser desfeita.",
            confirmLabel = "Excluir",
            onConfirm = { confirmDelete = false; actions.onDelete() },
            onDismiss = { confirmDelete = false },
        )
    }
}

private fun saveLabel(state: EditorState): String {
    val inv = state.invest
    return when {
        inv.active && inv.hit != null && inv.quantity(state.cents) > 0 ->
            "Comprar ${Format.quantity(inv.quantity(state.cents))} ${inv.hit.ticker}"
        inv.active -> "Registrar compra"
        !state.isNew -> "Salvar alterações"
        state.canSplit && state.installments > 1 -> "Registrar em ${state.installments}x"
        else -> "Registrar"
    }
}

private val repeatOptions = listOf(
    null to "Não repete",
    Frequency.WEEKLY to "Toda semana",
    Frequency.MONTHLY to "Todo mês",
    Frequency.YEARLY to "Todo ano",
)

/** Valor digitado em destaque, com a pergunta da aba logo acima. */
@Composable
private fun AmountHeader(state: EditorState, color: Color) {
    val inv = state.invest
    val question = when {
        inv.active && inv.byQuantity -> "Quantas cotas?"
        inv.active -> "Quanto quer investir?"
        state.type == TransactionType.EXPENSE -> "Quanto você gastou?"
        state.type == TransactionType.INCOME -> "Quanto você recebeu?"
        else -> "Quanto vai transferir?"
    }
    val bump = remember { Animatable(1f) }
    LaunchedEffect(state.cents) {
        bump.snapTo(1.06f)
        bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(question, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "question") { q ->
            Text(q, style = MaterialTheme.typography.labelMedium, color = LastroColors.Muted)
        }
        Spacer(Modifier.height(2.dp))
        val style = LastroType.Hero.copy(fontSize = 44.sp, lineHeight = 50.sp)
        val scale = Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value }
        if (inv.active && inv.byQuantity) {
            Text(
                "${state.cents} ${if (state.cents == 1L) "cota" else "cotas"}",
                style = style,
                color = color,
                maxLines = 1,
                modifier = scale,
            )
        } else {
            MoneyText(cents = state.cents, style = style, color = color, reveal = true, modifier = scale)
        }
    }
}

/** Lista de campos no estilo "ajustes": cada linha abre uma folha com as opções. */
@Composable
private fun DetailsCard(state: EditorState, actions: EditorActions, openSheet: (EditorSheet) -> Unit) {
    val today = todayEpochDay()
    val transfer = state.type == TransactionType.TRANSFER
    Column(Modifier.fillMaxWidth().lastroSurface(RoundedCornerShape(24.dp))) {
        if (!transfer) {
            val cat = state.visibleCategories.firstOrNull { it.id == state.categoryId }
            DetailRow(
                label = "Categoria",
                value = cat?.name ?: "Escolher",
                valueColor = if (cat == null) LastroColors.Accent else LastroColors.Ink,
                leading = {
                    if (cat != null) {
                        CategoryGlyph(LastroIcons.category(cat.icon), Color(cat.color), size = 36.dp)
                    } else {
                        RowIcon(Icons.Rounded.Category)
                    }
                },
                onClick = { openSheet(EditorSheet.CATEGORY) },
            )
            RowDivider()
        }
        DetailRow(
            label = if (transfer) "De" else "Conta",
            value = state.selectedAccount?.name ?: "Escolher",
            leading = { RowIcon(if (state.selectedAccount?.isCreditCard == true) Icons.Rounded.CreditCard else Icons.Rounded.AccountBalanceWallet) },
            onClick = { openSheet(EditorSheet.ACCOUNT) },
        )
        if (transfer) {
            RowDivider()
            val to = state.accounts.firstOrNull { it.id == state.toAccountId }
            DetailRow(
                label = "Para",
                value = when {
                    state.toPortfolio -> "Carteira de investimentos"
                    to != null -> to.name
                    else -> "Escolher"
                },
                valueColor = if (to == null && !state.toPortfolio) LastroColors.Accent else LastroColors.Ink,
                leading = { RowIcon(LastroIcons.Transfer) },
                onClick = { if (!state.toPortfolio) openSheet(EditorSheet.TO_ACCOUNT) },
            )
        }
        RowDivider()
        DateRow(state.epochDay, today, actions.onDate, onMore = { openSheet(EditorSheet.DATE) })
        RowDivider()
        NoteRow(state.note, actions.onNote)
        if (state.canSplit) {
            RowDivider()
            DetailRow(
                label = "Parcelas",
                value = if (state.installments <= 1) "À vista" else "${state.installments}x de ${Format.money(state.cents / state.installments)}",
                leading = { RowIcon(Icons.Rounded.CreditCard) },
                onClick = { openSheet(EditorSheet.INSTALLMENTS) },
            )
        }
        if (state.isNew && !(state.canSplit && state.installments > 1)) {
            RowDivider()
            DetailRow(
                label = "Repetir",
                value = repeatOptions.first { it.first == state.repeat }.second,
                valueColor = if (state.repeat == null) LastroColors.Muted else LastroColors.Ink,
                leading = { RowIcon(Icons.Rounded.Repeat) },
                onClick = { openSheet(EditorSheet.REPEAT) },
            )
        }
    }
    if (state.isInstallment) {
        Text(
            "Parcela ${state.installmentNumber} de ${state.installmentCount}. As alterações valem só para esta parcela.",
            style = MaterialTheme.typography.bodySmall,
            color = LastroColors.Muted,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

/** Aba Investir: ativo com cotação ao vivo + quanto o valor digitado compra. */
@Composable
private fun InvestSection(state: EditorState, actions: EditorActions, openSheet: (EditorSheet) -> Unit) {
    val inv = state.invest
    val hit = inv.hit

    // Cartão do ativo
    Column(
        Modifier
            .fillMaxWidth()
            .lastroSurface(RoundedCornerShape(24.dp))
            .clickable { openSheet(EditorSheet.ASSET) }
            .padding(16.dp),
    ) {
        if (hit == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RowIcon(Icons.Rounded.Search)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Escolha um ativo", style = MaterialTheme.typography.titleSmall, color = LastroColors.Accent)
                    Text("Ações, FIIs, ETFs, BDRs e cripto com cotação ao vivo", style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = LastroColors.Faint)
            }
        } else {
            val quote = inv.quote
            Row(verticalAlignment = Alignment.CenterVertically) {
                TickerBadge(hit.ticker, hit.kind)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(hit.ticker, style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                    Text(
                        quote?.name ?: hit.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = LastroColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (quote != null) {
                        MoneyText(quote.priceCents, style = LastroType.Figure, color = LastroColors.Ink, reveal = true)
                        quote.changePct?.let { ChangeChip(it) }
                    } else if (inv.loadingQuote) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = LastroColors.Accent, strokeWidth = 2.dp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val status = when {
                    inv.loadingQuote -> "Buscando cotação…"
                    inv.quoteError != null -> inv.quoteError
                    quote != null && quote.currency != "BRL" -> "Cotação ao vivo, convertida de ${quote.currency} para reais"
                    quote != null -> "Cotação ao vivo · pode ter até 15 min de atraso"
                    else -> ""
                }
                Box(
                    Modifier.size(8.dp).clip(CircleShape).background(
                        when {
                            inv.quoteError != null -> LastroColors.Expense
                            quote != null && !inv.loadingQuote -> LastroColors.Income
                            else -> LastroColors.Faint
                        },
                    ),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    status,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (inv.quoteError != null) LastroColors.Expense else LastroColors.Muted,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(LastroColors.SurfaceHigh).bounceClick(pressed = 0.85f, onClick = actions.onRefreshQuote),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Refresh, "Atualizar cotação", tint = LastroColors.Ink, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (hit != null && !inv.isCrypto) {
        Segmented(
            options = listOf("Por valor (R$)", "Por cotas"),
            selected = if (inv.byQuantity) 1 else 0,
            onSelect = { actions.onByQuantity(it == 1) },
        )
    }

    // Resultado: quanto o valor digitado compra
    AnimatedVisibility(
        visible = hit != null && inv.quote != null && state.cents > 0,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val qty = inv.quantity(state.cents)
        val total = inv.total(state.cents)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(LastroColors.AccentSoft)
                .padding(16.dp),
        ) {
            if (qty <= 0) {
                Text("Não dá para 1 cota", style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                Text(
                    "Cada cota de ${hit?.ticker} custa ${Format.money(inv.price)} agora.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LastroColors.Muted,
                )
            } else {
                Text("VOCÊ COMPRA", style = LastroType.Overline, color = LastroColors.Accent)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${Format.quantity(qty)} ${if (inv.isCrypto) hit?.ticker else if (qty == 1.0) "cota" else "cotas"}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = LastroColors.Ink,
                )
                Text(
                    "${Format.quantity(qty)} × ${Format.money(inv.price)} = ${Format.money(total)}",
                    style = LastroType.FigureSmall,
                    color = LastroColors.Muted,
                )
                val leftover = state.cents - total
                if (!inv.byQuantity && leftover > 0) {
                    Text("Sobram ${Format.money(leftover)} na conta", style = LastroType.FigureSmall, color = LastroColors.Muted)
                }
            }
        }
    }

    Column(Modifier.fillMaxWidth().lastroSurface(RoundedCornerShape(24.dp))) {
        DetailRow(
            label = "Pagar com",
            value = if (inv.payFromAccount) state.selectedAccount?.name ?: "Escolher" else "Não descontar",
            valueColor = if (inv.payFromAccount) LastroColors.Ink else LastroColors.Muted,
            leading = { RowIcon(Icons.Rounded.AccountBalanceWallet) },
            onClick = { openSheet(EditorSheet.ACCOUNT) },
        )
        RowDivider()
        DateRow(state.epochDay, todayEpochDay(), actions.onDate, onMore = { openSheet(EditorSheet.DATE) })
        RowDivider()
        NoteRow(state.note, actions.onNote)
    }
}

@Composable
private fun ChangeChip(pct: Double) {
    val up = pct >= 0
    val color = if (up) LastroColors.Income else LastroColors.Expense
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (up) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(Format.percent(pct.toFloat()) + " hoje", style = LastroType.FigureSmall, color = color)
    }
}

@Composable
private fun TickerBadge(ticker: String, kind: AssetKind) {
    val color = kindColor(kind)
    Box(
        Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            ticker.take(4),
            style = LastroType.FigureSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = color,
            maxLines = 1,
        )
    }
}

private fun kindColor(kind: AssetKind) = when (kind) {
    AssetKind.STOCK -> Color(0xFF7FB7E8)
    AssetKind.REIT -> Color(0xFFB59CF0)
    AssetKind.ETF -> Color(0xFF6FCFC4)
    AssetKind.TREASURY -> Color(0xFFD9F26B)
    AssetKind.FIXED_INCOME -> Color(0xFF8FD3A6)
    AssetKind.CRYPTO -> Color(0xFFE9B872)
    AssetKind.OTHER -> Color(0xFF8E897D)
}

private fun kindName(kind: AssetKind) = when (kind) {
    AssetKind.STOCK -> "Ação"
    AssetKind.REIT -> "FII"
    AssetKind.ETF -> "ETF"
    AssetKind.TREASURY -> "Tesouro"
    AssetKind.FIXED_INCOME -> "Renda fixa"
    AssetKind.CRYPTO -> "Cripto"
    AssetKind.OTHER -> "Outro"
}

/** Busca de ativos: carteira atual quando vazia, resultados ao vivo ao digitar. */
@Composable
private fun AssetSearchSheet(state: EditorState, actions: EditorActions, onDismiss: () -> Unit) {
    val inv = state.invest
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LastroSheet(title = "Escolher ativo", onDismiss = onDismiss) {
        LastroTextField(
            value = inv.query,
            onValueChange = actions.onSearch,
            label = "Buscar por código ou nome (PETR4, MXRF11, BTC…)",
            modifier = Modifier.focusRequester(focus),
        )
        val list = inv.suggestions
        when {
            inv.searching -> Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), color = LastroColors.Accent, strokeWidth = 2.dp)
            }
            inv.searchError != null -> Text(inv.searchError, style = MaterialTheme.typography.bodySmall, color = LastroColors.Expense)
            list.isEmpty() && inv.query.isBlank() -> Text(
                "Digite pelo menos 2 letras. A cotação vem da bolsa em tempo real (atraso de até 15 min).",
                style = MaterialTheme.typography.bodySmall,
                color = LastroColors.Muted,
            )
            list.isEmpty() && inv.query.trim().length >= 2 -> Text(
                "Nada encontrado para \"${inv.query}\".",
                style = MaterialTheme.typography.bodySmall,
                color = LastroColors.Muted,
            )
        }
        if (inv.query.isBlank() && list.isNotEmpty()) {
            Text("NA SUA CARTEIRA", style = LastroType.Overline, color = LastroColors.Muted)
        }
        list.forEach { hit ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { actions.onPickAsset(hit); onDismiss() }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TickerBadge(hit.ticker, hit.kind)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(hit.ticker, style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink)
                    Text(hit.name, style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(kindName(hit.kind), style = MaterialTheme.typography.labelSmall, color = kindColor(hit.kind))
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    valueColor: Color = LastroColors.Ink,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = LastroColors.Faint, modifier = Modifier.size(20.dp))
    }
}

/** Data com atalhos sempre visíveis: Hoje, Ontem e calendário. */
@Composable
private fun DateRow(epochDay: Long, today: Long, onDate: (Long) -> Unit, onMore: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(Icons.Rounded.Today)
        Spacer(Modifier.width(12.dp))
        Text("Data", style = MaterialTheme.typography.bodyMedium, color = LastroColors.Muted, modifier = Modifier.weight(1f))
        val custom = epochDay != today && epochDay != today - 1
        MiniChip("Hoje", epochDay == today) { onDate(today) }
        Spacer(Modifier.width(6.dp))
        MiniChip("Ontem", epochDay == today - 1) { onDate(today - 1) }
        Spacer(Modifier.width(6.dp))
        MiniChip(if (custom) Format.shortDate(epochDay) else "Outra", custom, icon = Icons.Rounded.CalendarMonth, onClick = onMore)
    }
}

@Composable
private fun MiniChip(text: String, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) LastroColors.Accent else LastroColors.SurfaceHigh, label = "chipBg")
    val fg by animateColorAsState(if (selected) LastroColors.OnAccent else LastroColors.Ink, label = "chipFg")
    Row(
        Modifier
            .bounceClick(pressed = 0.9f, onClick = onClick)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .heightIn(min = 34.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
    }
}

@Composable
private fun NoteRow(note: String, onNote: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(Icons.Rounded.EditNote)
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = note,
            onValueChange = onNote,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = LastroColors.Ink),
            cursorBrush = SolidColor(LastroColors.Accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (note.isEmpty()) {
                        Text("Adicionar descrição", style = MaterialTheme.typography.bodyLarge, color = LastroColors.Faint)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(LastroColors.SurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = LastroColors.Muted, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun RowDivider() {
    Box(Modifier.padding(start = 62.dp).fillMaxWidth().height(1.dp).background(LastroColors.Line))
}

@Composable
private fun OptionRow(text: String, selected: Boolean, onClick: () -> Unit, leading: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) LastroColors.AccentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(12.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyLarge, color = LastroColors.Ink, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selecionado", tint = LastroColors.Accent)
    }
}

/** Todas as categorias numa grade de 4 colunas: nada fica cortado. */
@Composable
private fun CategorySheet(state: EditorState, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    LastroSheet(title = "Categoria", onDismiss = onDismiss) {
        state.visibleCategories.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { c ->
                    val on = state.categoryId == c.id
                    val color = Color(c.color)
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (on) color.copy(alpha = 0.12f) else Color.Transparent)
                            .border(1.5.dp, if (on) color else Color.Transparent, RoundedCornerShape(18.dp))
                            .clickable { onPick(c.id) }
                            .padding(vertical = 10.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CategoryGlyph(LastroIcons.category(c.icon), color, size = 46.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            c.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (on) LastroColors.Ink else LastroColors.Muted,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AccountSheet(
    title: String,
    state: EditorState,
    selected: Long?,
    excluded: Long?,
    allowNone: Boolean,
    onPick: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    LastroSheet(title = title, onDismiss = onDismiss) {
        state.accounts.filter { it.id != excluded && !it.archived }.forEach { a ->
            OptionRow(
                a.name,
                selected = a.id == selected,
                onClick = { onPick(a.id) },
                leading = { RowIcon(if (a.isCreditCard) Icons.Rounded.CreditCard else Icons.Rounded.AccountBalanceWallet) },
            )
        }
        if (allowNone) {
            OptionRow(
                "Não descontar de nenhuma conta",
                selected = selected == null,
                onClick = { onPick(null) },
                leading = { RowIcon(Icons.Rounded.Close) },
            )
            Text(
                "Use quando o dinheiro já estava na corretora. Assim o saldo das contas não muda.",
                style = MaterialTheme.typography.bodySmall,
                color = LastroColors.Muted,
            )
        }
    }
}

@Composable
private fun DateSheet(epochDay: Long, onPick: (Long) -> Unit, onCalendar: () -> Unit, onDismiss: () -> Unit) {
    val today = todayEpochDay()
    LastroSheet(title = "Data", onDismiss = onDismiss) {
        listOf(today to "Hoje", today - 1 to "Ontem", today - 2 to "Anteontem").forEach { (day, label) ->
            OptionRow("$label · ${Format.shortDate(day)}", selected = epochDay == day, onClick = { onPick(day) })
        }
        OptionRow(
            "Escolher no calendário",
            selected = epochDay < today - 2 || epochDay > today,
            onClick = onCalendar,
            leading = { RowIcon(Icons.Rounded.CalendarMonth) },
        )
    }
}

/** Seletor de parcelas: − 3x + e o valor de cada parcela. */
@Composable
private fun ColumnScope.InstallmentPicker(count: Int, totalCents: Long, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
    PillRow(Modifier.padding(horizontal = 0.dp)) {
        listOf(2, 3, 6, 10, 12).forEach { n ->
            Pill("${n}x", selected = count == n, onClick = { onChange(if (count == n) 1 else n) })
        }
    }
}
