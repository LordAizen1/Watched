package com.mohdk.watched.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [MovieSnapshotEntity::class, UserEntryEntity::class],
    version = 5,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class WatchedDatabase : RoomDatabase() {
    abstract fun movieSnapshotDao(): MovieSnapshotDao
    abstract fun userEntryDao(): UserEntryDao
}
