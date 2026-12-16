package com.jshwangbo.commutelog.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import com.jshwangbo.commutelog.data.CarDevice
import com.jshwangbo.commutelog.hasBluetoothPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class BondedDeviceSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun hasPermission(): Boolean = context.hasBluetoothPermission()

    /** 페어링된 기기 목록. 권한이 없거나 블루투스가 꺼져 있으면 빈 목록. */
    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<CarDevice> {
        if (!hasPermission()) return emptyList()
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: return emptyList()
        return adapter.bondedDevices.orEmpty()
            .map { CarDevice(address = it.address, name = it.name ?: it.address) }
            .sortedBy { it.name.lowercase() }
    }
}
