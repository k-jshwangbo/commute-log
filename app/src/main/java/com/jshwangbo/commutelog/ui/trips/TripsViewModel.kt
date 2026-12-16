package com.jshwangbo.commutelog.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.data.db.TripEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class TripsViewModel @Inject constructor(
    tripRepository: TripRepository,
) : ViewModel() {
    val trips: StateFlow<List<TripEntity>> = tripRepository.observeFinishedTrips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
