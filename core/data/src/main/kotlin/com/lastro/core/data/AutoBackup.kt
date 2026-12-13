package com.lastro.core.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Backup automático: grava o JSON completo, uma vez por dia, numa pasta escolhida pela pessoa
 * (pode ser uma pasta sincronizada com o Google Drive, por exemplo). Mantém as últimas cópias.
 */
@Singleton
class AutoBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backup: BackupRepository,
    private val settings: SettingsRepository,
) {
    private val mutex = Mutex()

    /** Guarda a pasta escolhida (com permissão persistente), liga o agendamento e faz o primeiro backup. */
    suspend fun enable(folder: Uri): Boolean {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                folder,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        val previous = settings.settings.first().autoBackupFolder
        if (previous != null && previous != folder.toString()) releaseFolder(previous)
        settings.setAutoBackupFolder(folder.toString())
        settings.setAutoBackupEnabled(true)
        schedule(true)
        return runNow()
    }

    suspend fun disable() {
        settings.setAutoBackupEnabled(false)
        schedule(false)
    }

    /** Liga ou desliga o trabalho periódico diário. Chamado também na abertura do app. */
    fun schedule(enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS).build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        } else {
            wm.cancelUniqueWork(WORK_NAME)
        }
    }

    /** Faz o backup se o automático está ligado e o último tem mais de um dia. */
    suspend fun runIfDue(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val s = settings.settings.first()
        if (!s.autoBackupEnabled || s.autoBackupFolder == null) return false
        val last = s.lastBackupMillis ?: 0L
        if (nowMillis - last < TimeUnit.HOURS.toMillis(20)) return true
        return runNow()
    }

    /** Grava o backup agora na pasta configurada. Retorna false se não deu certo. */
    suspend fun runNow(prefix: String = AUTO_PREFIX): Boolean = mutex.withLock {
        val folderUri = settings.settings.first().autoBackupFolder ?: return false
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val folder = DocumentFile.fromTreeUri(context, Uri.parse(folderUri))
                    ?: error("Pasta indisponível")
                if (!folder.canWrite()) error("Sem permissão de escrita")
                val name = fileName(prefix)
                folder.findFile(name)?.delete()
                val file = folder.createFile("application/json", name) ?: error("Não foi possível criar o arquivo")
                val json = backup.exportJson()
                context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    ?: error("Não foi possível escrever")
                if (prefix == AUTO_PREFIX) prune(folder)
            }.isSuccess
        }
        if (ok) settings.markBackupDone(System.currentTimeMillis()) else settings.setAutoBackupFailed(true)
        ok
    }

    /** Mantém só as [KEEP] cópias automáticas mais recentes. */
    private fun prune(folder: DocumentFile) {
        folder.listFiles()
            .filter { it.name?.startsWith(AUTO_PREFIX) == true && it.name?.endsWith(".json") == true }
            .sortedByDescending { it.name }
            .drop(KEEP)
            .forEach { it.delete() }
    }

    private fun fileName(prefix: String): String = if (prefix == AUTO_PREFIX) {
        "$prefix${LocalDate.now()}.json"
    } else {
        "$prefix${LocalDate.now()}-${LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"))}.json"
    }

    private fun releaseFolder(uri: String) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(uri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    companion object {
        const val WORK_NAME = "lastro-auto-backup"
        const val AUTO_PREFIX = "lastro-backup-auto-"
        /** Cópia de segurança feita logo antes de restaurar outro backup. */
        const val BEFORE_RESTORE_PREFIX = "lastro-antes-de-restaurar-"
        const val KEEP = 7
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoBackupEntryPoint {
    fun autoBackupManager(): AutoBackupManager
}

/** Trabalho diário do WorkManager que dispara o backup automático. */
class AutoBackupWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val manager = EntryPointAccessors.fromApplication(applicationContext, AutoBackupEntryPoint::class.java)
            .autoBackupManager()
        // Sem sucesso, tenta de novo amanhã; o aviso na tela inicial cobre falhas repetidas.
        manager.runIfDue()
        return Result.success()
    }
}
