package com.lastro.app

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastro.core.data.AutoBackupManager
import com.lastro.core.data.SettingsRepository
import com.lastro.core.domain.StartupUseCase
import com.lastro.core.model.AccentChoice
import com.lastro.core.model.ThemeMode
import com.lastro.core.model.UserSettings
import com.lastro.core.model.todayEpochDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val settings: UserSettings) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val startup: StartupUseCase,
    private val autoBackup: AutoBackupManager,
) : ViewModel() {

    val uiState: StateFlow<MainUiState> = settings.settings
        .map<UserSettings, MainUiState> { MainUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private var backgroundedAt = 0L
    private val startupMutex = Mutex()

    fun onUnlocked() { _unlocked.value = true }

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { settings.setThemeMode(mode) } }
    fun setAccent(accent: AccentChoice) { viewModelScope.launch { settings.setAccent(accent) } }

    /** Conclui as boas-vindas; quem acabou de configurar não precisa desbloquear. */
    fun finishOnboarding() {
        _unlocked.value = true
        viewModelScope.launch { settings.setOnboardingDone(true) }
    }

    fun onBackground() { backgroundedAt = SystemClock.elapsedRealtime() }

    /** Volta a bloquear se o app ficou mais de 1 minuto em segundo plano. */
    fun onForeground() {
        if (backgroundedAt != 0L && SystemClock.elapsedRealtime() - backgroundedAt > RELOCK_AFTER_MS) {
            _unlocked.value = false
        }
        // Dados padrão + recorrências que venceram enquanto o app estava fechado.
        viewModelScope.launch {
            startupMutex.withLock { startup(todayEpochDay()) }
            // Garante o agendamento diário e cobre o caso de o sistema ter adiado o trabalho.
            val prefs = settings.settings.first()
            val enabled = prefs.autoBackupEnabled && prefs.autoBackupFolder != null
            autoBackup.schedule(enabled)
            if (enabled) autoBackup.runIfDue()
        }
    }

    private companion object {
        const val RELOCK_AFTER_MS = 60_000L
    }
}
