package com.lastro.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.lastro.core.data.AutoBackupManager
import com.lastro.core.data.BackupPreview
import com.lastro.core.data.BackupRepository
import com.lastro.core.data.FinanceRepository
import com.lastro.core.data.SettingsRepository
import com.lastro.core.domain.ObserveOverviewUseCase
import com.lastro.core.model.Account
import com.lastro.core.model.Category
import com.lastro.core.model.AccentChoice
import com.lastro.core.model.ThemeMode
import com.lastro.core.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val accounts: List<Pair<Account, Long>> = emptyList(),
    val categories: List<Category> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val transactionCount: Int = 0,
    /** Backup escolhido para restaurar, aguardando confirmação. */
    val pendingRestore: PendingRestore? = null,
    val backupRunning: Boolean = false,
)

data class PendingRestore(val json: String, val preview: BackupPreview)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    private val finance: FinanceRepository,
    private val settingsRepository: SettingsRepository,
    private val backup: BackupRepository,
    private val autoBackup: AutoBackupManager,
) : ViewModel() {

    private val pendingRestore = MutableStateFlow<PendingRestore?>(null)
    private val backupRunning = MutableStateFlow(false)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    val state: StateFlow<SettingsUiState> = combine(
        observeOverview(),
        settingsRepository.settings,
        pendingRestore,
        backupRunning,
    ) { o, s, pending, running ->
        SettingsUiState(
            accounts = o.accounts.map { it to (o.balances[it.id] ?: 0L) },
            categories = o.categories,
            settings = s,
            transactionCount = o.transactions.size,
            pendingRestore = pending,
            backupRunning = running,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun saveAccount(account: Account) { viewModelScope.launch { finance.upsertAccount(account) } }
    fun deleteAccount(id: Long) { viewModelScope.launch { finance.deleteAccount(id) } }
    fun saveCategory(category: Category) { viewModelScope.launch { finance.upsertCategory(category) } }
    fun deleteCategory(id: Long) { viewModelScope.launch { finance.deleteCategory(id) } }

    fun setLock(enabled: Boolean) { viewModelScope.launch { settingsRepository.setLockEnabled(enabled) } }
    fun setHideValues(hidden: Boolean) { viewModelScope.launch { settingsRepository.setHideValues(hidden) } }
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { settingsRepository.setThemeMode(mode) } }
    fun setAccent(accent: AccentChoice) { viewModelScope.launch { settingsRepository.setAccent(accent) } }
    fun setBrapiToken(token: String?) {
        viewModelScope.launch {
            settingsRepository.setBrapiToken(token)
            _messages.send(if (token.isNullOrBlank()) "Token removido." else "Token salvo.")
        }
    }

    suspend fun exportJson(): String = backup.exportJson()
    suspend fun exportCsv(): String = backup.exportCsv()

    /** Exportação manual salva com sucesso também conta como backup. */
    fun onManualBackupSaved() {
        viewModelScope.launch { settingsRepository.markBackupDone(System.currentTimeMillis()) }
    }

    /** Lê o arquivo escolhido e pede confirmação antes de substituir os dados. */
    fun startRestore(json: String) {
        runCatching { backup.preview(json) }
            .onSuccess { pendingRestore.value = PendingRestore(json, it) }
            .onFailure { notify("Arquivo inválido: não é um backup do Lastro.") }
    }

    fun cancelRestore() { pendingRestore.value = null }

    fun confirmRestore() {
        val pending = pendingRestore.value ?: return
        pendingRestore.value = null
        viewModelScope.launch {
            // Se há pasta de backup, guarda uma cópia dos dados atuais antes de substituir.
            val safety = state.value.settings.autoBackupFolder != null &&
                autoBackup.runNow(AutoBackupManager.BEFORE_RESTORE_PREFIX)
            runCatching { backup.importJson(pending.json) }
                .onSuccess {
                    _messages.send(
                        if (safety) "Backup restaurado. Uma cópia dos dados anteriores ficou na pasta de backup." else "Backup restaurado.",
                    )
                }
                .onFailure { _messages.send("Não foi possível restaurar. Seus dados não foram alterados.") }
        }
    }

    fun chooseBackupFolder(uri: Uri) {
        viewModelScope.launch {
            backupRunning.value = true
            val ok = autoBackup.enable(uri)
            backupRunning.value = false
            _messages.send(if (ok) "Backup automático ligado. Primeira cópia salva." else "Não foi possível gravar nessa pasta. Escolha outra.")
        }
    }

    fun setAutoBackup(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                settingsRepository.setAutoBackupEnabled(true)
                autoBackup.schedule(true)
                autoBackup.runIfDue()
            } else {
                autoBackup.disable()
            }
        }
    }

    fun backupNow() {
        viewModelScope.launch {
            backupRunning.value = true
            val ok = autoBackup.runNow()
            backupRunning.value = false
            _messages.send(if (ok) "Backup salvo na pasta." else "Não foi possível gravar na pasta. Escolha a pasta de novo.")
        }
    }

    fun notify(message: String) { viewModelScope.launch { _messages.send(message) } }
}
