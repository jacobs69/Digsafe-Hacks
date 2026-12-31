package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves real curved street-following OpenStreetMap road geometry for DigSafe road segments.
 * 1) Provides instant multi-point Mumbai street fallback paths so roads never render as 2-point straight lines.
 * 2) Fetches exact road-snapped GeoJSON polylines from OSRM (OpenStreetMap routing engine) on Dispatchers.IO
 *    and caches them in memory + SharedPreferences for instant offline reuse.
 */
object RoadGeometryResolver {
    private const val TAG = "RoadGeometryResolver"
    private const val PREFS_NAME = "digsafe_road_geom_cache"
    private val memoryCache = ConcurrentHashMap<String, List<Pair<Double, Double>>>()

    // Curated multi-point fallback waypoints aligned with actual Mumbai streets
    private val fallbackWaypoints: Map<String, List<Pair<Double, Double>>> = mapOf(
        // Western Line
        "WL-ROAD-01" to listOf(
            19.0510 to 72.8388, 19.0548 to 72.8382, 19.0589 to 72.8375, 19.0628 to 72.8369, 19.0668 to 72.8371
        ),
        "WL-ROAD-02" to listOf(
            19.0612 to 72.8336, 19.0649 to 72.8342, 19.0686 to 72.8351, 19.0731 to 72.8356, 19.0778 to 72.8358
        ),
        "WL-ROAD-03" to listOf(
            19.0858 to 72.8266, 19.0898 to 72.8260, 19.0942 to 72.8263, 19.0998 to 72.8274, 19.1052 to 72.8286
        ),
        "WL-ROAD-04" to listOf(
            19.1128 to 72.8430, 19.1172 to 72.8442, 19.1221 to 72.8449, 19.1270 to 72.8455, 19.1322 to 72.8460
        ),
        "WL-ROAD-05" to listOf(
            19.1462 to 72.8338, 19.1508 to 72.8332, 19.1559 to 72.8339, 19.1615 to 72.8348, 19.1672 to 72.8356
        ),
        "WL-ROAD-06" to listOf(
            19.1860 to 72.8482, 19.1930 to 72.8495, 19.2012 to 72.8508, 19.2102 to 72.8524, 19.2190 to 72.8538
        ),
        "WL-ROAD-07" to listOf(
            19.0312 to 72.8398, 19.0348 to 72.8406, 19.0389 to 72.8409, 19.0424 to 72.8412, 19.0458 to 72.8414
        ),
        "WL-ROAD-08" to listOf(
            19.0152 to 72.8365, 19.0185 to 72.8371, 19.0218 to 72.8382, 19.0247 to 72.8389, 19.0276 to 72.8394
        ),
        "WL-ROAD-09" to listOf(
            18.9990 to 72.8154, 19.0034 to 72.8162, 19.0079 to 72.8159, 19.0124 to 72.8165, 19.0168 to 72.8172
        ),
        "WL-ROAD-10" to listOf(
            18.9324 to 72.8256, 18.9321 to 72.8281, 18.9319 to 72.8306, 18.9317 to 72.8325, 18.9316 to 72.8342
        ),
        // Gajanan Maharaj Rd, Goregaon West (near Goregaon Station W / Jawahar Nagar / S.V. Road)
        "WL-ROAD-11" to listOf(
            19.1628 to 72.8438, 19.1641 to 72.8449, 19.1656 to 72.8461, 19.1670 to 72.8476, 19.1686 to 72.8492
        ),
        // Central Line
        "CL-ROAD-01" to listOf(
            19.0176 to 72.8475, 19.0212 to 72.8489, 19.0248 to 72.8498, 19.0285 to 72.8511, 19.0320 to 72.8520
        ),
        "CL-ROAD-02" to listOf(
            19.0655 to 72.8780, 19.0698 to 72.8794, 19.0742 to 72.8819, 19.0788 to 72.8838, 19.0830 to 72.8855
        ),
        "CL-ROAD-03" to listOf(
            19.0862 to 72.9052, 19.0908 to 72.9074, 19.0954 to 72.9091, 19.1000 to 72.9110, 19.1045 to 72.9125
        ),
        "CL-ROAD-04" to listOf(
            18.9388 to 72.8350, 18.9412 to 72.8358, 18.9436 to 72.8364, 18.9460 to 72.8371, 18.9482 to 72.8376
        ),
        "CL-ROAD-05" to listOf(
            19.1670 to 72.9480, 19.1715 to 72.9498, 19.1762 to 72.9522, 19.1808 to 72.9541, 19.1855 to 72.9560
        ),
        "CL-ROAD-06" to listOf(
            19.1865 to 72.9718, 19.1904 to 72.9729, 19.1948 to 72.9736, 19.1989 to 72.9746, 19.2030 to 72.9752
        ),
        // Harbour Line
        "HL-ROAD-01" to listOf(
            18.9675 to 72.8452, 18.9712 to 72.8461, 18.9751 to 72.8473, 18.9790 to 72.8482, 18.9830 to 72.8490
        ),
        "HL-ROAD-02" to listOf(
            19.0125 to 72.8588, 19.0168 to 72.8602, 19.0209 to 72.8614, 19.0251 to 72.8629, 19.0290 to 72.8640
        ),
        "HL-ROAD-03" to listOf(
            19.0462 to 72.8930, 19.0502 to 72.8962, 19.0540 to 72.8998, 19.0581 to 72.9024, 19.0620 to 72.9050
        ),
        "HL-ROAD-04" to listOf(
            19.0660 to 72.9965, 19.0702 to 72.9981, 19.0745 to 73.0004, 19.0786 to 73.0029, 19.0825 to 73.0050
        ),
        "HL-ROAD-05" to listOf(
            18.9850 to 73.1060, 18.9891 to 73.1088, 18.9934 to 73.1121, 18.9974 to 73.1152, 19.0015 to 73.1180
        )
    )

    fun immediatePathFor(road: RoadSegment): List<Pair<Double, Double>> {
        memoryCache[road.roadCode]?.let { return it }
        fallbackWaypoints[road.roadCode]?.let { return it }
        val start = parseCoord(road.startCoord)
        val end = parseCoord(road.endCoord)
        return if (start != null && end != null) listOf(start, end) else emptyList()
    }

    /**
     * Fetches real OSM road-snapped polyline coordinates via OSRM for any roads not yet cached.
     */
    suspend fun resolveRoadPaths(
        context: Context,
        roads: List<RoadSegment>
    ): Map<String, List<Pair<Double, Double>>> = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val resolved = LinkedHashMap<String, List<Pair<Double, Double>>>()

        // First populate from memory / disk cache / fallbacks
        for (road in roads) {
            val code = road.roadCode
            val cached = memoryCache[code] ?: loadFromPrefs(prefs.getString(code, null))
            if (cached != null && cached.size >= 2) {
                memoryCache[code] = cached
                resolved[code] = cached
            } else {
                resolved[code] = immediatePathFor(road)
            }
        }

        // Now snap any uncached roads to actual OpenStreetMap streets via OSRM
        for (road in roads) {
            val code = road.roadCode
            if (prefs.contains(code)) continue
            val start = parseCoord(road.startCoord) ?: continue
            val end = parseCoord(road.endCoord) ?: continue
            val snapped = fetchOsrmRoadPath(start, end)
            if (snapped != null && snapped.size >= 2) {
                memoryCache[code] = snapped
                resolved[code] = snapped
                prefs.edit().putString(code, encodePoints(snapped)).apply()
            }
        }
        resolved
    }

    private fun fetchOsrmRoadPath(
        start: Pair<Double, Double>,
        end: Pair<Double, Double>
    ): List<Pair<Double, Double>>? {
        val urlStr = String.format(
            Locale.US,
            "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
            start.second, start.first, end.second, end.first
        )
        val url = URL(urlStr)
        if (!url.protocol.equals("https", ignoreCase = true) ||
            !url.host.equals("router.project-osrm.org", ignoreCase = true)
        ) {
            return null
        }
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "DigSafeMumbaiApp/1.0 (Android; Municipal GIS)")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val maxBytes = 1_048_576
            val rawBytes = conn.inputStream.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            val body = rawBytes.toString(Charsets.UTF_8)
            val root = JSONObject(body)
            val routes = root.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null
            val coords = routes.getJSONObject(0)
                .optJSONObject("geometry")
                ?.optJSONArray("coordinates") ?: return null
            val pts = ArrayList<Pair<Double, Double>>(coords.length())
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                val lng = c.getDouble(0)
                val lat = c.getDouble(1)
                if (lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0) {
                    pts.add(lat to lng)
                }
            }
            if (pts.size >= 2) pts else null
        } catch (e: Exception) {
            if (com.example.BuildConfig.DEBUG) {
                Log.d(TAG, "OSRM route fallback used: ${e::class.java.simpleName}")
            }
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun encodePoints(points: List<Pair<Double, Double>>): String {
        val arr = JSONArray()
        points.forEach { (lat, lng) ->
            arr.put(JSONArray().put(lat).put(lng))
        }
        return arr.toString()
    }

    private fun loadFromPrefs(raw: String?): List<Pair<Double, Double>>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<Pair<Double, Double>>(arr.length())
            for (i in 0 until arr.length()) {
                val p = arr.getJSONArray(i)
                list.add(p.getDouble(0) to p.getDouble(1))
            }
            if (list.size >= 2) list else null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCoord(raw: String): Pair<Double, Double>? {
        val parts = raw.split(",")
        if (parts.size < 2) return null
        val lat = parts[0].trim().toDoubleOrNull() ?: return null
        val lng = parts[1].trim().toDoubleOrNull() ?: return null
        return lat to lng
    }
}
