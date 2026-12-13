package com.lastro.core.domain

import com.lastro.core.model.Account
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

enum class InvoiceStatus {
    /** Ainda vai abrir (só tem parcelas futuras). */
    FUTURE,
    /** Fatura atual, recebendo compras. */
    OPEN,
    /** Fechada, aguardando pagamento até o vencimento. */
    CLOSED,
    /** Venceu e não foi paga por completo. */
    OVERDUE,
    /** Quitada. */
    PAID,
}

/**
 * Uma fatura do cartão. O período vai de [startEpochDay] até a véspera de [closingEpochDay]:
 * compras feitas no próprio dia do fechamento já entram na fatura seguinte ("melhor dia de compra").
 */
data class Invoice(
    val accountId: Long,
    val startEpochDay: Long,
    val closingEpochDay: Long,
    val dueEpochDay: Long,
    /** Compras − estornos no período, em centavos. */
    val total: Long,
    /** Quanto dos pagamentos feitos ao cartão foi usado para quitar esta fatura. */
    val paid: Long,
    val status: InvoiceStatus,
    val transactions: List<Transaction>,
) {
    val remaining: Long get() = (total - paid).coerceAtLeast(0)

    /** Mês de referência da fatura (o do vencimento), como os bancos mostram. */
    val month: YearMonth get() = YearMonth.from(LocalDate.ofEpochDay(dueEpochDay))
}

data class CardSummary(
    val account: Account,
    /** Faturas em ordem cronológica, incluindo as futuras com parcelas. */
    val invoices: List<Invoice>,
    /** Fatura aberta agora. */
    val current: Invoice,
    /** Fatura fechada mais antiga ainda com saldo a pagar, se houver. */
    val toPay: Invoice?,
    /** Dívida total no cartão (inclui parcelas futuras). */
    val used: Long,
) {
    /** Limite disponível, ou null se o limite não foi informado. */
    val available: Long? get() = if (account.creditLimit > 0) account.creditLimit - used else null
}

object CreditCards {

    /** Data de fechamento no mês (dias 29–31 caem no último dia em meses curtos). */
    fun closingDate(month: YearMonth, closingDay: Int): LocalDate =
        month.atDay(closingDay.coerceIn(1, month.lengthOfMonth()))

    /** Vencimento da fatura que fecha em [closing]: o próximo [dueDay] depois do fechamento. */
    fun dueDate(closing: LocalDate, dueDay: Int): LocalDate {
        var month = YearMonth.from(closing)
        if (dueDay <= closing.dayOfMonth) month = month.plusMonths(1)
        return month.atDay(dueDay.coerceIn(1, month.lengthOfMonth()))
    }

    /** Fechamento da fatura em que cai uma compra feita em [epochDay]. */
    fun closingFor(epochDay: Long, closingDay: Int): LocalDate {
        val date = LocalDate.ofEpochDay(epochDay)
        val sameMonth = closingDate(YearMonth.from(date), closingDay)
        return if (date.isBefore(sameMonth)) sameMonth else closingDate(YearMonth.from(date).plusMonths(1), closingDay)
    }

    /** Quanto um lançamento soma (positivo) ou abate (negativo) na fatura do cartão [cardId]. */
    private fun charge(t: Transaction, cardId: Long): Long = when {
        t.type == TransactionType.EXPENSE && t.accountId == cardId -> t.amount
        t.type == TransactionType.INCOME && t.accountId == cardId -> -t.amount // estorno, cashback
        t.type == TransactionType.TRANSFER && t.accountId == cardId -> t.amount // saque, transferência a partir do cartão
        else -> 0L
    }

    private fun isPayment(t: Transaction, cardId: Long) =
        t.type == TransactionType.TRANSFER && t.toAccountId == cardId && t.accountId != cardId

    /**
     * Monta as faturas de um cartão. Pagamentos (transferências para o cartão) quitam as faturas
     * da mais antiga para a mais nova, como os bancos fazem; sobras viram crédito para as próximas.
     * Retorna null se o cartão ainda não tem fechamento e vencimento configurados.
     */
    fun summary(account: Account, transactions: List<Transaction>, todayEpochDay: Long): CardSummary? {
        val closingDay = account.closingDay ?: return null
        val dueDay = account.dueDay ?: return null
        if (!account.isCreditCard) return null

        val own = transactions.filter { it.accountId == account.id || it.toAccountId == account.id }
        val charges = own.filter { charge(it, account.id) != 0L }
        var credit = own.filter { isPayment(it, account.id) }.sumOf { it.amount }
        // Saldo inicial negativo é dívida anterior ao app; positivo é crédito no cartão.
        var openingDebt = 0L
        if (account.initialBalance < 0) openingDebt = -account.initialBalance else credit += account.initialBalance
        val applied = minOf(openingDebt, credit)
        credit -= applied

        val today = LocalDate.ofEpochDay(todayEpochDay)
        val currentClosing = closingFor(todayEpochDay, closingDay)
        val byClosing = charges.groupBy { closingFor(it.epochDay, closingDay) }
        val first = (byClosing.keys + currentClosing).min()
        val last = (byClosing.keys + currentClosing).max()

        val invoices = mutableListOf<Invoice>()
        var month = YearMonth.from(first)
        while (!month.isAfter(YearMonth.from(last))) {
            val closing = closingDate(month, closingDay)
            val start = closingDate(month.minusMonths(1), closingDay)
            val items = byClosing[closing].orEmpty().sortedWith(compareByDescending<Transaction> { it.epochDay }.thenByDescending { it.id })
            val total = items.sumOf { charge(it, account.id) }
            val paid = if (total > 0) minOf(total, credit) else 0L
            credit -= paid
            if (total < 0) credit += -total // estorno maior que as compras vira crédito
            val due = dueDate(closing, dueDay)
            val status = when {
                closing == currentClosing -> InvoiceStatus.OPEN
                closing.isAfter(currentClosing) -> InvoiceStatus.FUTURE
                total - paid <= 0 -> InvoiceStatus.PAID
                due.isBefore(today) -> InvoiceStatus.OVERDUE
                else -> InvoiceStatus.CLOSED
            }
            if (items.isNotEmpty() || closing == currentClosing) {
                invoices += Invoice(
                    accountId = account.id,
                    startEpochDay = start.toEpochDay(),
                    closingEpochDay = closing.toEpochDay(),
                    dueEpochDay = due.toEpochDay(),
                    total = total,
                    paid = paid,
                    status = status,
                    transactions = items,
                )
            }
            month = month.plusMonths(1)
        }

        val used = (openingDebt - applied) + invoices.sumOf { it.remaining }
        return CardSummary(
            account = account,
            invoices = invoices,
            current = invoices.first { it.status == InvoiceStatus.OPEN },
            toPay = invoices.firstOrNull { it.status == InvoiceStatus.CLOSED || it.status == InvoiceStatus.OVERDUE },
            used = used,
        )
    }

    /**
     * Divide uma compra em [count] parcelas mensais. Os centavos que sobram da divisão vão
     * na primeira parcela, como fazem as maquininhas. A parcela N cai N−1 meses depois da compra.
     */
    fun installments(base: Transaction, count: Int, groupId: String = UUID.randomUUID().toString()): List<Transaction> {
        require(count >= 1)
        if (count == 1) return listOf(base)
        val each = base.amount / count
        val remainder = base.amount - each * count
        val date = LocalDate.ofEpochDay(base.epochDay)
        return (0 until count).map { i ->
            base.copy(
                id = 0,
                amount = each + if (i == 0) remainder else 0,
                epochDay = date.plusMonths(i.toLong()).toEpochDay(),
                installmentGroupId = groupId,
                installmentNumber = i + 1,
                installmentCount = count,
            )
        }
    }
}
