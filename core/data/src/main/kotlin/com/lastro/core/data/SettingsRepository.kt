package com.lastro.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.lastro.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setLockEnabled(enabled: Boolean)
    suspend fun setHideValues(hidden: Boolean)
}

internal class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private object Keys {
        val lock = booleanPreferencesKey("lock_enabled")
        val hide = booleanPreferencesKey("hide_values")
    }

    override val settings: Flow<UserSettings> = dataStore.data.map { p ->
        UserSettings(
            lockEnabled = p[Keys.lock] ?: false,
            hideValues = p[Keys.hide] ?: false,
        )
    }

    override suspend fun setLockEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.lock] = enabled }
    }

    override suspend fun setHideValues(hidden: Boolean) {
        dataStore.edit { it[Keys.hide] = hidden }
    }
}
