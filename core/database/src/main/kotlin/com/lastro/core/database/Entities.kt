package com.lastro.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lastro.core.model.Account
import com.lastro.core.model.AccountType
import com.lastro.core.model.Asset
import com.lastro.core.model.AssetKind
import com.lastro.core.model.Budget
import com.lastro.core.model.Category
import com.lastro.core.model.CategoryKind
import com.lastro.core.model.Frequency
import com.lastro.core.model.Goal
import com.lastro.core.model.Recurring
import com.lastro.core.model.Trade
import com.lastro.core.model.TradeSide
import com.lastro.core.model.Transaction
import com.lastro.core.model.TransactionType

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    val initialBalance: Long,
    val color: Long,
    val archived: Boolean,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: CategoryKind,
    val icon: String,
    val color: Long,
)

@Entity(
    tableName = "transactions",
    indices = [Index("accountId"), Index("categoryId"), Index("epochDay")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val amount: Long,
    val accountId: Long,
    val toAccountId: Long?,
    val categoryId: Long?,
    val epochDay: Long,
    val note: String,
    val recurringId: Long?,
)

@Entity(tableName = "recurring")
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val amount: Long,
    val accountId: Long,
    val toAccountId: Long?,
    val categoryId: Long?,
    val frequency: Frequency,
    val nextEpochDay: Long,
    val active: Boolean,
)

@Entity(tableName = "budgets", indices = [Index(value = ["categoryId"], unique = true)])
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val monthlyLimit: Long,
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val target: Long,
    val saved: Long,
    val deadlineEpochDay: Long?,
    val color: Long,
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticker: String,
    val name: String,
    val kind: AssetKind,
    val currentPrice: Long,
    val priceUpdatedEpochDay: Long?,
)

@Entity(tableName = "trades", indices = [Index("assetId")])
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val side: TradeSide,
    val quantity: Double,
    val unitPrice: Long,
    val fees: Long,
    val epochDay: Long,
)

// ---- Mapeamento entidade <-> modelo -------------------------------------

fun AccountEntity.asModel() = Account(id, name, type, initialBalance, color, archived)
fun Account.asEntity() = AccountEntity(id, name, type, initialBalance, color, archived)

fun CategoryEntity.asModel() = Category(id, name, kind, icon, color)
fun Category.asEntity() = CategoryEntity(id, name, kind, icon, color)

fun TransactionEntity.asModel() =
    Transaction(id, type, amount, accountId, toAccountId, categoryId, epochDay, note, recurringId)
fun Transaction.asEntity() =
    TransactionEntity(id, type, amount, accountId, toAccountId, categoryId, epochDay, note, recurringId)

fun RecurringEntity.asModel() =
    Recurring(id, name, type, amount, accountId, toAccountId, categoryId, frequency, nextEpochDay, active)
fun Recurring.asEntity() =
    RecurringEntity(id, name, type, amount, accountId, toAccountId, categoryId, frequency, nextEpochDay, active)

fun BudgetEntity.asModel() = Budget(id, categoryId, monthlyLimit)
fun Budget.asEntity() = BudgetEntity(id, categoryId, monthlyLimit)

fun GoalEntity.asModel() = Goal(id, name, target, saved, deadlineEpochDay, color)
fun Goal.asEntity() = GoalEntity(id, name, target, saved, deadlineEpochDay, color)

fun AssetEntity.asModel() = Asset(id, ticker, name, kind, currentPrice, priceUpdatedEpochDay)
fun Asset.asEntity() = AssetEntity(id, ticker, name, kind, currentPrice, priceUpdatedEpochDay)

fun TradeEntity.asModel() = Trade(id, assetId, side, quantity, unitPrice, fees, epochDay)
fun Trade.asEntity() = TradeEntity(id, assetId, side, quantity, unitPrice, fees, epochDay)
