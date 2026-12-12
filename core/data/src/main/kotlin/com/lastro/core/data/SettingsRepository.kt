package com.lastro.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    }

    override val settings: Flow<UserSettings> = dataStore.data.map { p ->
        UserSettings(
            lockEnabled = p[Keys.lock] ?: false,
            hideValues = p[Keys.hide] ?: false,
            themeMode = p[Keys.theme]?.let { v -> ThemeMode.entries.firstOrNull { it.name == v } } ?: ThemeMode.SYSTEM,
            accent = p[Keys.accent]?.let { v -> AccentChoice.entries.firstOrNull { it.name == v } } ?: AccentChoice.VIOLET,
            onboardingDone = p[Keys.onboarding] ?: false,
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
}
