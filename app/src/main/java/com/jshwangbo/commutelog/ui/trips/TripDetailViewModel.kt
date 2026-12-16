package com.jshwangbo.commutelog.ui.trips

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.location.GeoPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tripRepository: TripRepository,
) : ViewModel() {

    private val tripId: Long = checkNotNull(savedStateHandle[ARG_TRIP_ID])

    val trip: StateFlow<TripEntity?> = tripRepository.observeTrip(tripId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 기록된 경로. 불러오기 전에는 null. */
    val route: StateFlow<List<GeoPoint>?> = tripRepository.observeTrackPoints(tripId)
        .map { points -> points.map { GeoPoint(it.latitude, it.longitude) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setType(type: TripType) {
        val current = trip.value ?: return
        if (current.type == type) return
        viewModelScope.launch { tripRepository.updateTrip(current.copy(type = type)) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            tripRepository.deleteTrip(tripId)
            onDeleted()
        }
    }

    companion object {
        const val ARG_TRIP_ID = "tripId"
    }
}
