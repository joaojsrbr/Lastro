package com.lastro.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        RecurringEntity::class,
        BudgetEntity::class,
        GoalEntity::class,
        AssetEntity::class,
        TradeEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LastroDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun recurringDao(): RecurringDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun assetDao(): AssetDao
    abstract fun tradeDao(): TradeDao
}
