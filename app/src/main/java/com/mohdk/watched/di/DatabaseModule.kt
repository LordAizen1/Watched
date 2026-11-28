package com.mohdk.watched.di

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.mohdk.watched.data.local.TransactionRunner
import com.mohdk.watched.data.local.MIGRATION_2_3
import com.mohdk.watched.data.local.MIGRATION_3_4
import com.mohdk.watched.data.local.MIGRATION_4_5
import com.mohdk.watched.data.local.MIGRATION_5_6
import com.mohdk.watched.data.local.MIGRATION_6_7
import com.mohdk.watched.data.local.WatchProvidersDao
import com.mohdk.watched.data.local.ShowInfoDao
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
            // Everything from v2 on is a real migration so a logged library survives updates:
            // ratings removed (3), notes removed (4), language (5), episode tracking (6),
            // where to watch (7).
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            // Adding TV support changed the keys (v1 -> v2). That was before the app held real
            // data, so v1 databases are still just wiped and recreated.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideMovieSnapshotDao(db: WatchedDatabase): MovieSnapshotDao = db.movieSnapshotDao()

    @Provides
    fun provideTransactionRunner(db: WatchedDatabase): TransactionRunner = object : TransactionRunner {
        override suspend fun run(block: suspend () -> Unit) {
            db.withTransaction { block() }
        }
    }

    @Provides
    fun provideWatchProvidersDao(db: WatchedDatabase): WatchProvidersDao = db.watchProvidersDao()

    @Provides
    fun provideShowInfoDao(db: WatchedDatabase): ShowInfoDao = db.showInfoDao()

    @Provides
    fun provideUserEntryDao(db: WatchedDatabase): UserEntryDao = db.userEntryDao()
}
