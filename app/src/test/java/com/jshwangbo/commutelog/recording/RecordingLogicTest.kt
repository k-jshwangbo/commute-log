package com.jshwangbo.commutelog.recording

import com.jshwangbo.commutelog.data.db.PlaceEntity
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.location.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 위도 1도는 약 111.2km. 테스트 좌표는 경도를 고정하고 위도만 움직인다. */
private const val METERS_PER_DEGREE_LAT = 111_194.9

private val HOME = PlaceEntity(PlaceType.HOME, 37.5000, 127.0000, null)
private val WORK = PlaceEntity(PlaceType.WORK, 37.6000, 127.0000, null)
private val PLACES = listOf(HOME, WORK)

private fun northOf(place: PlaceEntity, meters: Double) =
    GeoPoint(place.latitude + meters / METERS_PER_DEGREE_LAT, place.longitude)

class GeoPointTest {
    @Test
    fun `distance matches known value`() {
        // 서울시청 - 부산시청, 약 325km
        val seoul = GeoPoint(37.5663, 126.9779)
        val busan = GeoPoint(35.1798, 129.0750)
        assertEquals(325_000.0, seoul.distanceTo(busan), 2_000.0)
    }

    @Test
    fun `distance along a meridian`() {
        assertEquals(50.0, northOf(HOME, 50.0).distanceTo(northOf(HOME, 0.0)), 0.01)
    }
}

class ArrivalDetectorTest {
    @Test
    fun `starting at home does not arrive at home`() {
        val detector = ArrivalDetector(PLACES)
        assertNull(detector.onLocation(northOf(HOME, 10.0)))
        assertNull(detector.onLocation(northOf(HOME, 40.0)))
    }

    @Test
    fun `arrives at work within 50m`() {
        val detector = ArrivalDetector(PLACES)
        assertNull(detector.onLocation(northOf(HOME, 10.0)))
        assertNull(detector.onLocation(northOf(WORK, -60.0)))
        assertEquals(PlaceType.WORK, detector.onLocation(northOf(WORK, -45.0)))
    }

    @Test
    fun `leaving home less than 200m does not arm it`() {
        val detector = ArrivalDetector(PLACES)
        detector.onLocation(northOf(HOME, 10.0))
        detector.onLocation(northOf(HOME, 190.0))
        assertNull(detector.onLocation(northOf(HOME, 10.0)))
    }

    @Test
    fun `returning home after leaving 200m arrives at home`() {
        val detector = ArrivalDetector(PLACES)
        detector.onLocation(northOf(HOME, 10.0))
        detector.onLocation(northOf(HOME, 250.0))
        assertEquals(PlaceType.HOME, detector.onLocation(northOf(HOME, 30.0)))
    }

    @Test
    fun `starting elsewhere can arrive at either place`() {
        val detector = ArrivalDetector(PLACES)
        assertNull(detector.onLocation(northOf(HOME, 3_000.0)))
        assertEquals(PlaceType.HOME, detector.onLocation(northOf(HOME, 20.0)))
    }

    @Test
    fun `first fix inside 50m of work without leaving does not arrive`() {
        val detector = ArrivalDetector(PLACES)
        assertNull(detector.onLocation(northOf(WORK, 5.0)))
    }

    @Test
    fun `car disconnecting within 150m of an armed place arrives`() {
        val detector = ArrivalDetector(PLACES)
        detector.onLocation(northOf(HOME, 10.0))
        assertNull(detector.onLocation(northOf(WORK, -120.0)))
        assertEquals(PlaceType.WORK, detector.onCarDisconnected(northOf(WORK, -120.0)))
    }

    @Test
    fun `car disconnecting farther than 150m does not arrive`() {
        val detector = ArrivalDetector(PLACES)
        detector.onLocation(northOf(HOME, 10.0))
        detector.onLocation(northOf(WORK, -160.0))
        assertNull(detector.onCarDisconnected(northOf(WORK, -160.0)))
    }

    @Test
    fun `car disconnecting at the origin does not arrive`() {
        val detector = ArrivalDetector(PLACES)
        detector.onLocation(northOf(HOME, 10.0))
        detector.onLocation(northOf(HOME, 120.0))
        assertNull(detector.onCarDisconnected(northOf(HOME, 120.0)))
    }

    @Test
    fun `no registered places never arrives`() {
        assertNull(ArrivalDetector(emptyList()).onLocation(northOf(HOME, 0.0)))
    }
}

class TripClassifierTest {
    @Test
    fun `origin is the place within 300m of the first fix`() {
        assertEquals(PlaceType.HOME, TripClassifier.origin(northOf(HOME, 250.0), PLACES))
        assertEquals(PlaceType.WORK, TripClassifier.origin(northOf(WORK, -100.0), PLACES))
        assertNull(TripClassifier.origin(northOf(HOME, 350.0), PLACES))
    }

    @Test
    fun `origin picks the nearer place when both are in range`() {
        val nearWork = PlaceEntity(PlaceType.WORK, northOf(HOME, 200.0).latitude, 127.0, null)
        assertEquals(
            PlaceType.WORK,
            TripClassifier.origin(northOf(HOME, 150.0), listOf(HOME, nearWork)),
        )
    }

    @Test
    fun `provisional type follows origin`() {
        assertEquals(TripType.TO_WORK, TripClassifier.provisional(PlaceType.HOME))
        assertEquals(TripType.TO_HOME, TripClassifier.provisional(PlaceType.WORK))
        assertEquals(TripType.UNKNOWN, TripClassifier.provisional(null))
    }

    @Test
    fun `final type follows arrival place`() {
        assertEquals(TripType.TO_WORK, TripClassifier.onArrival(PlaceType.WORK, PlaceType.HOME))
        assertEquals(TripType.TO_HOME, TripClassifier.onArrival(PlaceType.HOME, PlaceType.WORK))
        assertEquals(TripType.TO_WORK, TripClassifier.onArrival(PlaceType.WORK, null))
        assertEquals(TripType.TO_HOME, TripClassifier.onArrival(PlaceType.HOME, null))
    }

    @Test
    fun `returning to origin is unknown`() {
        assertEquals(TripType.UNKNOWN, TripClassifier.onArrival(PlaceType.HOME, PlaceType.HOME))
        assertEquals(TripType.UNKNOWN, TripClassifier.onArrival(PlaceType.WORK, PlaceType.WORK))
    }
}
