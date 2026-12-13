package com.lastro.feature.portfolio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lastro.core.data.InvestmentRepository
import com.lastro.core.data.QuoteRepository
import com.lastro.core.data.isQuotable
import com.lastro.core.domain.Holding
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.domain.Portfolio
import com.lastro.core.model.Asset
import com.lastro.core.model.Trade
import com.lastro.core.model.todayEpochDay
import com.lastro.feature.portfolio.navigation.AssetRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PortfolioUiState(
    val loading: Boolean = true,
    val portfolio: Portfolio? = null,
    val refreshing: Boolean = false,
    /** Resultado da última atualização de cotações, para mostrar uma vez. */
    val refreshMessage: String? = null,
)

@HiltViewModel
class PortfolioViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    private val investments: InvestmentRepository,
    private val quotes: QuoteRepository,
) : ViewModel() {

    private val refresh = MutableStateFlow(false to (null as String?))

    val state: StateFlow<PortfolioUiState> = combine(observeOverview(), refresh) { o, r ->
        PortfolioUiState(loading = false, portfolio = o.portfolio, refreshing = r.first, refreshMessage = r.second)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PortfolioUiState())

    init {
        // Ao abrir a carteira, puxa as cotações do dia sem a pessoa pedir.
        refreshQuotes(silent = true)
    }

    fun refreshQuotes(silent: Boolean = false) {
        if (refresh.value.first) return
        viewModelScope.launch {
            refresh.value = true to null
            val r = quotes.refreshPortfolio()
            val message = when {
                silent && r.failed.isEmpty() -> null
                r.updated == 0 && r.failed.isEmpty() -> "Nenhum ativo com cotação em bolsa na carteira."
                r.failed.isEmpty() -> "Cotações atualizadas (${r.updated})."
                r.updated == 0 -> "Não deu para buscar as cotações. Verifique a internet."
                else -> "Atualizadas ${r.updated}; sem cotação: ${r.failed.joinToString()}."
            }
            refresh.value = false to message
        }
    }

    fun consumeMessage() {
        refresh.value = refresh.value.first to null
    }

    fun saveAsset(asset: Asset) = viewModelScope.launch {
        val id = investments.upsertAsset(asset)
        // Ativo novo de bolsa: já busca o preço real.
        if (asset.id == 0L && id > 0 && asset.kind.isQuotable) {
            quotes.quote(asset.ticker, asset.kind).onSuccess { investments.updatePrice(id, it.priceCents, todayEpochDay()) }
        }
    }
}

data class AssetUiState(
    val loading: Boolean = true,
    val holding: Holding? = null,
    val trades: List<Trade> = emptyList(),
    val deleted: Boolean = false,
    val fetching: Boolean = false,
    val fetchError: String? = null,
    /** Variação do dia da última cotação ao vivo. */
    val changePct: Double? = null,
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
    private val live = MutableStateFlow(LiveQuote())

    private data class LiveQuote(val fetching: Boolean = false, val error: String? = null, val changePct: Double? = null)

    val state: StateFlow<AssetUiState> = combine(observeOverview(), deleted, live) { o, gone, l ->
        AssetUiState(
            loading = false,
            holding = o.portfolio.holdings.firstOrNull { it.asset.id == assetId },
            trades = o.trades.filter { it.assetId == assetId },
            deleted = gone,
            fetching = l.fetching,
            fetchError = l.error,
            changePct = l.changePct,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetUiState())

    init {
        fetchLive()
    }

    /** Busca a cotação real na bolsa e grava como preço de hoje. */
    fun fetchLive() = viewModelScope.launch {
        val asset = investments.assets.first().firstOrNull { it.id == assetId } ?: return@launch
        if (!asset.kind.isQuotable || live.value.fetching) return@launch
        live.value = live.value.copy(fetching = true, error = null)
        quotes.quote(asset.ticker, asset.kind)
            .onSuccess {
                investments.updatePrice(assetId, it.priceCents, todayEpochDay())
                live.value = LiveQuote(changePct = it.changePct)
            }
            .onFailure { live.value = live.value.copy(fetching = false, error = "Sem cotação ao vivo para ${asset.ticker} agora.") }
    }

    fun saveAsset(asset: Asset) = viewModelScope.launch { investments.upsertAsset(asset) }

    fun updatePrice(price: Long) = viewModelScope.launch { investments.updatePrice(assetId, price, todayEpochDay()) }

    fun saveTrade(trade: Trade) = viewModelScope.launch { investments.upsertTrade(trade.copy(assetId = assetId)) }

    fun deleteTrade(id: Long) = viewModelScope.launch { investments.deleteTrade(id) }

    fun deleteAsset() = viewModelScope.launch {
        investments.deleteAsset(assetId)
        deleted.value = true
    }
}
