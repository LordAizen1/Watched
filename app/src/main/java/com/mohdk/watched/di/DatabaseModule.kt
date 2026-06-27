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
            // Adding TV support changed the keys (v1 -> v2). The only local data is a few
            // test entries, so wipe and recreate rather than write a table-rebuild migration.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideMovieSnapshotDao(db: WatchedDatabase): MovieSnapshotDao = db.movieSnapshotDao()

    @Provides
    fun provideUserEntryDao(db: WatchedDatabase): UserEntryDao = db.userEntryDao()
}
