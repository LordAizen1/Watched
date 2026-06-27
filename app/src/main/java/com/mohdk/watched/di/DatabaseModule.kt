package com.mohdk.watched.di

import android.content.Context
import androidx.room.Room
import com.mohdk.watched.data.local.MovieSnapshotDao
import com.mohdk.watched.data.local.UserEntryDao
import com.mohdk.watched.data.local.WatchedDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WatchedDatabase =
        Room.databaseBuilder(context, WatchedDatabase::class.java, "watched.db")
            .build()

    @Provides
    fun provideMovieSnapshotDao(db: WatchedDatabase): MovieSnapshotDao = db.movieSnapshotDao()

    @Provides
    fun provideUserEntryDao(db: WatchedDatabase): UserEntryDao = db.userEntryDao()
}
