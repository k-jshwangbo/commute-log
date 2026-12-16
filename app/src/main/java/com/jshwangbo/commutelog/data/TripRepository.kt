package com.jshwangbo.commutelog.data

import com.jshwangbo.commutelog.data.db.TrackPointDao
import com.jshwangbo.commutelog.data.db.TrackPointEntity
import com.jshwangbo.commutelog.data.db.TripDao
import com.jshwangbo.commutelog.data.db.TripEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class TripRepository @Inject constructor(
    private val tripDao: TripDao,
    private val trackPointDao: TrackPointDao,
) {
    fun observeFinishedTrips(): Flow<List<TripEntity>> = tripDao.observeFinished()

    fun observeTrip(id: Long): Flow<TripEntity?> = tripDao.observe(id)

    fun observeRecordingTrip(): Flow<TripEntity?> = tripDao.observeRecording()

    fun observeTrackPoints(tripId: Long): Flow<List<TrackPointEntity>> =
        trackPointDao.observeByTrip(tripId)

    suspend fun getTrip(id: Long): TripEntity? = tripDao.get(id)

    suspend fun createTrip(trip: TripEntity): Long = tripDao.insert(trip)

    suspend fun updateTrip(trip: TripEntity) = tripDao.update(trip)

    suspend fun deleteTrip(id: Long) = tripDao.delete(id)

    suspend fun addTrackPoint(point: TrackPointEntity) = trackPointDao.insert(point)

    suspend fun closeDanglingRecordings() = tripDao.closeDanglingRecordings()
}
