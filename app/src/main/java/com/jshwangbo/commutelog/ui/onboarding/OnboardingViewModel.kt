package com.jshwangbo.commutelog.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.CarDevice
import com.jshwangbo.commutelog.data.PlaceRepository
import com.jshwangbo.commutelog.data.SettingsStore
import com.jshwangbo.commutelog.data.db.PlaceEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
    placeRepository: PlaceRepository,
) : ViewModel() {

    val carDevice: StateFlow<CarDevice?> = settingsStore.carDevice
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val places: StateFlow<List<PlaceEntity>> = placeRepository.observePlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun finish(onFinished: () -> Unit) {
        viewModelScope.launch {
            settingsStore.setOnboardingDone(true)
            onFinished()
        }
    }
}
