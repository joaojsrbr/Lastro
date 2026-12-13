package com.lastro.feature.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lastro.core.data.FinanceRepository
import com.lastro.core.data.InvestmentRepository
import com.lastro.core.data.Quote
import com.lastro.core.data.QuoteHit
import com.lastro.core.data.QuoteRepository
import com.lastro.core.data.toAsset
import com.lastro.core.designsystem.Format
import com.lastro.core.domain.CreditCards
import com.lastro.core.model.Account
import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind
import com.lastro.core.model.Frequency
import com.lastro.core.model.Recurring
import com.lastro.core.model.Trade
import com.lastro.core.model.TradeSide
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType
import com.lastro.core.model.advance
import com.lastro.core.model.todayEpochDay
import com.lastro.feature.transactions.navigation.TransactionEditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.roundToLong

data class EditorState(
    val loaded: Boolean = false,
    val id: Long = 0,
    val type: TransactionType = TransactionType.EXPENSE,
    val cents: Long = 0,
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val epochDay: Long = todayEpochDay(),
    val note: String = "",
    val repeat: Frequency? = null,
    val recurringId: Long? = null,
    /** Novo gasto no cartão: em quantas parcelas dividir. */
    val installments: Int = 1,
    /** Lançamento existente que é parcela de uma compra. */
    val installmentGroupId: String? = null,
    val installmentNumber: Int? = null,
    val installmentCount: Int? = null,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val finished: Boolean = false,
    /** Transferência antiga feita para a carteira de investimentos (sem conta de destino). */
    val toPortfolio: Boolean = false,
    val invest: InvestState = InvestState(),
) {
    val isNew: Boolean get() = id == 0L

    val selectedAccount: Account? get() = accounts.firstOrNull { it.id == accountId }

    /** Parcelar só vale para um gasto novo lançado num cartão de crédito. */
    val canSplit: Boolean
        get() = isNew && type == TransactionType.EXPENSE && selectedAccount?.isCreditCard == true

    val isInstallment: Boolean get() = installmentGroupId != null && (installmentCount ?: 0) > 1

    val visibleCategories: List<Category>
        get() = when (type) {
            TransactionType.EXPENSE -> categories.filter { it.kind == CategoryKind.EXPENSE }
            TransactionType.INCOME -> categories.filter { it.kind == CategoryKind.INCOME }
            TransactionType.TRANSFER -> emptyList()
        }

    val canSave: Boolean
        get() = if (invest.active) {
            invest.quantity(cents) > 0 && (!invest.payFromAccount || accountId != null)
        } else {
            cents > 0 && accountId != null &&
                (type != TransactionType.TRANSFER || toPortfolio || (toAccountId != null && toAccountId != accountId))
        }
}

/** Aba "Investir": compra de um ativo com cotação ao vivo. */
data class InvestState(
    val active: Boolean = false,
    val hit: QuoteHit? = null,
    val quote: Quote? = null,
    val loadingQuote: Boolean = false,
    val quoteError: String? = null,
    /** true = o teclado digita número de cotas; false = valor em reais. */
    val byQuantity: Boolean = false,
    /** Desconta o total da conta escolhida (transferência para a carteira). */
    val payFromAccount: Boolean = true,
    val query: String = "",
    val results: List<QuoteHit> = emptyList(),
    val searching: Boolean = false,
    val searchError: String? = null,
    val portfolio: List<Asset> = emptyList(),
) {
    val isCrypto: Boolean get() = hit?.kind == AssetKind.CRYPTO
    val price: Long get() = quote?.priceCents ?: 0L

    /** Quantas cotas o valor digitado compra (cripto aceita fração). */
    fun quantity(input: Long): Double {
        if (price <= 0 || input <= 0) return 0.0
        if (byQuantity && !isCrypto) return input.toDouble()
        val raw = input.toDouble() / price
        return if (isCrypto) floor(raw * 1e8) / 1e8 else floor(raw)
    }

    fun total(input: Long): Long = (quantity(input) * price).roundToLong()

    /** Sugestões quando a busca está vazia: os ativos que já estão na carteira. */
    val suggestions: List<QuoteHit>
        get() = if (query.isBlank()) portfolio.map { QuoteHit(it.ticker, it.name, it.kind) } else results
}

@HiltViewModel
class TransactionEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val finance: FinanceRepository,
    private val investments: InvestmentRepository,
    private val quotes: QuoteRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<TransactionEditorRoute>()
    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val accounts = finance.accounts.first().filter { !it.archived }
            val categories = finance.categories.first()
            val existing = if (route.id != 0L) finance.getTransaction(route.id) else null
            _state.value = if (existing != null) {
                EditorState(
                    loaded = true,
                    id = existing.id,
                    type = existing.type,
                    cents = existing.amount,
                    accountId = existing.accountId,
                    toAccountId = existing.toAccountId,
                    categoryId = existing.categoryId,
                    epochDay = existing.epochDay,
                    note = existing.note,
                    recurringId = existing.recurringId,
                    installmentGroupId = existing.installmentGroupId,
                    installmentNumber = existing.installmentNumber,
                    installmentCount = existing.installmentCount,
                    accounts = finance.accounts.first(),
                    categories = categories,
                    toPortfolio = existing.type == TransactionType.TRANSFER && existing.toAccountId == null,
                )
            } else {
                val type = runCatching { TransactionType.valueOf(route.type) }.getOrDefault(TransactionType.EXPENSE)
                val preset = accounts.firstOrNull { it.id == route.accountId }
                val payInvoice = type == TransactionType.TRANSFER && preset?.isCreditCard == true
                EditorState(
                    loaded = true,
                    type = type,
                    accountId = if (payInvoice) accounts.firstOrNull { !it.isCreditCard }?.id else preset?.id ?: accounts.firstOrNull()?.id,
                    toAccountId = if (payInvoice) preset?.id else null,
                    cents = route.amount.coerceAtLeast(0),
                    note = route.note,
                    accounts = accounts,
                    categories = categories,
                )
            }
        }
        viewModelScope.launch {
            investments.assets.collect { list ->
                _state.update { it.copy(invest = it.invest.copy(portfolio = list.filter { a -> a.kind != AssetKind.FIXED_INCOME && a.kind != AssetKind.TREASURY })) }
            }
        }
    }

    fun setType(type: TransactionType) = _state.update {
        val same = type == it.type && !it.invest.active
        it.copy(
            type = type,
            categoryId = if (same) it.categoryId else null,
            invest = it.invest.copy(active = false),
            cents = if (it.invest.active && it.invest.byQuantity) 0 else it.cents,
        )
    }

    fun startInvest() = _state.update {
        if (!it.isNew) it else it.copy(invest = it.invest.copy(active = true), repeat = null, installments = 1)
    }

    private var searchJob: Job? = null

    fun search(query: String) {
        _state.update { it.copy(invest = it.invest.copy(query = query.take(30), searchError = null)) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _state.update { it.copy(invest = it.invest.copy(results = emptyList(), searching = false)) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350) // espera a pessoa parar de digitar
            _state.update { it.copy(invest = it.invest.copy(searching = true)) }
            val result = quotes.search(query)
            _state.update {
                it.copy(
                    invest = it.invest.copy(
                        searching = false,
                        results = result.getOrDefault(emptyList()),
                        searchError = result.exceptionOrNull()?.let { "Não deu para buscar agora. Verifique a internet." },
                    ),
                )
            }
        }
    }

    private var quoteJob: Job? = null

    fun pickAsset(hit: QuoteHit) {
        _state.update {
            it.copy(
                cents = if (it.invest.byQuantity) 0 else it.cents,
                invest = it.invest.copy(hit = hit, quote = null, quoteError = null, query = "", results = emptyList(), byQuantity = it.invest.byQuantity && hit.kind != AssetKind.CRYPTO),
            )
        }
        refreshQuote()
    }

    fun refreshQuote() {
        val hit = _state.value.invest.hit ?: return
        quoteJob?.cancel()
        quoteJob = viewModelScope.launch {
            _state.update { it.copy(invest = it.invest.copy(loadingQuote = true, quoteError = null)) }
            val result = quotes.quote(hit.ticker, hit.kind)
            _state.update {
                if (it.invest.hit != hit) return@update it
                it.copy(
                    invest = it.invest.copy(
                        loadingQuote = false,
                        quote = result.getOrNull() ?: it.invest.quote,
                        quoteError = result.exceptionOrNull()?.let { e -> e.message?.takeIf { m -> m.isNotBlank() && !m.startsWith("Unable") } ?: "Sem conexão com o serviço de cotações." },
                    ),
                )
            }
        }
    }

    fun setByQuantity(on: Boolean) = _state.update {
        if (it.invest.byQuantity == on || (on && it.invest.isCrypto)) it
        else it.copy(cents = 0, invest = it.invest.copy(byQuantity = on))
    }

    fun setPayFromAccount(on: Boolean) = _state.update { it.copy(invest = it.invest.copy(payFromAccount = on)) }

    fun appendDigits(digits: String) = _state.update {
        val raw = (if (it.cents == 0L) "" else it.cents.toString()) + digits
        val max = if (it.invest.active && it.invest.byQuantity) 7 else 11
        if (raw.length > max) it else it.copy(cents = raw.toLongOrNull() ?: it.cents)
    }

    fun backspace() = _state.update { it.copy(cents = it.cents / 10) }

    fun setAccount(id: Long) = _state.update { it.copy(accountId = id) }
    fun setToAccount(id: Long) = _state.update { it.copy(toAccountId = id) }
    fun setCategory(id: Long) = _state.update { it.copy(categoryId = if (it.categoryId == id) null else id) }
    fun setDate(epochDay: Long) = _state.update { it.copy(epochDay = epochDay) }
    fun setNote(note: String) = _state.update { it.copy(note = note.take(120)) }
    fun setRepeat(frequency: Frequency?) = _state.update {
        it.copy(repeat = frequency, installments = if (frequency != null) 1 else it.installments)
    }
    fun setInstallments(count: Int) = _state.update {
        val n = count.coerceIn(1, MAX_INSTALLMENTS)
        it.copy(installments = n, repeat = if (n > 1) null else it.repeat)
    }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        if (s.invest.active) {
            saveInvestment(s)
            return
        }
        viewModelScope.launch {
            var recurringId = s.recurringId
            val repeat = s.repeat
            if (s.isNew && repeat != null) {
                val name = s.note.ifBlank { s.categories.firstOrNull { it.id == s.categoryId }?.name ?: "Recorrente" }
                recurringId = finance.upsertRecurring(
                    Recurring(
                        name = name,
                        type = s.type,
                        amount = s.cents,
                        accountId = s.accountId!!,
                        toAccountId = if (s.type == TransactionType.TRANSFER) s.toAccountId else null,
                        categoryId = if (s.type == TransactionType.TRANSFER) null else s.categoryId,
                        frequency = repeat,
                        nextEpochDay = repeat.advance(s.epochDay),
                    ),
                )
            }
            val transaction = Transaction(
                    id = s.id,
                    type = s.type,
                    amount = s.cents,
                    accountId = s.accountId!!,
                    toAccountId = if (s.type == TransactionType.TRANSFER && !s.toPortfolio) s.toAccountId else null,
                    categoryId = if (s.type == TransactionType.TRANSFER) null else s.categoryId,
                    epochDay = s.epochDay,
                    note = s.note.trim(),
                    recurringId = recurringId,
                    installmentGroupId = s.installmentGroupId,
                    installmentNumber = s.installmentNumber,
                    installmentCount = s.installmentCount,
                )
            if (s.canSplit && s.installments > 1) {
                finance.insertTransactions(CreditCards.installments(transaction, s.installments))
            } else {
                finance.upsertTransaction(transaction)
            }
            _state.update { it.copy(finished = true) }
        }
    }

    private fun saveInvestment(s: EditorState) {
        val inv = s.invest
        val hit = inv.hit ?: return
        val quote = inv.quote ?: return
        val quantity = inv.quantity(s.cents)
        val total = inv.total(s.cents)
        viewModelScope.launch {
            val existing = inv.portfolio.firstOrNull { it.ticker.equals(hit.ticker, ignoreCase = true) }
                ?: investments.assets.first().firstOrNull { it.ticker.equals(hit.ticker, ignoreCase = true) }
            val assetId = if (existing != null) {
                investments.updatePrice(existing.id, quote.priceCents, todayEpochDay())
                existing.id
            } else {
                investments.upsertAsset(quote.toAsset(hit.kind))
            }
            investments.upsertTrade(
                Trade(assetId = assetId, side = TradeSide.BUY, quantity = quantity, unitPrice = quote.priceCents, epochDay = s.epochDay),
            )
            val from = s.accountId
            if (inv.payFromAccount && from != null) {
                finance.upsertTransaction(
                    Transaction(
                        type = TransactionType.TRANSFER,
                        amount = total,
                        accountId = from,
                        toAccountId = null,
                        epochDay = s.epochDay,
                        note = s.note.trim().ifBlank { "Investimento · ${Format.quantity(quantity)} ${hit.ticker}" },
                    ),
                )
            }
            _state.update { it.copy(finished = true) }
        }
    }

    fun delete() {
        val id = _state.value.id
        if (id == 0L) return
        viewModelScope.launch {
            finance.deleteTransaction(id)
            _state.update { it.copy(finished = true) }
        }
    }

    /** Apaga a compra parcelada inteira (todas as parcelas). */
    fun deleteAllInstallments() {
        val group = _state.value.installmentGroupId ?: return
        viewModelScope.launch {
            finance.deleteInstallmentGroup(group)
            _state.update { it.copy(finished = true) }
        }
    }

    companion object {
        const val MAX_INSTALLMENTS = 48
    }
}
