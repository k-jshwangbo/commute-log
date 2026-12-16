package com.jshwangbo.commutelog.stats

import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripStatus
import com.jshwangbo.commutelog.data.db.TripType
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

data class DurationSummary(
    val count: Int,
    val averageMillis: Long,
    val shortestMillis: Long,
    val longestMillis: Long,
)

/** [key]에 해당하는 기록들의 평균 소요 시간. */
data class Bucket<K>(val key: K, val averageMillis: Long, val count: Int)

data class TripStats(
    val summary: DurationSummary,
    /** 월요일부터. 기록이 있는 요일만. */
    val byWeekday: List<Bucket<DayOfWeek>>,
    /** 출발 시각의 시(0~23) 기준. 기록이 있는 시간대만. */
    val byDepartureHour: List<Bucket<Int>>,
)

/** 소요 시간 통계. 도착까지 완료된 기록만 대상으로 한다. */
object StatsCalculator {

    /** 통계 대상 기록과 그 소요 시간(ms). */
    private fun durations(trips: List<TripEntity>, type: TripType): List<Pair<TripEntity, Long>> =
        trips.mapNotNull { trip ->
            val arrivedAt = trip.arrivedAt
            if (trip.type == type && trip.status == TripStatus.COMPLETED && arrivedAt != null) {
                trip to arrivedAt - trip.startedAt
            } else {
                null
            }
        }

    fun summarize(trips: List<TripEntity>, type: TripType): DurationSummary? {
        val durations = durations(trips, type).map { it.second }
        if (durations.isEmpty()) return null
        return DurationSummary(
            count = durations.size,
            averageMillis = durations.sum() / durations.size,
            shortestMillis = durations.min(),
            longestMillis = durations.max(),
        )
    }

    /** 해당 유형의 완료된 기록이 없으면 null. */
    fun compute(trips: List<TripEntity>, type: TripType, zone: ZoneId): TripStats? {
        val summary = summarize(trips, type) ?: return null
        val departures = durations(trips, type).map { (trip, duration) ->
            Instant.ofEpochMilli(trip.startedAt).atZone(zone) to duration
        }
        return TripStats(
            summary = summary,
            byWeekday = buckets(departures.map { it.first.dayOfWeek to it.second }),
            byDepartureHour = buckets(departures.map { it.first.hour to it.second }),
        )
    }

    private fun <K : Comparable<K>> buckets(values: List<Pair<K, Long>>): List<Bucket<K>> =
        values.groupBy({ it.first }, { it.second })
            .map { (key, durations) -> Bucket(key, durations.sum() / durations.size, durations.size) }
            .sortedBy { it.key }
}
