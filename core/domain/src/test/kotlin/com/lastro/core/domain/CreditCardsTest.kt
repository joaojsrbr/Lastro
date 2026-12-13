package com.lastro.core.domain

import com.lastro.core.model.Account
import com.lastro.core.model.AccountType
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CreditCardsTest {

    private val card = Account(
        id = 1, name = "Cartão", type = AccountType.CREDIT_CARD, color = 0,
        closingDay = 3, dueDay = 10, creditLimit = 500_000,
    )
    private val checking = Account(id = 2, name = "Conta", type = AccountType.CHECKING, color = 0)

    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

    private fun expense(id: Long, amount: Long, epochDay: Long) =
        Transaction(id = id, type = TransactionType.EXPENSE, amount = amount, accountId = card.id, epochDay = epochDay)

    private fun payment(id: Long, amount: Long, epochDay: Long) = Transaction(
        id = id, type = TransactionType.TRANSFER, amount = amount, accountId = checking.id, toAccountId = card.id, epochDay = epochDay,
    )

    @Test
    fun purchaseOnClosingDayGoesToNextInvoice() {
        assertEquals(LocalDate.of(2026, 1, 3), CreditCards.closingFor(day(2026, 1, 2), 3))
        assertEquals(LocalDate.of(2026, 2, 3), CreditCards.closingFor(day(2026, 1, 3), 3))
    }

    @Test
    fun dueDateFallsAfterClosing() {
        assertEquals(LocalDate.of(2026, 1, 10), CreditCards.dueDate(LocalDate.of(2026, 1, 3), 10))
        // Fecha dia 28, vence dia 5: o vencimento é no mês seguinte.
        assertEquals(LocalDate.of(2026, 2, 5), CreditCards.dueDate(LocalDate.of(2026, 1, 28), 5))
    }

    @Test
    fun closingDayIsClampedInShortMonths() {
        assertEquals(LocalDate.of(2026, 2, 28), CreditCards.closingDate(YearMonth.of(2026, 2), 31))
    }

    @Test
    fun invoicesAreClosedOpenAndPaidInOrder() {
        val today = day(2026, 2, 6) // fatura de fev fechou dia 3, vence dia 10
        val txs = listOf(
            expense(1, 10_000, day(2026, 1, 1)), // fatura que fecha 03/01 (vence 10/01)
            expense(2, 20_000, day(2026, 1, 20)), // fatura que fecha 03/02 (vence 10/02)
            expense(3, 5_000, day(2026, 2, 5)), // fatura aberta, fecha 03/03
            payment(4, 15_000, day(2026, 1, 9)), // paga a de janeiro e sobra 5.000
        )
        val s = CreditCards.summary(card, txs, today)!!
        assertEquals(3, s.invoices.size)

        val jan = s.invoices[0]
        assertEquals(InvoiceStatus.PAID, jan.status)
        assertEquals(0L, jan.remaining)

        val feb = s.invoices[1]
        assertEquals(InvoiceStatus.CLOSED, feb.status)
        assertEquals(20_000L, feb.total)
        assertEquals(5_000L, feb.paid)
        assertEquals(15_000L, feb.remaining)
        assertEquals(day(2026, 2, 10), feb.dueEpochDay)
        assertEquals(feb, s.toPay)

        assertEquals(InvoiceStatus.OPEN, s.current.status)
        assertEquals(5_000L, s.current.total)
        assertEquals(20_000L, s.used)
        assertEquals(480_000L, s.available)
    }

    @Test
    fun unpaidInvoiceAfterDueDateIsOverdue() {
        val s = CreditCards.summary(card, listOf(expense(1, 10_000, day(2026, 1, 1))), day(2026, 1, 15))!!
        assertEquals(InvoiceStatus.OVERDUE, s.invoices.first().status)
    }

    @Test
    fun installmentsSplitCentsAndFillFutureInvoices() {
        val base = expense(0, 100_00 + 1, day(2026, 1, 20))
        val parts = CreditCards.installments(base, 3, groupId = "g")
        assertEquals(listOf(3335L, 3333L, 3333L), parts.map { it.amount })
        assertEquals(base.amount, parts.sumOf { it.amount })
        assertEquals(listOf(1, 2, 3), parts.map { it.installmentNumber })
        assertEquals(day(2026, 3, 20), parts[2].epochDay)

        val s = CreditCards.summary(card, parts.mapIndexed { i, t -> t.copy(id = i + 1L) }, day(2026, 1, 25))!!
        assertEquals(listOf(InvoiceStatus.OPEN, InvoiceStatus.FUTURE, InvoiceStatus.FUTURE), s.invoices.map { it.status })
        assertEquals(base.amount, s.used)
    }

    @Test
    fun cardWithoutSetupHasNoSummary() {
        assertNull(CreditCards.summary(card.copy(closingDay = null), emptyList(), day(2026, 1, 1)))
    }
}
