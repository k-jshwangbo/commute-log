package com.jshwangbo.commutelog.ui.settings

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

@HiltViewModel
class SettingsViewModel @Inject constructor(
    settingsStore: SettingsStore,
    placeRepository: PlaceRepository,
) : ViewModel() {
    val carDevice: StateFlow<CarDevice?> = settingsStore.carDevice
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val places: StateFlow<List<PlaceEntity>> = placeRepository.observePlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
