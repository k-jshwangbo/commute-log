package com.jshwangbo.commutelog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.SettingsStore
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.recording.TripRecordingService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsStore: SettingsStore,
    tripRepository: TripRepository,
) : ViewModel() {
    init {
        // 기록 중 프로세스가 죽어 RECORDING으로 남은 기록을 정리한다.
        if (!TripRecordingService.isRunning) {
            viewModelScope.launch { tripRepository.closeDanglingRecordings() }
        }
    }

    /** 온보딩 완료 여부. 저장소에서 읽기 전에는 null. */
    val onboardingDone: StateFlow<Boolean?> = settingsStore.onboardingDone
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
