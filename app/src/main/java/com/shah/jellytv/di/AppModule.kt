package com.shah.jellytv.di

import com.shah.jellytv.core.data.ContentRepository
import com.shah.jellytv.core.data.DelegatingContentRepository
import com.shah.jellytv.core.data.FakeContentRepository
import com.shah.jellytv.core.data.JellyfinContentRepository
import com.shah.jellytv.core.data.JellyfinService
import com.shah.jellytv.core.model.Library
import com.shah.jellytv.core.session.SessionManager
import com.shah.jellytv.core.update.AppUpdateManager
import com.shah.jellytv.ui.main.MainViewModel
import com.shah.jellytv.ui.screens.auth.AuthViewModel
import com.shah.jellytv.ui.screens.browse.BrowseViewModel
import com.shah.jellytv.ui.screens.details.DetailsViewModel
import com.shah.jellytv.ui.screens.home.HomeViewModel
import com.shah.jellytv.ui.screens.search.SearchViewModel
import com.shah.jellytv.ui.screens.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    single { SessionManager(androidContext()) }
    single { JellyfinService(androidContext(), get()) }
    single { AppUpdateManager(androidContext(), get()) }

    single { FakeContentRepository() }
    single { JellyfinContentRepository(get(), get()) }
    single<ContentRepository> { DelegatingContentRepository(get(), get(), get()) }

    viewModel { AuthViewModel(get(), get()) }
    viewModel { HomeViewModel(get()) }
    viewModel { MainViewModel(get()) }
    viewModel { (library: Library) -> BrowseViewModel(get(), library) }
    viewModel { (itemId: String) -> DetailsViewModel(get(), itemId) }
    viewModel { SearchViewModel(get()) }
    viewModel { SettingsViewModel(get(), get(), get()) }
}
