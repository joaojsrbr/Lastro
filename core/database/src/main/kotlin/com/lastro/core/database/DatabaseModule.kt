package com.lastro.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LastroDatabase =
        Room.databaseBuilder(context, LastroDatabase::class.java, "lastro.db").build()

    @Provides fun accountDao(db: LastroDatabase): AccountDao = db.accountDao()
    @Provides fun categoryDao(db: LastroDatabase): CategoryDao = db.categoryDao()
    @Provides fun transactionDao(db: LastroDatabase): TransactionDao = db.transactionDao()
    @Provides fun recurringDao(db: LastroDatabase): RecurringDao = db.recurringDao()
    @Provides fun budgetDao(db: LastroDatabase): BudgetDao = db.budgetDao()
    @Provides fun goalDao(db: LastroDatabase): GoalDao = db.goalDao()
    @Provides fun assetDao(db: LastroDatabase): AssetDao = db.assetDao()
    @Provides fun tradeDao(db: LastroDatabase): TradeDao = db.tradeDao()
}

/** Abstração para executar várias escritas atomicamente (usada no restore de backup). */
interface DatabaseTransactor {
    suspend fun <R> run(block: suspend () -> R): R
}

internal class RoomTransactor(private val db: LastroDatabase) : DatabaseTransactor {
    override suspend fun <R> run(block: suspend () -> R): R = db.withTransaction(block)
}

@Module
@InstallIn(SingletonComponent::class)
object TransactorModule {
    @Provides
    @Singleton
    fun provideTransactor(db: LastroDatabase): DatabaseTransactor = RoomTransactor(db)
}
