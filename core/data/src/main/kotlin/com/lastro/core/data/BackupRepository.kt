package com.lastro.core.data

import com.lastro.core.database.AccountDao
import com.lastro.core.database.AssetDao
import com.lastro.core.database.BudgetDao
import com.lastro.core.database.CategoryDao
import com.lastro.core.database.DatabaseTransactor
import com.lastro.core.database.GoalDao
import com.lastro.core.database.RecurringDao
import com.lastro.core.database.TradeDao
import com.lastro.core.database.TransactionDao
import com.lastro.core.database.asEntity
import com.lastro.core.database.asModel
import com.lastro.core.model.Backup
import com.lastro.core.model.TransactionType
import com.lastro.core.model.toLocalDate
import com.lastro.core.model.todayEpochDay
import kotlinx.serialization.json.Json
import javax.inject.Inject

/** Resumo de um arquivo de backup, mostrado antes de restaurar. */
data class BackupPreview(
    val exportedAtEpochDay: Long,
    val accounts: Int,
    val transactions: Int,
    val assets: Int,
)

interface BackupRepository {
    /** Lê o arquivo sem alterar nada. Lança exceção se não for um backup do Lastro. */
    fun preview(json: String): BackupPreview

    /** JSON completo com todos os dados. */
    suspend fun exportJson(): String

    /** Substitui todos os dados pelos do backup. Lança exceção se o JSON for inválido. */
    suspend fun importJson(json: String)

    /** Lançamentos em CSV (separador ';', vírgula decimal — abre direto no Excel pt-BR). */
    suspend fun exportCsv(): String
}

internal class LocalBackupRepository @Inject constructor(
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val recurringDao: RecurringDao,
    private val budgetDao: BudgetDao,
    private val goalDao: GoalDao,
    private val assetDao: AssetDao,
    private val tradeDao: TradeDao,
    private val transactor: DatabaseTransactor,
) : BackupRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun exportJson(): String {
        val backup = Backup(
            exportedAtEpochDay = todayEpochDay(),
            accounts = accountDao.getAll().map { it.asModel() },
            categories = categoryDao.getAll().map { it.asModel() },
            transactions = transactionDao.getAll().map { it.asModel() },
            recurring = recurringDao.getAll().map { it.asModel() },
            budgets = budgetDao.getAll().map { it.asModel() },
            goals = goalDao.getAll().map { it.asModel() },
            assets = assetDao.getAll().map { it.asModel() },
            trades = tradeDao.getAll().map { it.asModel() },
        )
        return json.encodeToString(Backup.serializer(), backup)
    }

    override fun preview(json: String): BackupPreview {
        val b = this.json.decodeFromString(Backup.serializer(), json)
        return BackupPreview(b.exportedAtEpochDay, b.accounts.size, b.transactions.size, b.assets.size)
    }

    override suspend fun importJson(json: String) {
        val backup = this.json.decodeFromString(Backup.serializer(), json)
        transactor.run {
            tradeDao.clear(); assetDao.clear(); goalDao.clear(); budgetDao.clear()
            recurringDao.clear(); transactionDao.clear(); categoryDao.clear(); accountDao.clear()

            accountDao.insertAll(backup.accounts.map { it.asEntity() })
            categoryDao.insertAll(backup.categories.map { it.asEntity() })
            transactionDao.insertAll(backup.transactions.map { it.asEntity() })
            recurringDao.insertAll(backup.recurring.map { it.asEntity() })
            budgetDao.insertAll(backup.budgets.map { it.asEntity() })
            goalDao.insertAll(backup.goals.map { it.asEntity() })
            assetDao.insertAll(backup.assets.map { it.asEntity() })
            tradeDao.insertAll(backup.trades.map { it.asEntity() })
        }
    }

    override suspend fun exportCsv(): String {
        val accounts = accountDao.getAll().associate { it.id to it.name }
        val categories = categoryDao.getAll().associate { it.id to it.name }
        val sb = StringBuilder("data;tipo;valor;conta;conta_destino;categoria;descricao;parcela\n")
        for (t in transactionDao.getAll()) {
            val type = when (t.type) {
                TransactionType.EXPENSE -> "despesa"
                TransactionType.INCOME -> "receita"
                TransactionType.TRANSFER -> "transferencia"
            }
            val value = String.format(java.util.Locale.ROOT, "%.2f", t.amount / 100.0).replace('.', ',')
            sb.append(t.epochDay.toLocalDate()).append(';')
                .append(type).append(';')
                .append(value).append(';')
                .append(csv(accounts[t.accountId])).append(';')
                .append(csv(t.toAccountId?.let { accounts[it] })).append(';')
                .append(csv(t.categoryId?.let { categories[it] })).append(';')
                .append(csv(t.note)).append(';')
                .append(if ((t.installmentCount ?: 0) > 1) "${t.installmentNumber}/${t.installmentCount}" else "").append('\n')
        }
        return sb.toString()
    }

    private fun csv(value: String?): String {
        val v = value ?: return ""
        return if (v.any { it == ';' || it == '"' || it == '\n' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
    }
}
