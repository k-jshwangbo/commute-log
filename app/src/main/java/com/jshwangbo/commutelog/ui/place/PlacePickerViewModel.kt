package com.jshwangbo.commutelog.ui.place

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.PlaceRepository
import com.jshwangbo.commutelog.data.db.PlaceEntity
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.location.CurrentLocationProvider
import com.jshwangbo.commutelog.location.GeoPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class PlacePickerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val placeRepository: PlaceRepository,
    private val locationProvider: CurrentLocationProvider,
) : ViewModel() {

    val type: PlaceType = PlaceType.valueOf(checkNotNull(savedStateHandle[ARG_TYPE]))

    /** 지도의 처음 위치. 정해지기 전에는 null. */
    private val _initialPosition = MutableStateFlow<GeoPoint?>(null)
    val initialPosition: StateFlow<GeoPoint?> = _initialPosition.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = placeRepository.getPlaces().firstOrNull { it.type == type }
            _initialPosition.value = saved?.let { GeoPoint(it.latitude, it.longitude) }
                ?: withTimeoutOrNull(INITIAL_LOCATION_TIMEOUT_MS) { locationProvider.current() }
                ?: DEFAULT_POSITION
        }
    }

    suspend fun currentLocation(): GeoPoint? = locationProvider.current()

    fun save(position: GeoPoint, onSaved: () -> Unit) {
        viewModelScope.launch {
            placeRepository.savePlace(
                PlaceEntity(
                    type = type,
                    latitude = position.latitude,
                    longitude = position.longitude,
                    address = null,
                ),
            )
            onSaved()
        }
    }

    companion object {
        const val ARG_TYPE = "type"
        private const val INITIAL_LOCATION_TIMEOUT_MS = 3_000L

        /** 저장된 위치도 현재 위치도 없을 때의 시작점 (서울시청). */
        private val DEFAULT_POSITION = GeoPoint(37.5666, 126.9784)
    }
}
