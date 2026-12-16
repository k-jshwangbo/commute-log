package com.jshwangbo.commutelog.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.ui.toLocalDate
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TripsState(
    /** null이면 전체. */
    val filter: TripType? = null,
    /** 날짜별 기록. 최근 날짜가 먼저. */
    val days: List<Pair<LocalDate, List<TripEntity>>> = emptyList(),
)

@HiltViewModel
class TripsViewModel @Inject constructor(
    tripRepository: TripRepository,
) : ViewModel() {

    private val filter = MutableStateFlow<TripType?>(null)

    val state: StateFlow<TripsState> =
        combine(tripRepository.observeFinishedTrips(), filter.asStateFlow()) { trips, filter ->
            TripsState(
                filter = filter,
                days = trips
                    .filter { filter == null || it.type == filter }
                    .groupBy { it.startedAt.toLocalDate() }
                    .toList(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TripsState())

    fun setFilter(type: TripType?) {
        filter.value = type
    }
}
