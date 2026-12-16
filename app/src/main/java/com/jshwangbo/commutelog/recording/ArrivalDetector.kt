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

    companion object {
        const val ARRIVAL_RADIUS_METERS = 50.0
        const val ARM_RADIUS_METERS = 200.0
    }
}
