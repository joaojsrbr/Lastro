package com.lastro.core.model

import kotlinx.serialization.Serializable

/*
 * Modelos de domínio do Lastro.
 * Valores monetários são sempre Long em centavos (nunca Double).
 * Datas são epochDay (dias desde 1970-01-01), o que evita fuso horário.
 */

enum class AccountType { CHECKING, SAVINGS, CREDIT_CARD, CASH, INVESTMENT }

enum class CategoryKind { EXPENSE, INCOME }

enum class TransactionType { EXPENSE, INCOME, TRANSFER }

enum class Frequency { WEEKLY, MONTHLY, YEARLY }

enum class AssetKind { STOCK, REIT, ETF, TREASURY, FIXED_INCOME, CRYPTO, OTHER }

enum class TradeSide { BUY, SELL, INCOME }

@Serializable
data class Account(
    val id: Long = 0,
    val name: String,
    val type: AccountType,
    val initialBalance: Long = 0,
    val color: Long,
    val archived: Boolean = false,
)

@Serializable
data class Category(
    val id: Long = 0,
    val name: String,
    val kind: CategoryKind,
    val icon: String,
    val color: Long,
)

@Serializable
data class Transaction(
    val id: Long = 0,
    val type: TransactionType,
    val amount: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val epochDay: Long,
    val note: String = "",
    val recurringId: Long? = null,
)

@Serializable
data class Recurring(
    val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val amount: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val frequency: Frequency,
    val nextEpochDay: Long,
    val active: Boolean = true,
)

@Serializable
data class Budget(
    val id: Long = 0,
    val categoryId: Long,
    val monthlyLimit: Long,
)

@Serializable
data class Goal(
    val id: Long = 0,
    val name: String,
    val target: Long,
    val saved: Long = 0,
    val deadlineEpochDay: Long? = null,
    val color: Long,
)

@Serializable
data class Asset(
    val id: Long = 0,
    val ticker: String,
    val name: String,
    val kind: AssetKind,
    val currentPrice: Long,
    val priceUpdatedEpochDay: Long? = null,
)

@Serializable
data class Trade(
    val id: Long = 0,
    val assetId: Long,
    val side: TradeSide,
    val quantity: Double,
    val unitPrice: Long,
    val fees: Long = 0,
    val epochDay: Long,
)

/** Tema do app: segue o sistema, sempre claro ou sempre escuro. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Cor de destaque escolhida pelo usuário. */
enum class AccentChoice { VIOLET, EMERALD, BLUE, ORANGE, LIME }

data class UserSettings(
    val lockEnabled: Boolean = false,
    val hideValues: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: AccentChoice = AccentChoice.VIOLET,
    val onboardingDone: Boolean = false,
)

/** Snapshot completo usado em backup/restauração (JSON). */
@Serializable
data class Backup(
    val version: Int = 1,
    val exportedAtEpochDay: Long,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val trades: List<Trade> = emptyList(),
)
