package com.lastro.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeOverview: ObserveOverviewUseCase,
    private val finance: FinanceRepository,
    private val settingsRepository: SettingsRepository,
    private val backup: BackupRepository,
) : ViewModel() {

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    val state: StateFlow<SettingsUiState> = combine(observeOverview(), settingsRepository.settings) { o, s ->
        SettingsUiState(
            accounts = o.accounts.map { it to (o.balances[it.id] ?: 0L) },
            categories = o.categories,
            settings = s,
            transactionCount = o.transactions.size,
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

    suspend fun exportJson(): String = backup.exportJson()
    suspend fun exportCsv(): String = backup.exportCsv()

    fun importJson(json: String) {
        viewModelScope.launch {
            runCatching { backup.importJson(json) }
                .onSuccess { _messages.send("Backup restaurado.") }
                .onFailure { _messages.send("Arquivo inválido: não é um backup do Lastro.") }
        }
    }

    fun notify(message: String) { viewModelScope.launch { _messages.send(message) } }
}
