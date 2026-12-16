package com.jshwangbo.commutelog.ui.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripStatus
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.location.GeoPoint
import com.jshwangbo.commutelog.ui.durationMillis
import com.jshwangbo.commutelog.ui.formatDate
import com.jshwangbo.commutelog.ui.formatDistance
import com.jshwangbo.commutelog.ui.formatDuration
import com.jshwangbo.commutelog.ui.formatTime
import com.jshwangbo.commutelog.ui.labelRes
import com.jshwangbo.commutelog.ui.toLocalDate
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(onBack: () -> Unit, viewModel: TripDetailViewModel = hiltViewModel()) {
    val trip by viewModel.trip.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(trip?.startedAt?.toLocalDate()?.formatDate().orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_up),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { confirmDelete = true }, enabled = trip != null) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.detail_delete),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val current = trip
        if (current != null) {
            Column(Modifier.padding(innerPadding).fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val points = route
                    when {
                        points == null -> Unit
                        points.isEmpty() -> Text(
                            stringResource(R.string.detail_no_route),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        else -> RouteMap(points)
                    }
                }
                TripSummary(current, onTypeChange = viewModel::setType)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.detail_delete_title)) },
            text = { Text(stringResource(R.string.detail_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete(onDeleted = onBack)
                    },
                ) {
                    Text(stringResource(R.string.detail_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalNaverMapApi::class)
@Composable
private fun RouteMap(points: List<GeoPoint>) {
    val coords = remember(points) { points.map { LatLng(it.latitude, it.longitude) } }
    val cameraPositionState = rememberCameraPositionState()
    var mapLoaded by remember { mutableStateOf(false) }
    val paddingPx = with(LocalDensity.current) { 48.dp.roundToPx() }

    // 지도가 준비된 뒤에야 카메라를 옮길 수 있다.
    LaunchedEffect(mapLoaded, coords) {
        if (!mapLoaded) return@LaunchedEffect
        cameraPositionState.move(
            if (coords.size == 1) {
                CameraUpdate.scrollTo(coords.first())
            } else {
                CameraUpdate.fitBounds(LatLngBounds.from(coords), paddingPx)
            },
        )
    }

    NaverMap(
        modifier = Modifier.fillMaxSize(),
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
            Marker(
                state = remember(coords) { MarkerState(position = coords.last()) },
                captionText = stringResource(R.string.detail_arrival),
            )
        }
        Marker(
            state = remember(coords) { MarkerState(position = coords.first()) },
            captionText = stringResource(R.string.detail_departure),
        )
    }
}

@Composable
private fun TripSummary(trip: TripEntity, onTypeChange: (TripType) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (trip.status != TripStatus.COMPLETED) {
            Text(
                stringResource(R.string.trip_incomplete),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        SummaryRow(R.string.detail_departure, trip.startedAt.formatTime())
        SummaryRow(
            R.string.detail_arrival,
            trip.arrivedAt?.formatTime() ?: stringResource(R.string.value_none),
        )
        SummaryRow(R.string.detail_duration, formatDuration(trip.durationMillis))
        SummaryRow(R.string.detail_distance, formatDistance(trip.distanceMeters))

        Text(
            stringResource(R.string.detail_type),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TripType.entries.forEach { type ->
                FilterChip(
                    selected = trip.type == type,
                    onClick = { onTypeChange(type) },
                    label = { Text(stringResource(type.labelRes())) },
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(labelRes: Int, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            stringResource(labelRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
