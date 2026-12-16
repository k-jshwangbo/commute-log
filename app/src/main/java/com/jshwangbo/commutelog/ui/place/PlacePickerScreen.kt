package com.jshwangbo.commutelog.ui.place

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.location.GeoPoint
import com.naver.maps.geometry.LatLng
import com.naver.maps.map.CameraPosition
import com.naver.maps.map.CameraUpdate
import com.naver.maps.map.compose.CircleOverlay
import com.naver.maps.map.compose.ExperimentalNaverMapApi
import com.naver.maps.map.compose.MapUiSettings
import com.naver.maps.map.compose.NaverMap
import com.naver.maps.map.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

private const val ARRIVAL_RADIUS_METERS = 50.0
private const val PICKER_ZOOM = 17.0
private val PIN_SIZE = 40.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacePickerScreen(onDone: () -> Unit, viewModel: PlacePickerViewModel = hiltViewModel()) {
    val initialPosition by viewModel.initialPosition.collectAsStateWithLifecycle()
    val placeName = stringResource(
        when (viewModel.type) {
            PlaceType.HOME -> R.string.place_home
            PlaceType.WORK -> R.string.place_work
        },
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.place_picker_title, placeName)) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_up),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            val start = initialPosition
            if (start == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else {
                PlacePickerMap(
                    start = start,
                    currentLocation = viewModel::currentLocation,
                    onConfirm = { viewModel.save(it, onSaved = onDone) },
                )
            }
        }
    }
}

@OptIn(ExperimentalNaverMapApi::class)
@Composable
private fun PlacePickerMap(
    start: GeoPoint,
    currentLocation: suspend () -> GeoPoint?,
    onConfirm: (GeoPoint) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition(LatLng(start.latitude, start.longitude), PICKER_ZOOM)
    }
    val target = cameraPositionState.position.target

    Box(Modifier.fillMaxSize()) {
        NaverMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(
                isZoomControlEnabled = false,
                isTiltGesturesEnabled = false,
                isRotateGesturesEnabled = false,
            ),
        ) {
            CircleOverlay(
                center = target,
                radius = ARRIVAL_RADIUS_METERS,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                outlineWidth = 1.dp,
                outlineColor = MaterialTheme.colorScheme.primary,
            )
        }

        // 핀의 아래쪽 끝이 지도 중심을 가리키도록 절반만큼 위로 올린다.
        Icon(
            Icons.Filled.Place,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier
                .align(Alignment.Center)
                .size(PIN_SIZE)
                .offset(y = -PIN_SIZE / 2),
        )

        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
        ) {
            Text(
                stringResource(R.string.place_picker_hint),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.End,
        ) {
            SmallFloatingActionButton(
                onClick = {
                    scope.launch {
                        currentLocation()?.let {
                            cameraPositionState.animate(
                                CameraUpdate.scrollTo(LatLng(it.latitude, it.longitude)),
                            )
                        }
                    }
                },
            ) {
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = stringResource(R.string.place_picker_my_location),
                )
            }
            Button(
                onClick = { onConfirm(GeoPoint(target.latitude, target.longitude)) },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
                Text(stringResource(R.string.place_picker_confirm))
            }
        }
    }
}
