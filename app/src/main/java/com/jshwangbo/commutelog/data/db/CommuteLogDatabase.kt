package com.jshwangbo.commutelog.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PlaceEntity::class, TripEntity::class, TrackPointEntity::class],
    version = 1,
)
abstract class CommuteLogDatabase : RoomDatabase() {
    abstract fun placeDao(): PlaceDao
    abstract fun tripDao(): TripDao
    abstract fun trackPointDao(): TrackPointDao
}
