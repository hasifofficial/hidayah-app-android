package com.hasifofficial.hidayah.core.prayer

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * One of the zones JAKIM publishes official prayer times for on e-Solat.
 *
 * @param id such as "WLY01".
 * @param name the districts in it, as e-Solat names them.
 * @param points towns and places in the zone, for finding it from a location. Empty for a zone
 *   that can only be chosen by hand.
 */
class JakimZone private constructor(val id: String, val name: String, private vararg val points: Point) {
    /**
     * @param radius set for a small zone inside another, such as a mountain top: it only counts
     *   this close, in kilometres.
     */
    private class Point(val latitude: Double, val longitude: Double, val radius: Double? = null)

    companion object {
        /** Farther than this from every point isn't in Malaysia. */
        private const val MAXIMUM_DISTANCE = 120.0

        fun covers(timeZoneId: String): Boolean = timeZoneId == "Asia/Kuala_Lumpur" || timeZoneId == "Asia/Kuching"

        fun zone(id: String): JakimZone? = all.firstOrNull { it.id == id }

        /**
         * The zone of the place nearest to the coordinates. JAKIM publishes no boundaries, so
         * beside a border this can give the neighbouring zone; the user can choose another in Settings.
         */
        fun nearest(latitude: Double, longitude: Double): JakimZone? {
            var best: JakimZone? = null
            var bestDistance = MAXIMUM_DISTANCE
            for (zone in all) {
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

        /** In e-Solat's order. */
        val all: List<JakimZone> = listOf(
            JakimZone(
                "JHR01", "Pulau Aur dan Pulau Pemanggil",
                Point(2.45, 104.52), Point(2.58, 104.33),
            ),
            JakimZone(
                "JHR02", "Johor Bahru, Kota Tinggi, Mersing, Kulai",
                Point(1.49, 103.74), Point(1.66, 103.6), Point(1.74, 103.9), Point(2.43, 103.84),
                Point(1.4, 104.13), Point(1.42, 103.63), Point(1.83, 103.66), Point(2.27, 103.86),
                Point(2.4, 103.6), Point(1.56, 104.23), Point(1.93, 104.11), Point(1.47, 103.9),
                Point(2.0, 103.7),
            ),
            JakimZone(
                "JHR03", "Kluang, Pontian",
                Point(2.03, 103.32), Point(1.49, 103.39), Point(1.83, 103.3), Point(2.25, 103.55),
                Point(1.51, 103.51), Point(1.63, 103.28), Point(1.33, 103.45), Point(1.82, 103.47),
                Point(2.19, 103.2), Point(2.1, 103.28),
            ),
            JakimZone(
                "JHR04", "Batu Pahat, Muar, Segamat, Gemas Johor, Tangkak",
                Point(1.85, 102.93), Point(2.04, 102.57), Point(2.51, 102.82), Point(2.58, 102.62),
                Point(2.27, 102.54), Point(2.01, 103.06), Point(2.38, 103.02), Point(2.32, 103.12),
                Point(2.15, 102.77), Point(1.67, 103.15), Point(1.91, 103.18), Point(2.57, 102.72),
                Point(2.33, 102.85), Point(1.98, 102.88), Point(2.25, 103.04),
            ),
            JakimZone(
                "KDH01", "Kota Setar, Kubang Pasu, Pokok Sena (Daerah Kecil)",
                Point(6.12, 100.37), Point(6.27, 100.42), Point(6.17, 100.52), Point(6.43, 100.43),
                Point(6.5, 100.42), Point(6.1, 100.3), Point(6.38, 100.3), Point(6.25, 100.28),
                Point(6.46, 100.5),
            ),
            JakimZone(
                "KDH02", "Kuala Muda, Yan, Pendang",
                Point(5.65, 100.49), Point(5.8, 100.37), Point(5.99, 100.48), Point(5.82, 100.48),
                Point(5.73, 100.51), Point(5.58, 100.36), Point(5.68, 100.37), Point(5.98, 100.61),
                Point(5.6, 100.57), Point(5.9, 100.38),
            ),
            JakimZone(
                "KDH03", "Padang Terap, Sik",
                Point(6.25, 100.61), Point(5.81, 100.74), Point(6.5, 100.66), Point(6.17, 100.75),
                Point(5.95, 100.82), Point(6.25, 100.78), Point(5.82, 100.63), Point(6.1, 100.95),
            ),
            JakimZone(
                "KDH04", "Baling",
                Point(5.67, 100.92), Point(5.65, 100.83), Point(5.6, 100.65), Point(5.8, 100.92),
            ),
            JakimZone(
                "KDH05", "Bandar Baharu, Kulim",
                Point(5.37, 100.56), Point(5.13, 100.5), Point(5.21, 100.62), Point(5.51, 100.55),
                Point(5.43, 100.53), Point(5.47, 100.65), Point(5.35, 100.68),
            ),
            JakimZone(
                "KDH06", "Langkawi",
                Point(6.35, 99.8), Point(6.32, 99.84), Point(6.29, 99.73), Point(6.43, 99.76),
            ),
            JakimZone(
                "KDH07", "Puncak Gunung Jerai",
                Point(5.79, 100.43, 3.0),
            ),
            JakimZone(
                "KTN01", "Bachok, Kota Bharu, Machang, Pasir Mas, Pasir Puteh, Tanah Merah, Tumpat, Kuala Krai, Mukim Chiku",
                Point(6.13, 102.24), Point(6.07, 102.4), Point(5.77, 102.22), Point(6.04, 102.14),
                Point(5.83, 102.4), Point(5.81, 102.15), Point(6.2, 102.17), Point(5.53, 102.2),
                Point(5.38, 102.23), Point(5.38, 102.02), Point(4.95, 102.2), Point(6.02, 101.98),
                Point(4.93, 102.4), Point(5.8, 101.95), Point(5.5, 101.98), Point(4.75, 102.37),
            ),
            JakimZone(
                "KTN02", "Gua Musang (Galas, Bertam), Jeli, Lojing",
                Point(4.88, 101.97), Point(5.7, 101.84), Point(4.72, 101.48), Point(4.95, 101.78),
                Point(5.15, 101.95), Point(5.0, 101.6), Point(5.79, 101.88), Point(4.9, 101.77),
                Point(5.6, 101.7), Point(4.7, 101.92), Point(5.15, 101.6), Point(4.72, 101.9),
            ),
            JakimZone(
                "MLK01", "Seluruh Negeri Melaka",
                Point(2.2, 102.25), Point(2.38, 102.21), Point(2.31, 102.43), Point(2.35, 102.11),
                Point(2.15, 102.43), Point(2.45, 102.23), Point(2.39, 102.38),
            ),
            JakimZone(
                "NGS01", "Tampin, Jempol",
                Point(2.47, 102.23), Point(2.81, 102.4), Point(2.58, 102.6), Point(2.53, 102.4),
                Point(2.72, 102.51), Point(2.95, 102.45), Point(2.75, 102.65), Point(2.47, 102.42),
            ),
            JakimZone(
                "NGS02", "Jelebu, Kuala Pilah, Rembau",
                Point(2.94, 102.07), Point(2.74, 102.25), Point(2.59, 102.09), Point(3.0, 102.0),
                Point(3.0, 102.25), Point(2.8, 102.3), Point(2.58, 102.28), Point(2.6, 102.06),
            ),
            JakimZone(
                "NGS03", "Port Dickson, Seremban",
                Point(2.73, 101.94), Point(2.52, 101.8), Point(2.81, 101.8), Point(2.57, 101.83),
                Point(2.42, 101.94), Point(2.87, 101.94), Point(2.49, 102.0), Point(2.58, 101.96),
            ),
            JakimZone(
                "PHG01", "Pulau Tioman",
                Point(2.8, 104.17),
            ),
            JakimZone(
                "PHG02", "Kuantan, Pekan, Muadzam Shah",
                Point(3.81, 103.33), Point(3.49, 103.39), Point(3.06, 103.08), Point(3.7, 103.1),
                Point(3.14, 103.44), Point(3.92, 103.03), Point(4.12, 103.39), Point(3.43, 102.92),
                Point(3.47, 103.13), Point(3.88, 103.15), Point(4.05, 103.0),
            ),
            JakimZone(
                "PHG03", "Jerantut, Temerloh, Maran, Bera, Chenor, Jengka",
                Point(3.94, 102.36), Point(3.45, 102.42), Point(3.58, 102.77), Point(3.27, 102.45),
                Point(3.49, 102.6), Point(3.78, 102.55), Point(4.38, 102.4), Point(3.48, 102.35),
                Point(3.5, 102.19), Point(3.25, 102.41), Point(3.7, 102.37), Point(3.7, 102.9),
                Point(4.1, 102.45), Point(3.12, 102.38), Point(3.1, 102.6), Point(3.97, 102.2),
                Point(4.5, 102.55), Point(3.65, 102.7), Point(4.35, 102.65), Point(3.95, 102.75),
            ),
            JakimZone(
                "PHG04", "Bentong, Lipis, Raub",
                Point(3.52, 101.91), Point(4.18, 102.05), Point(3.79, 101.86), Point(3.41, 102.03),
                Point(4.65, 102.02), Point(4.02, 101.97), Point(3.9, 101.83), Point(4.25, 101.8),
                Point(4.23, 101.98), Point(3.48, 102.0), Point(3.18, 102.02), Point(4.13, 102.03),
                Point(4.4, 102.18), Point(4.25, 101.68), Point(3.87, 101.72), Point(3.8, 102.05),
                Point(4.4, 101.85),
            ),
            JakimZone(
                "PHG05", "Genting Sempah, Janda Baik, Bukit Tinggi",
                Point(3.33, 101.86), Point(3.35, 101.83), Point(3.35, 101.79),
            ),
            JakimZone(
                "PHG06", "Cameron Highlands, Genting Highlands, Bukit Fraser",
                Point(4.47, 101.38), Point(4.41, 101.39), Point(4.57, 101.41), Point(3.42, 101.79, 5.0),
                Point(3.71, 101.74, 5.0), Point(4.59, 101.42), Point(4.38, 101.47),
            ),
            JakimZone(
                "PHG07", "Rompin, Endau, Pontian",
                Point(2.8, 103.48), Point(2.65, 103.6), Point(2.88, 103.45), Point(2.65, 103.4),
                Point(3.02, 103.28),
            ),
            JakimZone(
                "PLS01", "Kangar, Padang Besar, Arau",
                Point(6.44, 100.2), Point(6.43, 100.27), Point(6.66, 100.32), Point(6.4, 100.13),
                Point(6.53, 100.24),
            ),
            JakimZone(
                "PNG01", "Seluruh Negeri Pulau Pinang",
                Point(5.41, 100.33), Point(5.36, 100.46), Point(5.4, 100.37), Point(5.3, 100.26),
                Point(5.35, 100.23), Point(5.17, 100.48), Point(5.52, 100.43), Point(5.46, 100.21),
                Point(5.28, 100.48),
            ),
            JakimZone(
                "PRK01", "Tapah, Slim River, Tanjung Malim",
                Point(4.2, 101.26), Point(3.83, 101.4), Point(3.69, 101.52), Point(4.11, 101.29),
                Point(3.99, 101.31), Point(3.89, 101.38), Point(4.24, 101.19), Point(3.75, 101.35),
                Point(3.92, 101.5),
            ),
            JakimZone(
                "PRK02", "Kuala Kangsar, Sg. Siput, Ipoh, Batu Gajah, Kampar",
                Point(4.6, 101.08), Point(4.77, 100.94), Point(4.82, 101.07), Point(4.47, 101.04),
                Point(4.31, 101.15), Point(4.93, 101.1), Point(4.67, 101.16), Point(4.47, 101.17),
                Point(4.6, 100.88), Point(4.78, 100.85), Point(4.35, 101.12), Point(4.7, 101.25),
                Point(4.42, 100.99), Point(4.95, 101.25), Point(4.95, 100.98), Point(4.6, 101.28),
            ),
            JakimZone(
                "PRK03", "Lenggong, Pengkalan Hulu, Grik",
                Point(5.11, 100.97), Point(5.71, 101.0), Point(5.42, 101.13), Point(5.22, 101.08),
                Point(5.6, 101.05), Point(5.0, 100.98),
            ),
            JakimZone(
                "PRK04", "Temengor, Belum",
                Point(5.32, 101.35), Point(5.65, 101.45), Point(5.8, 101.45), Point(5.15, 101.38),
                Point(5.55, 101.35),
            ),
            JakimZone(
                "PRK05", "Kg Gajah, Teluk Intan, Bagan Datuk, Seri Iskandar, Beruas, Parit, Lumut, Sitiawan, Pulau Pangkor",
                Point(4.02, 101.02), Point(4.36, 100.98), Point(4.23, 100.63), Point(4.22, 100.7),
                Point(4.22, 100.55), Point(3.99, 100.79), Point(4.5, 100.78), Point(4.47, 100.91),
                Point(4.18, 100.94), Point(3.88, 100.93), Point(4.46, 100.63), Point(4.08, 101.13),
                Point(4.35, 100.88), Point(4.35, 100.58), Point(4.05, 101.17), Point(4.3, 100.76),
            ),
            JakimZone(
                "PRK06", "Selama, Taiping, Bagan Serai, Parit Buntar",
                Point(4.85, 100.74), Point(5.22, 100.69), Point(5.01, 100.54), Point(5.13, 100.49),
                Point(5.0, 100.43), Point(4.84, 100.63), Point(4.69, 100.7), Point(4.98, 100.8),
                Point(4.95, 100.63), Point(4.79, 100.73), Point(5.08, 100.6), Point(5.15, 100.72),
                Point(4.58, 100.65), Point(5.15, 100.82),
            ),
            JakimZone(
                "PRK07", "Bukit Larut",
                Point(4.86, 100.79, 3.0),
            ),
            JakimZone(
                "SBH01", "Bahagian Sandakan (Timur), Bukit Garam, Semawang, Temanggong, Tambisan, Bandar Sandakan, Sukau",
                Point(5.84, 118.06), Point(5.53, 117.85), Point(5.51, 118.28), Point(5.45, 119.12),
                Point(5.85, 117.8), Point(5.4, 118.75), Point(5.4, 117.93), Point(5.25, 118.85),
                Point(5.68, 118.38),
            ),
            JakimZone(
                "SBH02", "Beluran, Telupid, Pinangah, Terusan, Kuamut, Bahagian Sandakan (Barat)",
                Point(5.89, 117.55), Point(5.63, 117.13), Point(5.05, 116.75), Point(6.2, 117.4),
                Point(5.22, 117.5), Point(5.27, 116.98), Point(6.45, 117.4), Point(5.05, 117.05),
                Point(5.4, 117.45), Point(6.65, 117.45), Point(4.95, 117.1), Point(5.75, 117.35),
            ),
            JakimZone(
                "SBH03", "Lahad Datu, Silabukan, Kunak, Sahabat, Semporna, Tungku, Bahagian Tawau  (Timur)",
                Point(5.03, 118.33), Point(4.68, 118.25), Point(4.48, 118.61), Point(5.02, 118.88),
                Point(5.1, 119.1), Point(5.05, 118.52), Point(4.96, 117.8), Point(5.18, 118.2),
                Point(4.45, 118.7),
            ),
            JakimZone(
                "SBH04", "Bandar Tawau, Balong, Merotai, Kalabakan, Bahagian Tawau (Barat)",
                Point(4.25, 117.89), Point(4.4, 118.15), Point(4.35, 117.75), Point(4.42, 117.48),
                Point(4.6, 117.15), Point(4.62, 117.45), Point(4.2, 117.75), Point(4.45, 117.1),
                Point(4.28, 118.05),
            ),
            JakimZone(
                "SBH05", "Kudat, Kota Marudu, Pitas, Pulau Banggi, Bahagian Kudat",
                Point(6.88, 116.84), Point(6.49, 116.77), Point(6.71, 117.05), Point(7.25, 117.2),
                Point(6.65, 116.78), Point(6.6, 117.15), Point(6.5, 116.85),
            ),
            JakimZone(
                "SBH06", "Gunung Kinabalu",
                Point(6.075, 116.558, 6.0),
            ),
            JakimZone(
                "SBH07", "Kota Kinabalu, Ranau, Kota Belud, Tuaran, Penampang, Papar, Putatan, Bahagian Pantai Barat",
                Point(5.98, 116.07), Point(5.97, 116.68), Point(6.35, 116.43), Point(6.18, 116.23),
                Point(5.92, 116.12), Point(5.73, 115.93), Point(5.9, 116.05), Point(5.58, 115.86),
                Point(5.99, 116.58), Point(6.13, 116.27), Point(6.2, 116.8), Point(6.05, 116.72),
                Point(5.9, 116.95), Point(5.53, 115.83), Point(5.85, 116.25),
            ),
            JakimZone(
                "SBH08", "Pensiangan, Keningau, Tambunan, Nabawan, Bahagian Pendalaman (Atas)",
                Point(5.34, 116.16), Point(5.67, 116.36), Point(5.05, 116.45), Point(4.55, 116.32),
                Point(5.15, 116.3), Point(4.7, 116.48), Point(5.48, 116.27), Point(4.6, 116.65),
                Point(5.4, 116.2), Point(4.9, 116.75),
            ),
            JakimZone(
                "SBH09", "Beaufort, Kuala Penyu, Sipitang, Tenom, Long Pasia, Membakut, Weston, Bahagian Pendalaman (Bawah)",
                Point(5.35, 115.75), Point(5.58, 115.6), Point(5.08, 115.55), Point(5.13, 115.95),
                Point(4.4, 115.72), Point(5.47, 115.8), Point(5.22, 115.6), Point(5.23, 115.98),
                Point(4.92, 115.92), Point(4.6, 115.8), Point(4.9, 115.68), Point(4.7, 116.0),
            ),
            JakimZone(
                "SGR01", "Gombak, Petaling, Sepang, Hulu Langat, Hulu Selangor, Shah Alam",
                Point(3.07, 101.52), Point(3.11, 101.61), Point(3.25, 101.65), Point(2.69, 101.75),
                Point(2.99, 101.79), Point(3.11, 101.82), Point(3.56, 101.66), Point(3.32, 101.58),
                Point(2.92, 101.65), Point(2.74, 101.7), Point(3.36, 101.6), Point(3.46, 101.64),
                Point(3.63, 101.57), Point(3.05, 101.58), Point(2.95, 101.85), Point(3.21, 101.57),
                Point(3.0, 101.62), Point(3.24, 101.65), Point(2.86, 101.68), Point(2.82, 101.73),
                Point(3.43, 101.67), Point(2.65, 101.71), Point(3.15, 101.76), Point(3.4, 101.48),
                Point(3.42, 101.55), Point(3.6, 101.75),
            ),
            JakimZone(
                "SGR02", "Kuala Selangor, Sabak Bernam",
                Point(3.34, 101.25), Point(3.77, 100.99), Point(3.43, 101.18), Point(3.51, 101.1),
                Point(3.67, 100.98), Point(3.38, 101.41), Point(3.23, 101.31), Point(3.31, 101.39),
                Point(3.55, 101.25), Point(3.73, 101.1), Point(3.7, 101.22),
            ),
            JakimZone(
                "SGR03", "Klang, Kuala Langat",
                Point(3.04, 101.45), Point(2.81, 101.5), Point(3.0, 101.39), Point(3.14, 101.38),
                Point(2.88, 101.5), Point(3.02, 101.26), Point(2.75, 101.44), Point(2.93, 101.46),
                Point(2.66, 101.56), Point(2.88, 101.37), Point(3.13, 101.44),
            ),
            JakimZone(
                "SWK01", "Limbang, Lawas, Sundar, Trusan",
                Point(4.75, 115.0), Point(4.85, 115.4), Point(4.9, 115.23), Point(4.77, 115.3),
                Point(3.97, 115.62), Point(4.5, 114.93), Point(4.22, 115.58), Point(4.6, 115.5),
                Point(4.1, 115.2), Point(4.95, 115.52),
            ),
            JakimZone(
                "SWK02", "Miri, Niah, Bekenu, Sibuti, Marudi",
                Point(4.4, 113.99), Point(3.85, 113.72), Point(4.06, 113.85), Point(4.18, 114.32),
                Point(3.98, 113.78), Point(3.74, 115.45), Point(3.77, 114.4), Point(4.05, 114.81),
                Point(3.8, 113.76), Point(3.4, 114.6), Point(3.3, 114.85), Point(3.97, 115.07),
                Point(3.2, 115.4), Point(3.9, 114.1), Point(3.17, 115.23), Point(4.0, 114.1), Point(3.05, 114.9),
                Point(3.45, 114.25),
            ),
            JakimZone(
                "SWK03", "Pandan, Belaga, Suai, Tatau, Sebauh, Bintulu",
                Point(3.17, 113.04), Point(2.88, 112.86), Point(3.11, 113.27), Point(2.7, 113.78),
                Point(3.6, 113.55), Point(3.05, 113.35), Point(2.76, 114.05), Point(2.65, 114.37),
                Point(2.95, 113.9), Point(3.15, 113.7), Point(2.9, 114.65), Point(3.05, 113.55),
                Point(2.7, 113.1), Point(2.1, 114.4), Point(2.45, 113.95), Point(2.4, 114.4),
            ),
            JakimZone(
                "SWK04", "Sibu, Mukah, Dalat, Song, Igan, Oya, Balingian, Kanowit, Kapit",
                Point(2.29, 111.83), Point(2.9, 112.1), Point(2.74, 111.94), Point(2.01, 112.55),
                Point(2.82, 111.72), Point(2.86, 111.88), Point(2.94, 112.54), Point(2.1, 112.15),
                Point(2.02, 112.94), Point(2.52, 112.32), Point(2.27, 113.08), Point(2.15, 112.0),
                Point(1.8, 113.2), Point(1.9, 113.75), Point(1.6, 114.1), Point(2.0, 113.4), Point(1.75, 112.6),
                Point(2.15, 113.75), Point(1.65, 113.45),
            ),
            JakimZone(
                "SWK05", "Sarikei, Matu, Julau, Rajang, Daro, Bintangor, Belawai",
                Point(2.13, 111.52), Point(2.68, 111.53), Point(2.02, 111.92), Point(2.52, 111.43),
                Point(2.17, 111.64), Point(2.23, 111.22), Point(2.15, 111.22), Point(1.88, 111.68),
                Point(1.8, 111.9), Point(2.15, 111.35),
            ),
            JakimZone(
                "SWK06", "Lubok Antu, Sri Aman, Roban, Debak, Kabong, Lingga, Engkelili, Betong, Spaoh, Pusa, Saratok",
                Point(1.24, 111.46), Point(1.41, 111.53), Point(1.74, 111.35), Point(1.04, 111.83),
                Point(1.9, 111.4), Point(1.57, 111.43), Point(1.87, 111.1), Point(1.35, 111.18),
                Point(1.14, 111.66), Point(1.47, 111.44), Point(1.62, 111.27), Point(1.2, 112.05),
                Point(1.45, 111.75), Point(1.72, 111.58),
            ),
            JakimZone(
                "SWK07", "Serian, Simunjan, Samarahan, Sebuyau, Meludam",
                Point(1.46, 110.5), Point(1.17, 110.57), Point(1.39, 110.75), Point(1.52, 110.93),
                Point(1.55, 110.6), Point(1.02, 110.36), Point(1.05, 110.75), Point(1.62, 111.05),
                Point(1.55, 110.75), Point(1.33, 110.42), Point(1.25, 110.7),
            ),
            JakimZone(
                "SWK08", "Kuching, Bau, Lundu, Sematan",
                Point(1.55, 110.35), Point(1.42, 110.15), Point(1.67, 109.85), Point(1.8, 109.77),
                Point(1.25, 110.28), Point(1.74, 110.32), Point(1.68, 110.45), Point(2.02, 109.64),
            ),
            JakimZone("SWK09", "Zon Khas (Kampung Patarikan)"),
            JakimZone(
                "TRG01", "Kuala Terengganu, Marang, Kuala Nerus",
                Point(5.33, 103.13), Point(5.21, 103.21), Point(5.38, 103.08), Point(5.03, 103.3),
                Point(5.22, 103.1), Point(5.35, 103.13), Point(5.45, 103.05), Point(5.12, 103.2),
            ),
            JakimZone(
                "TRG02", "Besut, Setiu",
                Point(5.83, 102.55), Point(5.73, 102.5), Point(5.58, 102.72), Point(5.53, 102.75),
                Point(5.83, 102.56), Point(5.45, 102.75), Point(5.53, 102.95), Point(5.6, 102.5),
                Point(5.92, 102.73), Point(5.63, 102.8), Point(5.37, 102.88),
            ),
            JakimZone(
                "TRG03", "Hulu Terengganu",
                Point(5.07, 103.01), Point(5.0, 102.75), Point(5.07, 103.08), Point(4.95, 102.6),
                Point(4.8, 102.75), Point(5.19, 103.02), Point(5.02, 102.92), Point(5.25, 102.85),
                Point(5.15, 102.6),
            ),
            JakimZone(
                "TRG04", "Dungun, Kemaman",
                Point(4.76, 103.42), Point(4.23, 103.42), Point(4.64, 103.44), Point(4.52, 103.45),
                Point(4.63, 103.0), Point(4.76, 103.2), Point(4.15, 103.15), Point(4.35, 103.48),
                Point(4.25, 103.2), Point(4.93, 103.2), Point(4.6, 102.95), Point(4.35, 103.05),
            ),
            JakimZone(
                "WLY01", "Kuala Lumpur, Putrajaya",
                Point(3.14, 101.69), Point(2.93, 101.69), Point(3.09, 101.73), Point(3.21, 101.64),
                Point(3.2, 101.71), Point(3.06, 101.68), Point(3.19, 101.66),
            ),
            JakimZone(
                "WLY02", "Labuan",
                Point(5.3, 115.23),
            ),
        )
    }
}
