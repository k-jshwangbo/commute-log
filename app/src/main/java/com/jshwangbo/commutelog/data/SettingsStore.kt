package com.jshwangbo.commutelog.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class CarDevice(val address: String, val name: String)

@Singleton
class SettingsStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val carDevice: Flow<CarDevice?> = dataStore.data.map { prefs ->
        val address = prefs[CAR_ADDRESS] ?: return@map null
        CarDevice(address, prefs[CAR_NAME].orEmpty())
    }

    val onboardingDone: Flow<Boolean> = dataStore.data.map { it[ONBOARDING_DONE] ?: false }

    /** 마지막으로 "기록하시겠습니까?" 알림을 띄운 시각 (epoch ms). 없으면 0. */
    val lastPromptAt: Flow<Long> = dataStore.data.map { it[LAST_PROMPT_AT] ?: 0L }

    suspend fun setCarDevice(device: CarDevice) {
        dataStore.edit {
            it[CAR_ADDRESS] = device.address
            it[CAR_NAME] = device.name
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { it[ONBOARDING_DONE] = done }
    }

    suspend fun setLastPromptAt(timeMillis: Long) {
        dataStore.edit { it[LAST_PROMPT_AT] = timeMillis }
    }

    private companion object {
        val CAR_ADDRESS = stringPreferencesKey("car_address")
        val CAR_NAME = stringPreferencesKey("car_name")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LAST_PROMPT_AT = longPreferencesKey("last_prompt_at")
    }
}
