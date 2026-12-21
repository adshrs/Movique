package org.example.movique.di

import org.example.movique.viewmodel.BrowseViewModel
import org.example.movique.data.repository.PROFILE_PHOTO_PATH
import org.example.movique.data.repository.ProfilePhoto
import org.example.movique.data.repository.StreamingServices
import org.example.movique.data.repository.DiscoverRepository
import org.example.movique.data.repository.BrowseRequest
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.Settings
import org.example.movique.data.local.MoviqueDatabase
import org.example.movique.data.local.buildMoviqueDatabase
import org.example.movique.data.repository.TmdbRepository
import org.example.movique.data.repository.UserLibraryRepository
import org.example.movique.data.repository.NotInterestedRepository
import org.example.movique.data.repository.FollowingRepository
import org.example.movique.data.repository.FeedRepository
import org.example.movique.recommendation.BackgroundTmdb
import org.example.movique.recommendation.InteractionTracker
import org.example.movique.recommendation.MetadataStore
import org.example.movique.recommendation.CandidateSource
import org.example.movique.recommendation.RecommendationEngine
import org.example.movique.recommendation.ComingSoon
import org.example.movique.networking.TmdbClient
import org.example.movique.networking.createHttpClient
import org.example.movique.networking.DEBUG_BUILD
import org.koin.core.qualifier.named
import org.example.movique.theme.thememode.ThemeRepository
import org.example.movique.theme.thememode.ThemeRepositoryImpl
import org.example.movique.viewmodel.HomeViewModel
import org.example.movique.viewmodel.MediaDetailsViewModel
import org.example.movique.viewmodel.QuickActionsViewModel
import org.example.movique.viewmodel.LibraryStatusViewModel
import org.example.movique.viewmodel.LibraryViewModel
import org.example.movique.viewmodel.RandomPickViewModel
import org.example.movique.viewmodel.YourTasteViewModel
import org.example.movique.viewmodel.ComingSoonViewModel
import org.example.movique.viewmodel.NotInterestedViewModel
import org.example.movique.viewmodel.FranchisesViewModel
import org.example.movique.viewmodel.FranchiseViewModel
import org.example.movique.viewmodel.PersonViewModel
import org.example.movique.viewmodel.FollowingViewModel
import org.example.movique.viewmodel.ProfileViewModel
import org.example.movique.viewmodel.ActivityViewModel
import org.example.movique.recommendation.Franchises
import org.example.movique.recommendation.People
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
	single { createHttpClient(get(), logRequests = get(named(DEBUG_BUILD))) }

	// Provide Networking Clients
	single { TmdbClient(get()) }

	// Provide the local database (platformModule supplies the platform builder)
	single { buildMoviqueDatabase(get()) }
	single { get<MoviqueDatabase>().savedMediaDao() }
	single { get<MoviqueDatabase>().mediaMetadataDao() }
	single { get<MoviqueDatabase>().responseCacheDao() }
	single { get<MoviqueDatabase>().titleInterestDao() }
	single { get<MoviqueDatabase>().tasteSettingsDao() }
	single { get<MoviqueDatabase>().notInterestedDao() }
	single { get<MoviqueDatabase>().followedPersonDao() }

	// Provide Repositories
	single { TmdbRepository(get()) }
	single { get<MoviqueDatabase>().activityDao() }
	single { get<MoviqueDatabase>().topPickDao() }
	single { UserLibraryRepository(get(), get()) }
	single { NotInterestedRepository(get()) }
	single { FollowingRepository(get()) }
	single { StreamingServices(get(), get(), get()) }
	single { ProfilePhoto(get(named(PROFILE_PHOTO_PATH))) }
	single { DiscoverRepository(get(), get(), get(), get()) }
	single { BrowseRequest() }
	single { FeedRepository(get(), get(), get(), get(), get()) }

	// Recommendation engine (background, see RecommendationEngine)
	single { BackgroundTmdb(get()) }
	single { MetadataStore(get(), get(), get(), get()) }
	single { Franchises(get(), get(), get(), get(), get()) }
	single { CandidateSource(get(), get()) }
	single { InteractionTracker(get()) }
	single { RecommendationEngine(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
	single { People(get(), get(), get()) }
	single { ComingSoon(get(), get(), get(), get(), get(), get(), get()) }

	// Provide ViewModels
	viewModelOf(::HomeViewModel)
	viewModelOf(::SearchViewModel)
	viewModelOf(::BrowseViewModel)
	viewModelOf(::MediaListViewModel)
	viewModelOf(::MediaDetailsViewModel)
	viewModelOf(::QuickActionsViewModel)
	viewModelOf(::LibraryStatusViewModel)
	viewModelOf(::LibraryViewModel)
	viewModelOf(::RandomPickViewModel)
	viewModelOf(::YourTasteViewModel)
	viewModelOf(::ComingSoonViewModel)
	viewModelOf(::NotInterestedViewModel)
	viewModelOf(::FranchisesViewModel)
	viewModelOf(::FranchiseViewModel)
	viewModelOf(::PersonViewModel)
	viewModelOf(::FollowingViewModel)
	viewModelOf(::ProfileViewModel)
	viewModelOf(::ActivityViewModel)
	single { LibraryTabRequest() }
}