package com.jshwangbo.commutelog.ui.car

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.bluetooth.BondedDeviceSource
import com.jshwangbo.commutelog.data.CarDevice
import com.jshwangbo.commutelog.data.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CarPickerState(
    val hasPermission: Boolean = true,
    val devices: List<CarDevice> = emptyList(),
)

@HiltViewModel
class CarPickerViewModel @Inject constructor(
    private val bondedDeviceSource: BondedDeviceSource,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _state = MutableStateFlow(CarPickerState())
    val state: StateFlow<CarPickerState> = _state.asStateFlow()

    val selected: StateFlow<CarDevice?> = settingsStore.carDevice
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        refresh()
    }

    fun refresh() {
        _state.value = CarPickerState(
            hasPermission = bondedDeviceSource.hasPermission(),
            devices = bondedDeviceSource.bondedDevices(),
        )
    }

    fun select(device: CarDevice) {
        viewModelScope.launch { settingsStore.setCarDevice(device) }
    }
}
