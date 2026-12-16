package com.jshwangbo.commutelog.recording

import com.jshwangbo.commutelog.data.db.PlaceEntity
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.location.GeoPoint

/**
 * 등록 장소에 도착했는지 판정한다.
 *
 * 출발지에서 곧바로 도착 처리되지 않도록, 각 장소는 한 번이라도 [ARM_RADIUS_METERS] 밖으로
 * 벗어난 뒤에만 도착 대상이 된다.
 */
class ArrivalDetector(places: List<PlaceEntity>) {

    private val places = places.associate { it.type to GeoPoint(it.latitude, it.longitude) }
    private val armed = mutableSetOf<PlaceType>()

    /** 새 위치를 반영하고, 도착한 장소가 있으면 돌려준다. */
    fun onLocation(point: GeoPoint): PlaceType? {
        var arrived: PlaceType? = null
        for ((type, place) in places) {
            val distance = point.distanceTo(place)
            if (distance > ARM_RADIUS_METERS) {
                armed += type
            } else if (distance <= ARRIVAL_RADIUS_METERS && type in armed && arrived == null) {
                arrived = type
            }
        }
        return arrived
    }

    /**
     * 차량 블루투스가 끊긴 시점의 판정. 지하 주차장처럼 [ARRIVAL_RADIUS_METERS] 안에 닿기 전에
     * GPS가 끊기는 곳을 위해, 마지막 좌표가 [PARKING_RADIUS_METERS] 안이면 도착으로 본다.
     *
     * @param lastPoint 마지막으로 얻은 정확한 좌표
     */
    fun onCarDisconnected(lastPoint: GeoPoint): PlaceType? =
        places
            .filterKeys { it in armed }
            .mapValues { lastPoint.distanceTo(it.value) }
            .filterValues { it <= PARKING_RADIUS_METERS }
            .minByOrNull { it.value }
            ?.key

    companion object {
        const val ARRIVAL_RADIUS_METERS = 50.0
        const val PARKING_RADIUS_METERS = 150.0
        const val ARM_RADIUS_METERS = 200.0
    }
}
