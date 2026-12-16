package com.jshwangbo.commutelog.stats

import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripStatus
import com.jshwangbo.commutelog.data.db.TripType
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val MINUTE = 60_000L

class StatsCalculatorTest {
    private val zone = ZoneOffset.UTC

    /** 2026-12-14는 월요일. */
    private fun trip(
        day: Int,
        hour: Int,
        minutes: Long,
        type: TripType = TripType.TO_WORK,
        status: TripStatus = TripStatus.COMPLETED,
    ): TripEntity {
        val start = LocalDateTime.of(2026, 12, day, hour, 10).toInstant(zone).toEpochMilli()
        return TripEntity(
            type = type,
            status = status,
            startedAt = start,
            recordingStartedAt = start,
            arrivedAt = if (status == TripStatus.COMPLETED) start + minutes * MINUTE else null,
        )
    }

    @Test
    fun `summary gives average shortest and longest`() {
        val trips = listOf(trip(14, 7, 30), trip(15, 7, 40), trip(16, 8, 50))
        val summary = StatsCalculator.summarize(trips, TripType.TO_WORK)!!
        assertEquals(3, summary.count)
        assertEquals(40 * MINUTE, summary.averageMillis)
        assertEquals(30 * MINUTE, summary.shortestMillis)
        assertEquals(50 * MINUTE, summary.longestMillis)
    }

    @Test
    fun `other types and unfinished trips are excluded`() {
        val trips = listOf(
            trip(14, 7, 30),
            trip(14, 18, 90, type = TripType.TO_HOME),
            trip(15, 7, 0, status = TripStatus.INCOMPLETE),
            trip(16, 7, 0, status = TripStatus.CANCELLED),
        )
        val summary = StatsCalculator.summarize(trips, TripType.TO_WORK)!!
        assertEquals(1, summary.count)
        assertEquals(30 * MINUTE, summary.averageMillis)
    }

    @Test
    fun `no matching trips gives null`() {
        assertNull(StatsCalculator.summarize(emptyList(), TripType.TO_WORK))
        assertNull(StatsCalculator.compute(listOf(trip(14, 7, 30)), TripType.TO_HOME, zone))
    }

    @Test
    fun `weekday buckets are ordered from monday and averaged`() {
        val trips = listOf(trip(16, 7, 50), trip(14, 7, 30), trip(21, 7, 40))
        val stats = StatsCalculator.compute(trips, TripType.TO_WORK, zone)!!
        assertEquals(
            listOf(
                Bucket(DayOfWeek.MONDAY, 35 * MINUTE, 2),
                Bucket(DayOfWeek.WEDNESDAY, 50 * MINUTE, 1),
            ),
            stats.byWeekday,
        )
    }

    @Test
    fun `departure buckets group by start hour`() {
        val trips = listOf(trip(14, 8, 60), trip(15, 7, 30), trip(16, 7, 40))
        val stats = StatsCalculator.compute(trips, TripType.TO_WORK, zone)!!
        assertEquals(
            listOf(Bucket(7, 35 * MINUTE, 2), Bucket(8, 60 * MINUTE, 1)),
            stats.byDepartureHour,
        )
    }
}
