package com.lastro.feature.portfolio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.lastro.core.data.InvestmentRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PortfolioUiState(
    val loading: Boolean = true,
    val portfolio: Portfolio? = null,
)

@HiltViewModel
class PortfolioViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    private val investments: InvestmentRepository,
) : ViewModel() {

    val state: StateFlow<PortfolioUiState> = observeOverview()
        .map { PortfolioUiState(loading = false, portfolio = it.portfolio) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PortfolioUiState())

    fun saveAsset(asset: Asset) = viewModelScope.launch { investments.upsertAsset(asset) }
}

data class AssetUiState(
    val loading: Boolean = true,
    val holding: Holding? = null,
    val trades: List<Trade> = emptyList(),
    val deleted: Boolean = false,
)

@HiltViewModel
class AssetViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeOverview: ObserveOverviewUseCase,
    private val investments: InvestmentRepository,
) : ViewModel() {

    private val assetId = savedStateHandle.toRoute<AssetRoute>().assetId
    private val deleted = MutableStateFlow(false)

    val state: StateFlow<AssetUiState> = combine(observeOverview(), deleted) { o, gone ->
        AssetUiState(
            loading = false,
            holding = o.portfolio.holdings.firstOrNull { it.asset.id == assetId },
            trades = o.trades.filter { it.assetId == assetId },
            deleted = gone,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssetUiState())

    fun saveAsset(asset: Asset) = viewModelScope.launch { investments.upsertAsset(asset) }

    fun updatePrice(price: Long) = viewModelScope.launch { investments.updatePrice(assetId, price, todayEpochDay()) }

    fun saveTrade(trade: Trade) = viewModelScope.launch { investments.upsertTrade(trade.copy(assetId = assetId)) }

    fun deleteTrade(id: Long) = viewModelScope.launch { investments.deleteTrade(id) }

    fun deleteAsset() = viewModelScope.launch {
        investments.deleteAsset(assetId)
        deleted.value = true
    }
}
