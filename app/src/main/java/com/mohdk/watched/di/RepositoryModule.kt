package com.mohdk.watched.di

import com.mohdk.watched.data.region.DeviceRegionProvider
import com.mohdk.watched.data.region.RegionProvider
import com.mohdk.watched.data.repo.MovieRepository
import com.mohdk.watched.data.repo.MovieRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds the [MovieRepository] contract to the Room + Retrofit backed implementation. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindMovieRepository(impl: MovieRepositoryImpl): MovieRepository

    @Binds
    abstract fun bindRegionProvider(impl: DeviceRegionProvider): RegionProvider
}
