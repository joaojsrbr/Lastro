package com.lastro.core.database

import androidx.room.AutoMigration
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
    version = 2,
    exportSchema = true,
    // Toda mudança de schema sobe a versão e ganha uma migração aqui.
    // Os schemas ficam em core/database/schemas e precisam ser commitados.
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // cartão: fechamento, vencimento, limite; parcelas
    ],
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
