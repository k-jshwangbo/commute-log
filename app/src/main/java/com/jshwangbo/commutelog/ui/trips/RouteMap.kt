package com.jshwangbo.commutelog.ui.trips

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.location.GeoPoint
import com.naver.maps.geometry.LatLng
import com.naver.maps.geometry.LatLngBounds
import com.naver.maps.map.CameraUpdate
import com.naver.maps.map.compose.ExperimentalNaverMapApi
import com.naver.maps.map.compose.MapUiSettings
import com.naver.maps.map.compose.Marker
import com.naver.maps.map.compose.MarkerState
import com.naver.maps.map.compose.NaverMap
import com.naver.maps.map.compose.PathOverlay
import com.naver.maps.map.compose.rememberCameraPositionState

private const val FOLLOW_ZOOM = 15.0

/**
 * 경로를 지도에 그린다. [points]는 비어 있으면 안 된다.
 *
 * @param followLatest true면 기록 중인 경로로 보고 마지막 좌표를 따라간다.
 *   false면 끝난 기록으로 보고 경로 전체가 보이게 맞추고 도착 마커를 찍는다.
 */
@OptIn(ExperimentalNaverMapApi::class)
@Composable
fun RouteMap(points: List<GeoPoint>, modifier: Modifier = Modifier, followLatest: Boolean = false) {
    val coords = remember(points) { points.map { LatLng(it.latitude, it.longitude) } }
    val cameraPositionState = rememberCameraPositionState()
    var mapLoaded by remember { mutableStateOf(false) }
    val paddingPx = with(LocalDensity.current) { 48.dp.roundToPx() }

    // 지도가 준비된 뒤에야 카메라를 옮길 수 있다.
    LaunchedEffect(mapLoaded, coords) {
        if (!mapLoaded) return@LaunchedEffect
        cameraPositionState.move(
            when {
                followLatest -> CameraUpdate.scrollAndZoomTo(coords.last(), FOLLOW_ZOOM)
                coords.size == 1 -> CameraUpdate.scrollTo(coords.first())
                else -> CameraUpdate.fitBounds(LatLngBounds.from(coords), paddingPx)
            },
        )
    }

    NaverMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(isTiltGesturesEnabled = false),
        onMapLoaded = { mapLoaded = true },
    ) {
        // 경로선은 좌표가 2개 이상이어야 그릴 수 있다.
        if (coords.size >= 2) {
            PathOverlay(
                coords = coords,
                width = 6.dp,
                color = MaterialTheme.colorScheme.primary,
                outlineWidth = 1.dp,
            )
            if (!followLatest) {
                Marker(
                    state = remember(coords) { MarkerState(position = coords.last()) },
                    captionText = stringResource(R.string.detail_arrival),
                )
            }
        }
        Marker(
            state = remember(coords) { MarkerState(position = coords.first()) },
            captionText = stringResource(R.string.detail_departure),
        )
    }
}
