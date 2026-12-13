package com.lastro.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.lastro.core.model.AccountType
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Garante que quem já tem dados de uma versão anterior do app não perde nada ao atualizar.
 *
 * O banco antigo é criado exatamente como a versão publicada o criava (a partir do schema
 * exportado em core/database/schemas) e depois aberto pelo Room atual, que roda as migrações
 * e valida o schema resultante contra as entidades.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "migration-test.db"

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migrate1To2_keepsDataAndAddsCardFields() = runBlocking {
        createDatabaseAtVersion(1) { db ->
            db.execSQL(
                "INSERT INTO accounts (id, name, type, initialBalance, color, archived) " +
                    "VALUES (1, 'Nubank', 'CREDIT_CARD', -15000, 4294967295, 0)",
            )
            db.execSQL(
                "INSERT INTO transactions (id, type, amount, accountId, toAccountId, categoryId, epochDay, note, recurringId) " +
                    "VALUES (7, 'EXPENSE', 2590, 1, NULL, NULL, 20000, 'Mercado', NULL)",
            )
        }

        val db = Room.databaseBuilder(context, LastroDatabase::class.java, dbName).build()
        try {
            val account = db.accountDao().getAll().single()
            assertEquals("Nubank", account.name)
            assertEquals(AccountType.CREDIT_CARD, account.type)
            assertEquals(-15000L, account.initialBalance)
            assertNull(account.closingDay)
            assertNull(account.dueDay)
            assertEquals(0L, account.creditLimit)

            val tx = db.transactionDao().get(7)!!
            assertEquals(2590L, tx.amount)
            assertEquals("Mercado", tx.note)
            assertNull(tx.installmentGroupId)
            assertNull(tx.installmentCount)
        } finally {
            db.close()
        }
    }

    /** Cria o arquivo do banco com o schema exportado da [version], como o app daquela versão faria. */
    private fun createDatabaseAtVersion(version: Int, seed: (SQLiteDatabase) -> Unit) {
        val schema = JSONObject(File(SCHEMA_DIR, "$version.json").readText()).getJSONObject("database")
        val file = context.getDatabasePath(dbName).apply { parentFile?.mkdirs() }
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            seed(db)
            db.version = version
        } finally {
            db.close()
        }
    }

    private companion object {
        val SCHEMA_DIR = File("schemas/com.lastro.core.database.LastroDatabase")
    }
}
