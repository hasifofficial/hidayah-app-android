package com.hasifofficial.hidayah.core.prayer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.icu.util.TimeZone
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.prayer.PrayerPlace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

/** Why the device's place couldn't be had. */
class PrayerLocationException(val reason: Reason) : Exception(reason.name) {
    enum class Reason {
        /** Location is off for the app. */
        DENIED,

        /** Location is off for the whole device. */
        TURNED_OFF,

        /** No fix could be had right now. */
        UNAVAILABLE,
    }
}

/** Finds the place to show prayer times for. Android asks for the permission from the screen, so this never asks. */
interface PrayerLocating {
    /** Where the device is. Throws [PrayerLocationException]. */
    suspend fun currentPlace(): PrayerPlace

    /** Cities and towns matching [text]. Their time zones may still be a guess; see [confirmTimeZone]. */
    suspend fun places(text: String): List<PrayerPlace>

    /** [place] with its time zone looked up, when its country has several. */
    suspend fun confirmTimeZone(place: PrayerPlace): PrayerPlace
}

/**
 * [PrayerLocating] backed by `LocationManager` and the platform `Geocoder`, with no Google Play
 * Services of our own.
 *
 * Android's geocoder doesn't give time zones. A country with one zone has only one answer; for
 * the others [lookUpTimeZone] asks the prayer times service, which already gets the same
 * rounded coordinates.
 */
class AndroidPrayerLocator(
    context: Context,
    private val lookUpTimeZone: suspend (latitude: Double, longitude: Double) -> String?,
) : PrayerLocating {
    private val context = context.applicationContext
    private val locationManager = this.context.getSystemService(LocationManager::class.java)

    override suspend fun currentPlace(): PrayerPlace {
        if (!hasPermission(context)) throw PrayerLocationException(PrayerLocationException.Reason.DENIED)
        if (locationManager?.let(LocationManagerCompat::isLocationEnabled) == false) {
            throw PrayerLocationException(PrayerLocationException.Reason.TURNED_OFF)
        }
        val location = currentLocation() ?: throw PrayerLocationException(PrayerLocationException.Reason.UNAVAILABLE)
        val latitude = PrayerPlace.rounded(location.latitude)
        val longitude = PrayerPlace.rounded(location.longitude)
        val address = try {
            geocode { geocoder, listener -> geocoder.reverse(latitude, longitude, listener) }.firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val device = java.time.ZoneId.systemDefault().id
        val zones = timeZones(address?.countryCode)
        // The phone normally follows the time where it is. When it clearly doesn't, go by the place.
        val timeZoneId = if (zones.isEmpty() || TimeZone.getCanonicalID(device) in zones) {
            device
        } else {
            timeZoneId(zones, latitude, longitude)
        }
        return PrayerPlace.at(
            name = address?.let { it.locality ?: it.subAdminArea ?: it.adminArea ?: it.countryName }
                ?: context.getString(R.string.prayer_place_current),
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZoneId,
        )
    }

    override suspend fun places(text: String): List<PrayerPlace> =
        geocode { geocoder, listener -> geocoder.search(text, listener) }
            .mapNotNull { address ->
                if (!address.hasLatitude() || !address.hasLongitude()) return@mapNotNull null
                val found = address.searchName ?: return@mapNotNull null
                // "Federal Territory of Kuala Lumpur" for "Kuala Lumpur".
                val name = found.substringAfter(" of ").takeIf { it.equals(text.trim(), ignoreCase = true) } ?: found
                val region = listOfNotNull(address.adminArea, address.countryName)
                    .filter { it.isNotEmpty() && it != name }
                    .distinct()
                    .joinToString(", ")
                PrayerPlace.at(
                    name = name,
                    region = region.ifEmpty { null },
                    latitude = address.latitude,
                    longitude = address.longitude,
                    timeZoneId = nearestTimeZone(timeZones(address.countryCode), address.longitude),
                )
            }
            .distinctBy { it.name to it.region }

    override suspend fun confirmTimeZone(place: PrayerPlace): PrayerPlace {
        val region = TimeZone.getRegion(TimeZone.getCanonicalID(place.timeZoneId) ?: place.timeZoneId)
        return place.copy(timeZoneId = timeZoneId(timeZones(region), place.latitude, place.longitude))
    }

    // Location

    /**
     * The first fix from any usable provider, else the last one known. They are all asked at once:
     * with Google's location accuracy off only GPS answers, and from a cold start it can need most
     * of [FIX_TIMEOUT_MILLIS].
     */
    private suspend fun currentLocation(): Location? {
        val manager = locationManager ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }.filter { it in manager.allProviders }
        val known = lastKnown(manager, providers)
        if (known != null && age(known) < FRESH_MILLIS) return known
        return withTimeoutOrNull(FIX_TIMEOUT_MILLIS) { firstFix(manager, providers) }
            ?: lastKnown(manager, providers)
    }

    @SuppressLint("MissingPermission") // Checked by currentPlace; a permission lost since then is caught.
    private fun lastKnown(manager: LocationManager, providers: List<String>): Location? = providers
        .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        .minByOrNull(::age)

    private fun age(location: Location): Long =
        (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000

    /** Null when no provider can be asked. Otherwise waits until one answers. */
    @SuppressLint("MissingPermission")
    private suspend fun firstFix(manager: LocationManager, providers: List<String>): Location? =
        suspendCancellableCoroutine { continuation ->
            val listener = object : LocationListenerCompat {
                override fun onLocationChanged(location: Location) {
                    runCatching { LocationManagerCompat.removeUpdates(manager, this) }
                    if (continuation.isActive) continuation.resume(location)
                }
            }
            continuation.invokeOnCancellation { runCatching { LocationManagerCompat.removeUpdates(manager, listener) } }
            // Only for a moment, so let GPS help wherever the network can't place the phone. Android
            // lowers this to low power while the app has only the approximate permission.
            val request = LocationRequestCompat.Builder(FIX_INTERVAL_MILLIS)
                .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
                .build()
            val asked = providers.count { provider ->
                // GPS needs the precise permission before Android 12, and providers come and go.
                runCatching {
                    manager.isProviderEnabled(provider).also { enabled ->
                        if (enabled) {
                            LocationManagerCompat.requestLocationUpdates(manager, provider, request, listener, Looper.getMainLooper())
                        }
                    }
                }.getOrDefault(false)
            }
            if (asked == 0 && continuation.isActive) continuation.resume(null)
        }

    // Geocoding

    private suspend fun geocode(request: (Geocoder, GeocodeRequest) -> Unit): List<Address> {
        if (!Geocoder.isPresent()) throw IOException("No geocoder")
        val geocoder = Geocoder(context, Locale.getDefault())
        val result = withTimeoutOrNull(GEOCODE_TIMEOUT_MILLIS) {
            withContext(Dispatchers.IO) {
                suspendCancellableCoroutine<List<Address>> { continuation ->
                    request(
                        geocoder,
                        GeocodeRequest(
                            onResult = { if (continuation.isActive) continuation.resume(it) },
                            onError = { if (continuation.isActive) continuation.resumeWithException(it) },
                        ),
                    )
                }
            }
        }
        return result ?: throw IOException("The geocoder didn't answer")
    }

    private class GeocodeRequest(val onResult: (List<Address>) -> Unit, val onError: (Exception) -> Unit)

    @SuppressLint("NewApi") // run checks the version.
    private fun Geocoder.search(text: String, request: GeocodeRequest) = run(
        request,
        modern = { getFromLocationName(text, MAX_RESULTS, it) },
        legacy = { @Suppress("DEPRECATION") getFromLocationName(text, MAX_RESULTS) },
    )

    @SuppressLint("NewApi")
    private fun Geocoder.reverse(latitude: Double, longitude: Double, request: GeocodeRequest) = run(
        request,
        modern = { getFromLocation(latitude, longitude, 1, it) },
        legacy = { @Suppress("DEPRECATION") getFromLocation(latitude, longitude, 1) },
    )

    @SuppressLint("NewApi")
    private fun run(request: GeocodeRequest, modern: (Geocoder.GeocodeListener) -> Unit, legacy: () -> List<Address>?) {
        if (Build.VERSION.SDK_INT >= 33) {
            modern(object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) = request.onResult(addresses)
                override fun onError(errorMessage: String?) = request.onError(IOException(errorMessage))
            })
        } else {
            runCatching(legacy).fold(
                onSuccess = { request.onResult(it.orEmpty()) },
                onFailure = { request.onError(it as? Exception ?: IOException(it)) },
            )
        }
    }

    /** The found place's own name, such as a suburb's, unless it is a house number or plus code. */
    private val Address.searchName: String?
        get() = featureName?.takeIf { name -> name.isNotEmpty() && name.none(Char::isDigit) }
            ?: locality ?: subAdminArea ?: adminArea ?: countryName

    // Time zones

    private fun timeZones(countryCode: String?): Set<String> = when {
        countryCode.isNullOrEmpty() -> emptySet()
        Build.VERSION.SDK_INT >= 28 ->
            TimeZone.getAvailableIDs(TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, countryCode, null)
        else -> TimeZone.getAvailableIDs(countryCode).mapNotNull(TimeZone::getCanonicalID).toSet()
    }

    private suspend fun timeZoneId(zones: Set<String>, latitude: Double, longitude: Double): String {
        if (zones.size == 1) return zones.first()
        val found = try {
            withTimeoutOrNull(TIME_ZONE_TIMEOUT_MILLIS) { lookUpTimeZone(latitude, longitude) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        return found?.takeIf { id -> runCatching { java.time.ZoneId.of(id) }.isSuccess } ?: nearestTimeZone(zones, longitude)
    }

    /** The zone whose offset best fits the sun at [longitude], when nothing better is known. */
    private fun nearestTimeZone(zones: Set<String>, longitude: Double): String =
        zones.minByOrNull { abs(TimeZone.getTimeZone(it).rawOffset - longitude / 15 * 3_600_000) }
            ?: java.time.ZoneId.systemDefault().id

    companion object {
        private const val MAX_RESULTS = 10
        private const val FIX_TIMEOUT_MILLIS = 45_000L
        private const val FIX_INTERVAL_MILLIS = 1_000L

        /** A fix this recent is as good as a new one for prayer times. */
        private const val FRESH_MILLIS = 5 * 60_000L
        private const val GEOCODE_TIMEOUT_MILLIS = 10_000L
        private const val TIME_ZONE_TIMEOUT_MILLIS = 10_000L

        /**
         * A kilometre is close enough, so the approximate permission is all it needs. Before
         * Android 12 GPS needs the precise one, and the system asks for both alike.
         */
        val PERMISSION: String =
            if (Build.VERSION.SDK_INT >= 31) Manifest.permission.ACCESS_COARSE_LOCATION else Manifest.permission.ACCESS_FINE_LOCATION

        fun hasPermission(context: Context): Boolean =
            listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }
}
