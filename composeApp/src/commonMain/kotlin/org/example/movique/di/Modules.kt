package org.example.movique.di

import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.Settings
import org.example.movique.data.local.MoviqueDatabase
import org.example.movique.data.local.buildMoviqueDatabase
import org.example.movique.data.repository.TmdbRepository
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.data.repository.RecommendationRepository
import org.example.movique.data.repository.FeedRepository
import org.example.movique.networking.TmdbClient
import org.example.movique.networking.createHttpClient
import org.example.movique.theme.thememode.ThemeRepository
import org.example.movique.theme.thememode.ThemeRepositoryImpl
import org.example.movique.viewmodel.HomeViewModel
import org.example.movique.viewmodel.MediaDetailsViewModel
import org.example.movique.viewmodel.QuickActionsViewModel
import org.example.movique.viewmodel.LibraryStatusViewModel
import org.example.movique.viewmodel.LibraryViewModel
import org.example.movique.viewmodel.LibraryTabRequest
import org.example.movique.viewmodel.MediaListViewModel
import org.example.movique.viewmodel.SearchViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

expect val platformModule: Module

val sharedModule = module {
	// Provide Settings and ThemeRepository
	single<ObservableSettings> { Settings() as ObservableSettings }
	single<ThemeRepository> { ThemeRepositoryImpl(get()) }

	// Provide HTTP Clients
	single { createHttpClient(get()) }

	// Provide Networking Clients
	single { TmdbClient(get()) }

	// Provide the local database (platformModule supplies the platform builder)
	single { buildMoviqueDatabase(get()) }
	single { get<MoviqueDatabase>().savedMediaDao() }

	// Provide Repositories
	single { TmdbRepository(get()) }
	single { UserLibraryRepository(get()) }
	single { RecommendationRepository(get(), get()) }
	single { FeedRepository(get(), get()) }

	// Provide ViewModels
	viewModelOf(::HomeViewModel)
	viewModelOf(::SearchViewModel)
	viewModelOf(::MediaListViewModel)
	viewModelOf(::MediaDetailsViewModel)
	viewModelOf(::QuickActionsViewModel)
	viewModelOf(::LibraryStatusViewModel)
	viewModelOf(::LibraryViewModel)
	single { LibraryTabRequest() }
}