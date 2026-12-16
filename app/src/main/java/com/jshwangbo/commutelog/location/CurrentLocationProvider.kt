package com.jshwangbo.commutelog.location

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.jshwangbo.commutelog.hasFineLocationPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class GeoPoint(val latitude: Double, val longitude: Double)

class CurrentLocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    /** 현재 위치를 한 번 조회한다. 권한이 없거나 위치를 얻지 못하면 null. */
    @SuppressLint("MissingPermission")
    suspend fun current(): GeoPoint? {
        if (!context.hasFineLocationPermission()) return null
        return try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
                ?.let { GeoPoint(it.latitude, it.longitude) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
}
