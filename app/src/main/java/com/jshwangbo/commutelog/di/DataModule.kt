package com.jshwangbo.commutelog.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.jshwangbo.commutelog.data.db.CommuteLogDatabase
import com.jshwangbo.commutelog.data.db.PlaceDao
import com.jshwangbo.commutelog.data.db.TrackPointDao
import com.jshwangbo.commutelog.data.db.TripDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CommuteLogDatabase =
        Room.databaseBuilder(context, CommuteLogDatabase::class.java, "commute-log.db").build()

    @Provides
    fun providePlaceDao(db: CommuteLogDatabase): PlaceDao = db.placeDao()

    @Provides
    fun provideTripDao(db: CommuteLogDatabase): TripDao = db.tripDao()

    @Provides
    fun provideTrackPointDao(db: CommuteLogDatabase): TrackPointDao = db.trackPointDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("settings")
        }
}
