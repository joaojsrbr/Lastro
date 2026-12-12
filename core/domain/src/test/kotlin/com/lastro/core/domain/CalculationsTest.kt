package com.lastro.core.domain

import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.Trade
import com.lastro.core.model.TradeSide
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationsTest {

    @Test
    fun averagePriceIsWeightedAndSellsRealizeProfit() {
        val asset = Asset(id = 1, ticker = "ITSA4", name = "Itaúsa", kind = AssetKind.STOCK, currentPrice = 1200)
        val trades = listOf(
            Trade(id = 1, assetId = 1, side = TradeSide.BUY, quantity = 100.0, unitPrice = 1000, epochDay = 1),
            Trade(id = 2, assetId = 1, side = TradeSide.BUY, quantity = 100.0, unitPrice = 1100, epochDay = 2),
            Trade(id = 3, assetId = 1, side = TradeSide.SELL, quantity = 50.0, unitPrice = 1300, epochDay = 3),
        )
        val h = Calculations.portfolio(listOf(asset), trades).holdings.single()
        assertEquals(150.0, h.quantity, 1e-9)
        assertEquals(1050L, h.averagePrice)
        assertEquals(50L * 250L, h.realized)
        assertEquals(150L * 1200L, h.marketValue)
    }
}
