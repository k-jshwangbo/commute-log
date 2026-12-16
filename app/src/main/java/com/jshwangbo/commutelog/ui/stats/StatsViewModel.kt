package com.jshwangbo.commutelog.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.stats.StatsCalculator
import com.jshwangbo.commutelog.stats.TripStats
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatsState(
    val type: TripType = TripType.TO_WORK,
    /** 해당 유형의 완료된 기록이 없으면 null. */
    val stats: TripStats? = null,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    tripRepository: TripRepository,
) : ViewModel() {

    private val type = MutableStateFlow(TripType.TO_WORK)

    val state: StateFlow<StatsState> =
        combine(tripRepository.observeFinishedTrips(), type) { trips, type ->
            StatsState(type, StatsCalculator.compute(trips, type, ZoneId.systemDefault()))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsState())

    fun setType(newType: TripType) {
        type.value = newType
    }
}
