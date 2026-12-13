package com.lastro.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lastro.core.model.AccentChoice
import com.lastro.core.model.ThemeMode
import com.lastro.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setLockEnabled(enabled: Boolean)
    suspend fun setHideValues(hidden: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAccent(accent: AccentChoice)
    suspend fun setOnboardingDone(done: Boolean)

    /** Pasta do backup automático (URI do SAF); null desliga o backup automático. */
    suspend fun setAutoBackupFolder(uri: String?)
    suspend fun setAutoBackupEnabled(enabled: Boolean)
    /** Registra um backup bem-sucedido agora. */
    suspend fun markBackupDone(millis: Long)
    suspend fun setAutoBackupFailed(failed: Boolean)
    suspend fun snoozeBackupReminder(untilMillis: Long)

    /** Token pessoal da brapi.dev (reserva de cotações da B3); vazio ou null remove. */
    suspend fun setBrapiToken(token: String?)
}

internal class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private object Keys {
        val lock = booleanPreferencesKey("lock_enabled")
        val hide = booleanPreferencesKey("hide_values")
        val theme = stringPreferencesKey("theme_mode")
        val accent = stringPreferencesKey("accent")
        val onboarding = booleanPreferencesKey("onboarding_done")
        val backupFolder = stringPreferencesKey("auto_backup_folder")
        val backupEnabled = booleanPreferencesKey("auto_backup_enabled")
        val lastBackup = longPreferencesKey("last_backup_millis")
        val backupFailed = booleanPreferencesKey("auto_backup_failed")
        val reminderSnooze = longPreferencesKey("backup_reminder_snoozed_until")
        val brapiToken = stringPreferencesKey("brapi_token")
    }

    override val settings: Flow<UserSettings> = dataStore.data.map { p ->
        UserSettings(
            lockEnabled = p[Keys.lock] ?: false,
            hideValues = p[Keys.hide] ?: false,
            themeMode = p[Keys.theme]?.let { v -> ThemeMode.entries.firstOrNull { it.name == v } } ?: ThemeMode.SYSTEM,
            accent = p[Keys.accent]?.let { v -> AccentChoice.entries.firstOrNull { it.name == v } } ?: AccentChoice.VIOLET,
            onboardingDone = p[Keys.onboarding] ?: false,
            autoBackupFolder = p[Keys.backupFolder],
            autoBackupEnabled = p[Keys.backupEnabled] ?: false,
            lastBackupMillis = p[Keys.lastBackup],
            autoBackupFailed = p[Keys.backupFailed] ?: false,
            backupReminderSnoozedUntil = p[Keys.reminderSnooze],
            brapiToken = p[Keys.brapiToken],
        )
    }

    override suspend fun setLockEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.lock] = enabled }
    }

    override suspend fun setHideValues(hidden: Boolean) {
        dataStore.edit { it[Keys.hide] = hidden }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.theme] = mode.name }
    }

    override suspend fun setAccent(accent: AccentChoice) {
        dataStore.edit { it[Keys.accent] = accent.name }
    }

    override suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[Keys.onboarding] = done }
    }

    override suspend fun setAutoBackupFolder(uri: String?) {
        dataStore.edit {
            if (uri == null) it.remove(Keys.backupFolder) else it[Keys.backupFolder] = uri
            it[Keys.backupFailed] = false
        }
    }

    override suspend fun setAutoBackupEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.backupEnabled] = enabled }
    }

    override suspend fun markBackupDone(millis: Long) {
        dataStore.edit {
            it[Keys.lastBackup] = millis
            it[Keys.backupFailed] = false
        }
    }

    override suspend fun setAutoBackupFailed(failed: Boolean) {
        dataStore.edit { it[Keys.backupFailed] = failed }
    }

    override suspend fun snoozeBackupReminder(untilMillis: Long) {
        dataStore.edit { it[Keys.reminderSnooze] = untilMillis }
    }

    override suspend fun setBrapiToken(token: String?) {
        dataStore.edit {
            val t = token?.trim()
            if (t.isNullOrEmpty()) it.remove(Keys.brapiToken) else it[Keys.brapiToken] = t
        }
    }
}
