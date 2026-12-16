package com.jshwangbo.commutelog.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.CarDevice
import com.jshwangbo.commutelog.data.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class SettingsViewModel @Inject constructor(
    settingsStore: SettingsStore,
) : ViewModel() {
    val carDevice: StateFlow<CarDevice?> = settingsStore.carDevice
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
