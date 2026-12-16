package com.jshwangbo.commutelog.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.location.GeoPoint
import com.jshwangbo.commutelog.stats.StatsCalculator
import com.jshwangbo.commutelog.ui.toLocalDate
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeSummary(
    /** 이번 주(월요일부터) 출근 평균 소요 시간. 기록이 없으면 null. */
    val weekToWorkMillis: Long? = null,
    val weekToHomeMillis: Long? = null,
    val recent: List<TripEntity> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    tripRepository: TripRepository,
) : ViewModel() {

    /** 기록 중인 주행. 없으면 null. */
    val recording: StateFlow<TripEntity?> = tripRepository.observeRecordingTrip()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val recordingRoute: StateFlow<List<GeoPoint>> = tripRepository.observeRecordingTrip()
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else tripRepository.observeTrackPoints(id)
        }
        .map { points -> points.map { GeoPoint(it.latitude, it.longitude) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summary: StateFlow<HomeSummary> = tripRepository.observeFinishedTrips()
        .map { trips ->
            val weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val thisWeek = trips.filter { it.startedAt.toLocalDate() >= weekStart }
            HomeSummary(
                weekToWorkMillis =
                    StatsCalculator.summarize(thisWeek, TripType.TO_WORK)?.averageMillis,
                weekToHomeMillis =
                    StatsCalculator.summarize(thisWeek, TripType.TO_HOME)?.averageMillis,
                recent = trips.take(RECENT_COUNT),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeSummary())

    private companion object {
        const val RECENT_COUNT = 5
    }
}
