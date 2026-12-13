package com.lastro.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds @Singleton
    abstract fun finance(impl: OfflineFinanceRepository): FinanceRepository

    @Binds @Singleton
    abstract fun investments(impl: OfflineInvestmentRepository): InvestmentRepository

    @Binds @Singleton
    abstract fun quotes(impl: YahooQuoteRepository): QuoteRepository

    @Binds @Singleton
    abstract fun settings(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds @Singleton
    abstract fun backup(impl: LocalBackupRepository): BackupRepository

    companion object {
        @Provides
        @Singleton
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
    }
}
