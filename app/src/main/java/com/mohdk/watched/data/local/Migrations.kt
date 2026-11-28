package com.mohdk.watched.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v2 -> v3: drop the `userRating` column from `user_entries`.
 *
 * Rebuilds the table instead of using ALTER TABLE DROP COLUMN, which needs SQLite 3.35 and the
 * app supports Android 7 (minSdk 24). Every other column is copied across as is, so no logged
 * title, status, date or note is lost. The SQL must match the v3 schema Room exports.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `user_entries_new` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`tmdbId` INTEGER NOT NULL, " +
                "`mediaType` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`watchedDate` INTEGER, " +
                "`notes` TEXT, " +
                "`addedDate` INTEGER NOT NULL, " +
                "FOREIGN KEY(`tmdbId`, `mediaType`) REFERENCES `movie_snapshots`(`tmdbId`, `mediaType`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO `user_entries_new` (`id`, `tmdbId`, `mediaType`, `status`, `watchedDate`, `notes`, `addedDate`) " +
                "SELECT `id`, `tmdbId`, `mediaType`, `status`, `watchedDate`, `notes`, `addedDate` FROM `user_entries`"
        )
        db.execSQL("DROP TABLE `user_entries`")
        db.execSQL("ALTER TABLE `user_entries_new` RENAME TO `user_entries`")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_user_entries_tmdbId_mediaType` " +
                "ON `user_entries` (`tmdbId`, `mediaType`)"
        )
    }
}

/**
 * v3 -> v4: drop the `notes` column from `user_entries`. Same table rebuild as [MIGRATION_2_3];
 * every other column, and so every logged title, status and date, is copied across untouched.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `user_entries_new` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`tmdbId` INTEGER NOT NULL, " +
                "`mediaType` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`watchedDate` INTEGER, " +
                "`addedDate` INTEGER NOT NULL, " +
                "FOREIGN KEY(`tmdbId`, `mediaType`) REFERENCES `movie_snapshots`(`tmdbId`, `mediaType`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO `user_entries_new` (`id`, `tmdbId`, `mediaType`, `status`, `watchedDate`, `addedDate`) " +
                "SELECT `id`, `tmdbId`, `mediaType`, `status`, `watchedDate`, `addedDate` FROM `user_entries`"
        )
        db.execSQL("DROP TABLE `user_entries`")
        db.execSQL("ALTER TABLE `user_entries_new` RENAME TO `user_entries`")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_user_entries_tmdbId_mediaType` " +
                "ON `user_entries` (`tmdbId`, `mediaType`)"
        )
    }
}

/**
 * v4 -> v5: add the nullable `originalLanguage` column to `movie_snapshots`. Existing rows stay
 * NULL, which the app reads as "not fetched yet" and fills in from TMDB in the background.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `movie_snapshots` ADD COLUMN `originalLanguage` TEXT")
    }
}

/**
 * v5 -> v6: episode tracking. Adds the two nullable progress columns to `user_entries` and creates
 * the `show_info` cache. The new Watching status needs no change, since status is stored as text.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `user_entries` ADD COLUMN `progressSeason` INTEGER")
        db.execSQL("ALTER TABLE `user_entries` ADD COLUMN `progressEpisode` INTEGER")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `show_info` (" +
                "`tmdbId` INTEGER NOT NULL, " +
                "`seasons` TEXT NOT NULL, " +
                "`lastSeason` INTEGER, " +
                "`lastEpisode` INTEGER, " +
                "`nextSeason` INTEGER, " +
                "`nextEpisode` INTEGER, " +
                "`nextAirDate` INTEGER, " +
                "`ended` INTEGER NOT NULL, " +
                "`fetchedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`tmdbId`))"
        )
    }
}

/** v6 -> v7: create the `watch_providers` cache. Nothing existing changes. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `watch_providers` (" +
                "`tmdbId` INTEGER NOT NULL, " +
                "`mediaType` TEXT NOT NULL, " +
                "`region` TEXT NOT NULL, " +
                "`data` TEXT NOT NULL, " +
                "`fetchedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`tmdbId`, `mediaType`))"
        )
    }
}
