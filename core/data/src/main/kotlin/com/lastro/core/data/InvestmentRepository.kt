package com.lastro.core.data

import com.lastro.core.database.AssetDao
import com.lastro.core.database.DatabaseTransactor
import com.lastro.core.database.TradeDao
import com.lastro.core.database.asEntity
import com.lastro.core.database.asModel
import com.lastro.core.model.Asset
import com.lastro.core.model.Trade
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface InvestmentRepository {
    val assets: Flow<List<Asset>>
    val trades: Flow<List<Trade>>

    suspend fun upsertAsset(asset: Asset): Long
    suspend fun deleteAsset(id: Long)
    suspend fun updatePrice(assetId: Long, price: Long, epochDay: Long)

    suspend fun upsertTrade(trade: Trade): Long
    suspend fun deleteTrade(id: Long)
}

internal class OfflineInvestmentRepository @Inject constructor(
    private val assetDao: AssetDao,
    private val tradeDao: TradeDao,
    private val transactor: DatabaseTransactor,
) : InvestmentRepository {

    override val assets: Flow<List<Asset>> = assetDao.observeAll().map { l -> l.map { it.asModel() } }
    override val trades: Flow<List<Trade>> = tradeDao.observeAll().map { l -> l.map { it.asModel() } }

    override suspend fun upsertAsset(asset: Asset): Long = assetDao.upsert(asset.asEntity())

    override suspend fun deleteAsset(id: Long) {
        transactor.run {
            tradeDao.deleteByAsset(id)
            assetDao.delete(id)
        }
    }

    override suspend fun updatePrice(assetId: Long, price: Long, epochDay: Long) =
        assetDao.updatePrice(assetId, price, epochDay)

    override suspend fun upsertTrade(trade: Trade): Long = tradeDao.upsert(trade.asEntity())

    override suspend fun deleteTrade(id: Long) = tradeDao.delete(id)
}
