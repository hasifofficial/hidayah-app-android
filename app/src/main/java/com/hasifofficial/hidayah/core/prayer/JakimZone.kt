package com.hasifofficial.hidayah.core.prayer

import com.hasifofficial.hidayah.core.models.prayer.PrayerPlace
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * One of the zones JAKIM publishes official prayer times for on e-Solat.
 *
 * @param id such as "WLY01".
 * @param name the districts in it, as e-Solat names them.
 * @param points towns and places in the zone, for finding it from a location.
 */
@Serializable
data class JakimZone(val id: String, val name: String, val points: List<Point>) {
    /**
     * @param radius set for a small zone inside another, such as a mountain top: it only counts
     *   this close, in kilometres.
     */
    @Serializable
    data class Point(val latitude: Double, val longitude: Double, val radius: Double? = null)

    companion object {
        fun covers(timeZoneId: String): Boolean = timeZoneId == "Asia/Kuala_Lumpur" || timeZoneId == "Asia/Kuching"
    }
}

/**
 * JAKIM's zones, as the app's server keeps them (`/prayer/v1/my/zones.json`), so a change of
 * JAKIM's reaches the app without a release. A copy is bundled as `JakimZones.json` (in
 * `src/main/resources`) for until the first download; it is the iOS app's file too.
 *
 * @param updatedAt such as "2027-01-02T00:00:00Z". The later of two lists is used.
 * @param version goes up when JAKIM gives codes to other areas, so a code saved before can be
 *   told from the same code now. 1 is the table that was in code, before Selangor had 9 zones
 *   and Sarawak 12.
 * @param replacements by the version a code was saved from: the codes that stood for another
 *   area then, and the zones that cover it now, the main one first. Empty when nothing clearly does.
 * @param zones in e-Solat's order.
 */
@Serializable
data class JakimZoneList(
    val format: Int,
    val updatedAt: String,
    val version: Int,
    val replacements: Map<String, Map<String, List<String>>>,
    val zones: List<JakimZone>,
) {
    /** Whether the list can be read and makes sense. */
    val isUsable: Boolean
        get() = format == SUPPORTED_FORMAT && zones.isNotEmpty() &&
            zones.distinctBy { it.id }.size == zones.size &&
            zones.all { it.id.isNotEmpty() && it.name.isNotEmpty() }

    /** Whether this should take the place of [other]. Going back to an earlier list means publishing it again with a later date. */
    fun replaces(other: JakimZoneList): Boolean = isUsable && version >= other.version && updatedAt > other.updatedAt

    fun zone(id: String): JakimZone? = zones.firstOrNull { it.id == id }

    /**
     * The zone of the place nearest to the coordinates. JAKIM publishes no boundaries, so
     * beside a border this can give the neighbouring zone; the user can choose another in Settings.
     */
    fun nearest(latitude: Double, longitude: Double): JakimZone? = nearest(latitude, longitude, zones, MAXIMUM_DISTANCE)

    /** Whether a code saved from list [version] stood for another area, or might have. */
    fun wasReassigned(id: String, version: Int): Boolean {
        if (version >= this.version) return false
        val changes = replacements[version.toString()] ?: return true
        return id in changes
    }

    /**
     * The code now for a zone chosen from list [version]: where it was split, the part nearest
     * to [place]. Null goes back to finding it from the place.
     */
    fun current(id: String, version: Int, place: PrayerPlace?): String? {
        if (!wasReassigned(id, version)) return zone(id)?.id
        val parts = replacements[version.toString()]?.get(id).orEmpty().mapNotNull(::zone)
        if (parts.size < 2 || place == null) return parts.firstOrNull()?.id
        return nearest(place.latitude, place.longitude, parts, Double.MAX_VALUE)?.id
    }

    companion object {
        /** The only format this build reads. */
        private const val SUPPORTED_FORMAT = 1

        /** Farther than this from every point isn't in Malaysia. */
        private const val MAXIMUM_DISTANCE = 120.0

        val bundled: JakimZoneList by lazy {
            val text = JakimZoneList::class.java.getResourceAsStream("/JakimZones.json")
                ?.bufferedReader()?.use { it.readText() }
                ?: error("JakimZones.json is missing")
            Json { ignoreUnknownKeys = true }.decodeFromString(serializer(), text)
        }

        private fun nearest(latitude: Double, longitude: Double, zones: List<JakimZone>, within: Double): JakimZone? {
            var best: JakimZone? = null
            var bestDistance = within
            for (zone in zones) {
                for (point in zone.points) {
                    val north = (point.latitude - latitude) * 111.2
                    val east = (point.longitude - longitude) * 111.2 * cos(latitude * PI / 180)
                    var distance = sqrt(north * north + east * east)
                    if (point.radius != null) {
                        if (distance > point.radius) continue
                        // A special zone wins over the town below it.
                        distance *= 0.2
                    }
                    if (distance < bestDistance) {
                        best = zone
                        bestDistance = distance
                    }
                }
            }
            return best
        }
    }
}
