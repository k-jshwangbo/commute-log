package com.jshwangbo.commutelog.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    @Query("SELECT * FROM place")
    fun observeAll(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM place")
    suspend fun getAll(): List<PlaceEntity>

    @Upsert
    suspend fun upsert(place: PlaceEntity)
}

@Dao
interface TripDao {
    /** 목록/통계에 노출되는 기록. 진행 중이거나 취소된 기록은 제외. */
    @Query(
        "SELECT * FROM trip WHERE status IN ('COMPLETED', 'INCOMPLETE') " +
            "ORDER BY startedAt DESC",
    )
    fun observeFinished(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trip WHERE id = :id")
    fun observe(id: Long): Flow<TripEntity?>

    @Query("SELECT * FROM trip WHERE status = 'RECORDING' ORDER BY startedAt DESC LIMIT 1")
    fun observeRecording(): Flow<TripEntity?>

    @Query("SELECT * FROM trip WHERE id = :id")
    suspend fun get(id: Long): TripEntity?

    @Insert
    suspend fun insert(trip: TripEntity): Long

    @Update
    suspend fun update(trip: TripEntity)

    @Query("DELETE FROM trip WHERE id = :id")
    suspend fun delete(id: Long)

    /** 프로세스 종료 등으로 RECORDING 상태로 남은 기록 정리. */
    @Query("UPDATE trip SET status = 'INCOMPLETE' WHERE status = 'RECORDING'")
    suspend fun closeDanglingRecordings()
}

@Dao
interface TrackPointDao {
    @Query("SELECT * FROM track_point WHERE tripId = :tripId ORDER BY recordedAt")
    fun observeByTrip(tripId: Long): Flow<List<TrackPointEntity>>

    @Insert
    suspend fun insert(point: TrackPointEntity)
}
