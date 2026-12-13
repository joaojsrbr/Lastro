package com.lastro.feature.transactions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastro.core.designsystem.Format
import com.lastro.core.designsystem.component.EmptyState
import com.lastro.core.designsystem.component.HeroCard
import com.lastro.core.designsystem.component.LastroCard
import com.lastro.core.designsystem.component.LastroSheet
import com.lastro.core.designsystem.component.MoneyText
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.ProgressLine
import com.lastro.core.designsystem.component.RoundIconButton
import com.lastro.core.designsystem.component.ScreenHeader
import com.lastro.core.designsystem.component.SectionHeader
import com.lastro.core.designsystem.component.enterAnimation
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.LastroType
import com.lastro.core.domain.Invoice
import com.lastro.core.domain.InvoiceStatus
import com.lastro.core.model.Account
import com.lastro.core.ui.CardSetupFields
import com.lastro.core.ui.TransactionRow
import com.lastro.core.ui.parseDay

@Composable
internal fun CardEntry(
    onBack: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onPayInvoice: (cardId: Long, amount: Long, note: String) -> Unit,
    viewModel: CardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CardScreen(
        state = state,
        onBack = onBack,
        onSelect = viewModel::select,
        onOpenTransaction = onOpenTransaction,
        onPay = { invoice ->
            val account = state.account ?: return@CardScreen
            onPayInvoice(account.id, invoice.remaining, "Pagamento da fatura de ${Format.month(invoice.month).lowercase(Format.locale)}")
        },
        onSaveSetup = viewModel::saveSetup,
    )
}

fun invoiceStatusLabel(status: InvoiceStatus) = when (status) {
    InvoiceStatus.FUTURE -> "Futura"
    InvoiceStatus.OPEN -> "Aberta"
    InvoiceStatus.CLOSED -> "Fechada"
    InvoiceStatus.OVERDUE -> "Vencida"
    InvoiceStatus.PAID -> "Paga"
}

@Composable
internal fun CardScreen(
    state: CardUiState,
    onBack: () -> Unit,
    onSelect: (Int) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onPay: (Invoice) -> Unit,
    onSaveSetup: (closingDay: Int, dueDay: Int, creditLimit: Long) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    val account = state.account
    val summary = state.summary

    LazyColumn(
        Modifier.fillMaxSize().background(LastroColors.Background),
        contentPadding = PaddingValues(bottom = 48.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                title = account?.name ?: "",
                subtitle = "Cartão de crédito",
                onBack = onBack,
            ) {
                if (account != null) {
                    RoundIconButton(Icons.Rounded.Edit, "Fechamento, vencimento e limite", { editing = true }, tint = LastroColors.Muted)
                }
            }
        }

        if (account != null && summary == null && !state.loading) {
            item(key = "setup") {
                LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp).enterAnimation(1), contentPadding = PaddingValues(0.dp)) {
                    EmptyState(
                        title = "Configure a fatura",
                        body = "Informe o dia do fechamento e o do vencimento para ver as faturas, as parcelas futuras e pagar a fatura por aqui.",
                        action = "Configurar",
                        onAction = { editing = true },
                        icon = Icons.Rounded.CreditCard,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text("Saldo do cartão", style = LastroType.Caption, color = LastroColors.Muted)
                    MoneyText(state.balance, style = LastroType.Amount, color = if (state.balance < 0) LastroColors.Expense else LastroColors.Ink)
                }
            }
        }

        if (summary != null) {
            val invoice = summary.invoices[state.selected]
            item(key = "invoice") {
                HeroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(1)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoundIconButton(
                            Icons.Rounded.ChevronLeft,
                            "Fatura anterior",
                            { if (state.selected > 0) onSelect(state.selected - 1) },
                            tint = if (state.selected > 0) Color.White else Color.White.copy(alpha = 0.3f),
                            background = Color.White.copy(alpha = 0.14f),
                        )
                        AnimatedContent(
                            targetState = invoice.month,
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                (slideInHorizontally { dir * it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -dir * it / 3 } + fadeOut())
                            },
                            label = "invoiceMonth",
                            modifier = Modifier.weight(1f),
                        ) { m ->
                            Text(
                                "Fatura de ${Format.month(m).lowercase(Format.locale)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        val hasNext = state.selected < summary.invoices.lastIndex
                        RoundIconButton(
                            Icons.Rounded.ChevronRight,
                            "Próxima fatura",
                            { if (hasNext) onSelect(state.selected + 1) },
                            tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.3f),
                            background = Color.White.copy(alpha = 0.14f),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        invoiceStatusLabel(invoice.status).uppercase(Format.locale),
                        style = LastroType.Overline,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    MoneyText(invoice.total, style = LastroType.Hero, color = Color.White, animate = true)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Fecha em ${Format.shortDate(invoice.closingEpochDay)} · vence em ${Format.shortDate(invoice.dueEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    if (invoice.paid > 0 && invoice.remaining > 0) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Falta pagar ", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                            MoneyText(invoice.remaining, style = LastroType.FigureSmall, color = Color.White)
                        }
                    }
                }
            }

            val canPay = invoice.remaining > 0 && invoice.status != InvoiceStatus.FUTURE
            if (canPay) {
                item(key = "pay") {
                    PrimaryButton(
                        text = if (invoice.status == InvoiceStatus.OPEN) "Adiantar pagamento" else "Pagar fatura",
                        onClick = { onPay(invoice) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            }

            val limit = account?.creditLimit ?: 0L
            if (limit > 0) {
                item(key = "limit") {
                    LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(2)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Limite disponível", style = MaterialTheme.typography.titleSmall, color = LastroColors.Ink, modifier = Modifier.weight(1f))
                            val available = summary.available ?: 0L
                            MoneyText(available, color = if (available < 0) LastroColors.Expense else LastroColors.Ink)
                        }
                        Spacer(Modifier.height(10.dp))
                        val fraction = summary.used.toFloat() / limit
                        ProgressLine(fraction, if (fraction > 0.9f) LastroColors.Expense else LastroColors.Accent)
                        Spacer(Modifier.height(8.dp))
                        Row {
                            Text("Usado ", style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted)
                            MoneyText(summary.used, style = LastroType.FigureSmall, color = LastroColors.Muted)
                            Text(" de ", style = MaterialTheme.typography.bodySmall, color = LastroColors.Muted)
                            MoneyText(limit, style = LastroType.FigureSmall, color = LastroColors.Muted)
                        }
                    }
                }
            }

            item(key = "items-h") {
                SectionHeader("Lançamentos da fatura", Modifier.padding(horizontal = 20.dp))
            }
            if (state.items.isEmpty()) {
                item(key = "empty") {
                    LastroCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentPadding = PaddingValues(0.dp)) {
                        EmptyState(
                            title = "Nenhuma compra nesta fatura",
                            body = "Gastos lançados neste cartão aparecem aqui, separados pela data do fechamento.",
                        )
                    }
                }
            } else {
                item(key = "items") {
                    LastroCard(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp).enterAnimation(3),
                        contentPadding = PaddingValues(vertical = 6.dp),
                    ) {
                        state.items.forEach { item -> TransactionRow(item, onClick = { onOpenTransaction(item.id) }) }
                    }
                }
            }
        }
    }

    if (editing && account != null) {
        CardSetupSheet(
            account = account,
            onSave = { closing, due, limit -> onSaveSetup(closing, due, limit); editing = false },
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun CardSetupSheet(
    account: Account,
    onSave: (closingDay: Int, dueDay: Int, creditLimit: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var closing by remember { mutableStateOf(account.closingDay?.toString() ?: "") }
    var due by remember { mutableStateOf(account.dueDay?.toString() ?: "") }
    var limit by remember { mutableLongStateOf(account.creditLimit) }
    LastroSheet(title = "Fatura do cartão", onDismiss = onDismiss) {
        CardSetupFields(closing, { closing = it }, due, { due = it }, limit, { limit = it })
        val closingDay = parseDay(closing)
        val dueDay = parseDay(due)
        Spacer(Modifier.width(1.dp))
        PrimaryButton(
            "Salvar",
            onClick = { if (closingDay != null && dueDay != null) onSave(closingDay, dueDay, limit) },
            enabled = closingDay != null && dueDay != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
