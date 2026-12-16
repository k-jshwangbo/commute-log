package com.jshwangbo.commutelog.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PlaceType { HOME, WORK }

enum class TripType { TO_WORK, TO_HOME, UNKNOWN }

enum class TripStatus { RECORDING, COMPLETED, INCOMPLETE, CANCELLED }

@Entity(tableName = "place")
data class PlaceEntity(
    @PrimaryKey val type: PlaceType,
    val latitude: Double,
    val longitude: Double,
    /** 표시용 주소. 없을 수 있음. */
    val address: String?,
)

@Entity(tableName = "trip")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TripType,
    val status: TripStatus,
    /** 차량 블루투스 연결 시각 (epoch ms). 출발 시간으로 사용. */
    val startedAt: Long,
    /** 사용자가 "예"를 눌러 GPS 기록을 시작한 시각 (epoch ms). */
    val recordingStartedAt: Long,
    val arrivedAt: Long? = null,
    val distanceMeters: Double = 0.0,
)

@Entity(
    tableName = "track_point",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tripId")],
)
data class TrackPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val speed: Float?,
    val recordedAt: Long,
)
