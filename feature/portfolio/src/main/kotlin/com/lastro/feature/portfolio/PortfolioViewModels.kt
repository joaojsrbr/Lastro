package com.lastro.feature.portfolio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lastro.core.data.InvestmentRepository
import com.lastro.core.data.LiveQuote
import com.lastro.core.data.Quote
import com.lastro.core.data.QuoteRange
import com.lastro.core.data.QuoteRepository
import com.lastro.core.data.isQuotable
import com.lastro.core.domain.Holding
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.domain.Portfolio
import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.Trade
import com.lastro.core.model.todayEpochDay
import com.lastro.feature.portfolio.navigation.AssetRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToLong

/** Uma posição da carteira com a cotação ao vivo (quando houver). */
data class HoldingUi(
    val holding: Holding,
    val quote: LiveQuote?,
    /** Quanto a posição ganhou/perdeu desde o fechamento anterior, em centavos. */
    val dayChange: Long?,
    val dayChangePct: Float?,
    val failed: Boolean,
) {
    val live: Boolean get() = quote != null
    val asset: Asset get() = holding.asset
}

enum class PortfolioSort(val label: String) { VALUE("Maior posição"), DAY("Variação do dia"), RESULT("Resultado") }

data class PortfolioUiState(
    val loading: Boolean = true,
    val portfolio: Portfolio? = null,
    val rows: List<HoldingUi> = emptyList(),
    val kinds: List<AssetKind> = emptyList(),
    val filter: AssetKind? = null,
    val sort: PortfolioSort = PortfolioSort.VALUE,
    val dayChange: Long? = null,
    val dayChangePct: Float? = null,
    val refreshing: Boolean = false,
    val lastRefreshMillis: Long? = null,
    val offline: Boolean = false,
    val failedTickers: List<String> = emptyList(),
    val hasLiveAssets: Boolean = false,
)

internal fun holdingUi(h: Holding, quote: LiveQuote?, failed: Boolean): HoldingUi {
    val perUnit = quote?.dayChangePerUnit
    val change = if (perUnit != null && h.quantity > 0) (h.quantity * perUnit).roundToLong() else null
    return HoldingUi(h, quote, change, if (change != null) quote?.dayChangePct else null, failed)
}

@HiltViewModel
class PortfolioViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    private val investments: InvestmentRepository,
    private val quotes: QuoteRepository,
) : ViewModel() {

    private val filter = MutableStateFlow<AssetKind?>(null)
    private val sort = MutableStateFlow(PortfolioSort.VALUE)

    val state: StateFlow<PortfolioUiState> = combine(
        observeOverview(),
        quotes.liveQuotes,
        quotes.status,
        filter,
        sort,
    ) { overview, live, status, kindFilter, sortBy ->
        val p = overview.portfolio
        val all = p.holdings.map { h -> holdingUi(h, live[h.asset.id], h.asset.id in status.failedAssetIds) }
        val withChange = all.filter { it.dayChange != null }
        val dayChange = withChange.takeIf { it.isNotEmpty() }?.sumOf { it.dayChange!! }
        // Base da variação do dia: valor das mesmas posições no fechamento anterior.
        val dayBase = withChange.sumOf { it.holding.marketValue - it.dayChange!! }
        val kinds = p.holdings.map { it.asset.kind }.distinct().sortedBy { it.ordinal }
        val activeFilter = kindFilter?.takeIf { it in kinds }
        val rows = all
            .filter { activeFilter == null || it.asset.kind == activeFilter }
            .sortedWith(
                compareBy<HoldingUi> { it.holding.quantity <= 0 }.then(
                    when (sortBy) {
                        PortfolioSort.VALUE -> compareByDescending<HoldingUi> { it.holding.marketValue }
                        PortfolioSort.DAY -> compareByDescending<HoldingUi> { it.dayChangePct ?: Float.NEGATIVE_INFINITY }
                        PortfolioSort.RESULT -> compareByDescending<HoldingUi> { it.holding.resultPct }
                    },
                ),
            )
        PortfolioUiState(
            loading = false,
            portfolio = p,
            rows = rows,
            kinds = kinds,
            filter = activeFilter,
            sort = sortBy,
            dayChange = dayChange,
            dayChangePct = if (dayChange != null && dayBase > 0) dayChange.toFloat() / dayBase else null,
            refreshing = status.refreshing,
            lastRefreshMillis = status.lastRefreshMillis,
            offline = status.offline,
            failedTickers = all.filter { it.failed && it.holding.quantity > 0 }.map { it.asset.ticker.uppercase() },
            hasLiveAssets = p.holdings.any { it.asset.kind.isQuotable },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PortfolioUiState())

    init {
        viewModelScope.launch { quotes.refresh(force = false) }
    }

    fun refresh() = viewModelScope.launch { quotes.refresh(force = true) }

    fun setFilter(kind: AssetKind?) { filter.value = kind }
    fun setSort(s: PortfolioSort) { sort.value = s }

    suspend fun lookup(ticker: String, kind: AssetKind): Result<Quote> = quotes.quote(ticker, kind)

    fun saveAsset(asset: Asset) = viewModelScope.launch {
        investments.upsertAsset(asset)
        quotes.refresh(force = false) // busca a cotação do ativo novo
    }
}

data class AssetUiState(
    val loading: Boolean = true,
    val holding: Holding? = null,
    val row: HoldingUi? = null,
    val trades: List<Trade> = emptyList(),
    val deleted: Boolean = false,
    val refreshing: Boolean = false,
    val range: QuoteRange = QuoteRange.MONTH,
    /** null = carregando ou indisponível; ver [historyLoading]. */
    val history: List<Long>? = null,
    val historyLoading: Boolean = false,
)

@HiltViewModel
class AssetViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeOverview: ObserveOverviewUseCase,
    private val investments: InvestmentRepository,
    private val quotes: QuoteRepository,
) : ViewModel() {

    private val assetId = savedStateHandle.toRoute<AssetRoute>().assetId
    private val deleted = MutableStateFlow(false)

    private data class Chart(val range: QuoteRange = QuoteRange.MONTH, val values: List<Long>? = null, val loading: Boolean = false)
    private val chart = MutableStateFlow(Chart())
    private var loadedFor: Pair<String, QuoteRange>? = null

    val state: StateFlow<AssetUiState> = combine(observeOverview(), quotes.liveQuotes, quotes.status, deleted, chart) { o, live, status, gone, c ->
        val h = o.portfolio.holdings.firstOrNull { it.asset.id == assetId }
        AssetUiState(
            loading = false,
            holding = h,
            row = h?.let { holdingUi(it, live[assetId], assetId in status.failedAssetIds) },
            trades = o.trades.filter { it.assetId == assetId },
            deleted = gone,
            refreshing = status.refreshing,
            range = c.range,
            history = c.values,
            historyLoading = c.loading,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetUiState())

    /** Carrega o gráfico quando o ativo aparece (ou muda de código). */
    fun ensureHistory(asset: Asset) {
        val key = asset.ticker to chart.value.range
        if (!asset.kind.isQuotable || loadedFor == key) return
        loadedFor = key
        loadHistory(asset, chart.value.range)
    }

    fun setRange(asset: Asset, range: QuoteRange) {
        if (range == chart.value.range) return
        loadedFor = asset.ticker to range
        loadHistory(asset, range)
    }

    private fun loadHistory(asset: Asset, range: QuoteRange) = viewModelScope.launch {
        chart.value = chart.value.copy(range = range, loading = true)
        val values = quotes.history(asset, range)
        if (chart.value.range == range) chart.value = Chart(range, values, loading = false)
    }

    fun refreshQuote() = viewModelScope.launch {
        quotes.refresh(force = true)
        state.value.holding?.asset?.let { loadedFor = null; ensureHistory(it) }
    }

    fun saveAsset(asset: Asset) = viewModelScope.launch {
        investments.upsertAsset(asset)
        quotes.refresh(force = true)
    }

    suspend fun lookup(ticker: String, kind: AssetKind): Result<Quote> = quotes.quote(ticker, kind)

    fun updatePrice(price: Long) = viewModelScope.launch { investments.updatePrice(assetId, price, todayEpochDay()) }

    fun saveTrade(trade: Trade) = viewModelScope.launch { investments.upsertTrade(trade.copy(assetId = assetId)) }

    fun deleteTrade(id: Long) = viewModelScope.launch { investments.deleteTrade(id) }

    fun deleteAsset() = viewModelScope.launch {
        investments.deleteAsset(assetId)
        deleted.value = true
    }
}
