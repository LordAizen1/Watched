package com.mohdk.watched.di

import android.content.Context
import androidx.room.Room
import com.mohdk.watched.data.local.MIGRATION_2_3
import com.mohdk.watched.data.local.MIGRATION_3_4
import com.mohdk.watched.data.local.MIGRATION_4_5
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
            // v2 -> v3 (ratings removed), v3 -> v4 (notes removed) and v4 -> v5 (language added)
            // are real migrations so a logged library survives them.
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            // Adding TV support changed the keys (v1 -> v2). That was before the app held real
            // data, so v1 databases are still just wiped and recreated.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideMovieSnapshotDao(db: WatchedDatabase): MovieSnapshotDao = db.movieSnapshotDao()

    @Provides
    fun provideUserEntryDao(db: WatchedDatabase): UserEntryDao = db.userEntryDao()
}
