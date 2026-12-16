package com.jshwangbo.commutelog.recording

import com.jshwangbo.commutelog.data.db.PlaceEntity
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.location.GeoPoint

/** GPS 기록으로 출근/퇴근을 구분한다. */
object TripClassifier {
    /** 첫 좌표가 이 반경 안이면 그 장소에서 출발한 것으로 본다. 주차장 GPS 오차를 감안한 값. */
    const val ORIGIN_RADIUS_METERS = 300.0

    /** 첫 좌표가 어느 등록 장소 근처인지. 어디에도 해당하지 않으면 null. */
    fun origin(firstPoint: GeoPoint, places: List<PlaceEntity>): PlaceType? =
        places
            .map { it.type to firstPoint.distanceTo(GeoPoint(it.latitude, it.longitude)) }
            .filter { it.second <= ORIGIN_RADIUS_METERS }
            .minByOrNull { it.second }
            ?.first

    /** 도착 전 추정. 집에서 출발했으면 출근, 회사에서 출발했으면 퇴근. */
    fun provisional(origin: PlaceType?): TripType = when (origin) {
        PlaceType.HOME -> TripType.TO_WORK
        PlaceType.WORK -> TripType.TO_HOME
        null -> TripType.UNKNOWN
    }

    /** 도착 시 확정. 도착 장소가 기준이며, 출발한 곳으로 되돌아온 경우는 미분류. */
    fun onArrival(arrivedAt: PlaceType, origin: PlaceType?): TripType = when {
        arrivedAt == origin -> TripType.UNKNOWN
        arrivedAt == PlaceType.WORK -> TripType.TO_WORK
        else -> TripType.TO_HOME
    }
}
