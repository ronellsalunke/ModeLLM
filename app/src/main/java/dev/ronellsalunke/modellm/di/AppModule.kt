package dev.ronellsalunke.modellm.di

import dev.ronellsalunke.modellm.data.repository.CatalogRepository
import dev.ronellsalunke.modellm.data.settings.RecentSearchesRepository
import dev.ronellsalunke.modellm.data.settings.SettingsRepository
import dev.ronellsalunke.modellm.data.settings.appSettingsDataStore
import dev.ronellsalunke.modellm.data.settings.recentSearchesDataStore
import dev.ronellsalunke.modellm.data.sync.CatalogSyncScheduler
import dev.ronellsalunke.modellm.data.sync.NetworkMonitor
import dev.ronellsalunke.modellm.ui.widget.LabLogoStore
import dev.ronellsalunke.modellm.ui.widget.WidgetRefresher
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val repositoryModule = module {
    single {
        CatalogRepository(
            database = get(),
            remote = get(),
            mapper = get(),
            providerDao = get(),
            modelDao = get(),
            catalogDao = get(),
            isOnline = get<NetworkMonitor>()::isCurrentlyOnline,
        )
    }

    single { CatalogSyncScheduler(androidContext()) }
    single { NetworkMonitor(androidContext()) }
    single { SettingsRepository(androidContext().appSettingsDataStore) }
    single { RecentSearchesRepository(androidContext().recentSearchesDataStore) }
    single { LabLogoStore(androidContext()) }
    single { WidgetRefresher(androidContext(), get(), get()) }
}

val appModules = listOf(networkModule, databaseModule, repositoryModule, viewModelModule)
