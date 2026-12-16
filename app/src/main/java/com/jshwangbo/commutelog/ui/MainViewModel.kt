package com.jshwangbo.commutelog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jshwangbo.commutelog.data.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsStore: SettingsStore,
) : ViewModel() {
    /** 온보딩 완료 여부. 저장소에서 읽기 전에는 null. */
    val onboardingDone: StateFlow<Boolean?> = settingsStore.onboardingDone
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
