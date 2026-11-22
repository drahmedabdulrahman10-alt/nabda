package io.github.drahmedabdulrahman10_alt.nabda.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

fun hasCoarseLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Returns the device's coarse coordinates (lat, lon) using [LocationManager] only.
 * Tries cached locations (NETWORK -> PASSIVE -> GPS), then requests a single fix with a 15 s timeout.
 * Returns null if permission is missing or location cannot be obtained.
 */
@SuppressLint("MissingPermission")
suspend fun currentCoarseLocation(context: Context): Pair<Double, Double>? {
    if (!hasCoarseLocationPermission(context)) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

    val lastKnownOrder = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
        LocationManager.GPS_PROVIDER
    )
    for (provider in lastKnownOrder) {
        val loc = try {
            manager.getLastKnownLocation(provider)
        } catch (_: SecurityException) {
            return null
        } catch (_: IllegalArgumentException) {
            null
        }
        if (loc != null) return loc.latitude to loc.longitude
    }

    val activeProvider = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    ).firstOrNull { provider ->
        try {
            manager.isProviderEnabled(provider)
        } catch (_: IllegalArgumentException) {
            false
        }
    } ?: return null

    val fresh = withTimeoutOrNull(15_000L) {
        requestSingleLocation(context, manager, activeProvider)
    } ?: return null
    return fresh.latitude to fresh.longitude
}

@SuppressLint("MissingPermission")
private suspend fun requestSingleLocation(
    context: Context,
    manager: LocationManager,
    provider: String
): Location? = suspendCancellableCoroutine { cont ->
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        try {
            manager.getCurrentLocation(
                provider,
                signal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (cont.isActive) cont.resume(location)
            }
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    } else {
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                manager.removeUpdates(this)
                if (cont.isActive) cont.resume(location)
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        cont.invokeOnCancellation { manager.removeUpdates(listener) }
        try {
            @Suppress("DEPRECATION")
            manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        } catch (_: Exception) {
            manager.removeUpdates(listener)
            if (cont.isActive) cont.resume(null)
        }
    }
}
