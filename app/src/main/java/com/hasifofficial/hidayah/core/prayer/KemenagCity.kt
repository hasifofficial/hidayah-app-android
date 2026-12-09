package com.hasifofficial.hidayah.core.prayer

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * One of the cities and regencies (kota and kabupaten) Kemenag publishes official prayer times
 * for. The list is bundled as `KemenagCities.json` (in `src/main/resources`), a copy of
 * `/prayer/v1/id/cities.json` on the app's server and of the iOS app's file.
 *
 * @param id such as "dki-jakarta/kota-jakarta": also the path of its timetable.
 * @param name such as "Kota Jakarta".
 * @param province such as "DKI Jakarta".
 * @param latitude the city's or regency's seat, as Kemenag gives it, as is [longitude].
 */
@Serializable
data class KemenagCity(
    val id: String,
    val name: String,
    val province: String,
    val timeZone: String,
    val latitude: Double,
    val longitude: Double,
) {
    companion object {
        /** Farther than this from every seat isn't in Indonesia. Regencies in Papua and Kalimantan are large, so it's generous. */
        private const val MAXIMUM_DISTANCE = 250.0

        private val timeZones = setOf("Asia/Jakarta", "Asia/Pontianak", "Asia/Makassar", "Asia/Jayapura")

        fun covers(timeZoneId: String): Boolean = timeZoneId in timeZones

        fun city(id: String): KemenagCity? = all.firstOrNull { it.id == id }

        /**
         * The city whose seat is nearest to the coordinates. Kemenag publishes no boundaries, so
         * near a border this can be the neighbouring city; the user can choose another in Settings.
         */
        fun nearest(latitude: Double, longitude: Double, cities: List<KemenagCity> = all): KemenagCity? {
            var best: KemenagCity? = null
            var bestDistance = MAXIMUM_DISTANCE
            for (city in cities) {
                val north = (city.latitude - latitude) * 111.2
                val east = (city.longitude - longitude) * 111.2 * cos(latitude * PI / 180)
                val distance = sqrt(north * north + east * east)
                if (distance < bestDistance) {
                    best = city
                    bestDistance = distance
                }
            }
            return best
        }

        /** By province, then name, as they're listed in Settings. */
        val all: List<KemenagCity> by lazy { load() }

        @Serializable
        private class File(val cities: List<KemenagCity>)

        private fun load(): List<KemenagCity> {
            val text = KemenagCity::class.java.getResourceAsStream("/KemenagCities.json")
                ?.bufferedReader()?.use { it.readText() }
                ?: error("KemenagCities.json is missing")
            return Json { ignoreUnknownKeys = true }.decodeFromString(File.serializer(), text).cities
                .sortedWith(compareBy({ it.province }, { it.name }))
        }
    }
}
