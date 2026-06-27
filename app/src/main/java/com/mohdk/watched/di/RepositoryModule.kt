package com.mohdk.watched.di

import com.mohdk.watched.data.repo.FakeMovieRepository
import com.mohdk.watched.data.repo.MovieRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Binds the [MovieRepository] contract to an implementation. Phase 1 wires the
 * [FakeMovieRepository]; swapping to the real Room/Retrofit-backed repo in Phase 3
 * is a one-line change here.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindMovieRepository(impl: FakeMovieRepository): MovieRepository
}
