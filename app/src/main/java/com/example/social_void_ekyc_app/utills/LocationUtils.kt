package com.example.social_void_ekyc_app.utills

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class LatLng(val latitude: Double, val longitude: Double)

object LocationUtils {

    fun hasPermission(ctx: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }


    @Suppress("MissingPermission")
    suspend fun currentLatLng(ctx: Context): LatLng? = withContext(Dispatchers.Main) {
        if (!hasPermission(ctx)) return@withContext null
        val client = LocationServices.getFusedLocationProviderClient(ctx)

        // 1) ลอง getCurrentLocation ก่อน
        val cts = CancellationTokenSource()
        val live = suspendCancellableCoroutine<LatLng?> { cont ->
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    cont.resume(loc?.let { LatLng(it.latitude, it.longitude) })
                }
                .addOnFailureListener { _ -> cont.resume(null) }

            cont.invokeOnCancellation { cts.cancel() }
        }
        if (live != null) return@withContext live

        // 2) Fallback: lastLocation
        suspendCancellableCoroutine<LatLng?> { cont ->
            client.lastLocation
                .addOnSuccessListener { loc ->
                    cont.resume(loc?.let { LatLng(it.latitude, it.longitude) })
                }
                .addOnFailureListener { _ -> cont.resume(null) }
        }
    }
}