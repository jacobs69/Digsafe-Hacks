package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.RoadGeometryResolver
import com.example.data.RoadSegment
import com.example.ui.theme.*
import kotlin.math.*

/**
 * Exact Web Mercator coordinates helper for real OpenStreetMap slippy tiles.
 */
object WebMercator {
    fun latLngToWorldPx(lat: Double, lng: Double, zoom: Double, tileSizePx: Double): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val n = 2.0.pow(zoom)
        val x = ((lng + 180.0) / 360.0) * n * tileSizePx
        val latRad = Math.toRadians(clampedLat)
        val y = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0) * n * tileSizePx
        return x to y
    }

    fun worldPxDeltaToLatLng(
        centerLat: Double,
        centerLng: Double,
        dxPx: Double,
        dyPx: Double,
        zoom: Double,
        tileSizePx: Double
    ): Pair<Double, Double> {
        val (cx, cy) = latLngToWorldPx(centerLat, centerLng, zoom, tileSizePx)
        val newX = cx - dxPx
        val newY = cy - dyPx
        val n = 2.0.pow(zoom)
        val worldSize = n * tileSizePx
        val newLng = ((newX / worldSize) * 360.0 - 180.0).coerceIn(72.72, 73.18)
        val mercN = PI * (1.0 - 2.0 * (newY / worldSize))
        val newLat = Math.toDegrees(atan(sinh(mercN))).coerceIn(18.88, 19.28)
        return newLat to newLng
    }

    fun parseCoord(raw: String): Pair<Double, Double>? {
        val parts = raw.split(",")
        if (parts.size < 2) return null
        val lat = parts[0].trim().toDoubleOrNull() ?: return null
        val lng = parts[1].trim().toDoubleOrNull() ?: return null
        return lat to lng
    }
}

val MapActiveOrange = Color(0xFFF97316)   // Vivid Orange for Active work
val MapUpcomingPurple = Color(0xFF7C3AED) // Distinct Royal Purple for Upcoming work
val MapClearTeal = Color(0xFF0D9488)      // Clear / Restored / Done
val MapConflictRed = Color(0xFFDC2626)    // Overlap Conflict

/**
 * Interactive real OpenStreetMap slippy-tile basemap for Mumbai corridors
 * with road-snapped curved polylines (via OSRM + multi-point Mumbai street fallbacks)
 * and accurate multi-segment tap hit-testing.
 */
@Composable
fun WesternLineOsmMap(
    roads: List<RoadSegment>,
    conflictRoadIds: Set<String>,
    activeWorkRoadIds: Set<String>,
    upcomingWorkRoadIds: Set<String>,
    selectedRoadCode: String?,
    centerLat: Double,
    centerLng: Double,
    zoomLevel: Float,
    showPipelines: Boolean,
    showWater: Boolean,
    showPower: Boolean,
    showGas: Boolean,
    showFibre: Boolean,
    showSewer: Boolean,
    onCameraChange: (newLat: Double, newLng: Double, newZoom: Float) -> Unit,
    onRoadTapped: (RoadSegment) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val baseTilePx = with(density) { 256.dp.toPx() }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    // Immediately load curved fallback paths, then asynchronously snap to exact OSM streets via OSRM
    var roadPaths by remember(roads) {
        mutableStateOf(roads.associate { it.roadCode to RoadGeometryResolver.immediatePathFor(it) })
    }
    LaunchedEffect(roads) {
        if (roads.isNotEmpty()) {
            roadPaths = RoadGeometryResolver.resolveRoadPaths(context, roads)
        }
    }

    // Keep latest values in State so gesture pointerInput never resets mid-drag
    val latestLat by rememberUpdatedState(centerLat)
    val latestLng by rememberUpdatedState(centerLng)
    val latestZoom by rememberUpdatedState(zoomLevel)
    val latestRoads by rememberUpdatedState(roads)
    val latestPaths by rememberUpdatedState(roadPaths)
    val latestOnCameraChange by rememberUpdatedState(onCameraChange)
    val latestOnRoadTapped by rememberUpdatedState(onRoadTapped)

    val isDark = LocalIsDarkTheme.current
    val tileZ = zoomLevel.roundToInt().coerceIn(10, 16)
    val scaleFactor = 2.0.pow((zoomLevel - tileZ).toDouble()).toFloat()
    val renderedTilePx = (baseTilePx * scaleFactor).coerceAtLeast(128f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0F172A) else Color(0xFFE9ECEF))
            .clipToBounds()
            .onSizeChanged { viewportSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val zoomDelta = if (zoom > 0f) ln(zoom.toDouble()) / ln(2.0) else 0.0
                    val updatedZoom = (latestZoom + zoomDelta.toFloat()).coerceIn(10.5f, 16.0f)
                    val (nextLat, nextLng) = WebMercator.worldPxDeltaToLatLng(
                        centerLat = latestLat,
                        centerLng = latestLng,
                        dxPx = pan.x.toDouble(),
                        dyPx = pan.y.toDouble(),
                        zoom = latestZoom.toDouble(),
                        tileSizePx = baseTilePx.toDouble()
                    )
                    latestOnCameraChange(nextLat, nextLng, updatedZoom)
                }
            }
            .pointerInput(Unit) {
                val hitThresholdPx = with(density) { 34.dp.toPx() }
                detectTapGestures { tap ->
                    if (viewportSize.width == 0 || viewportSize.height == 0) return@detectTapGestures
                    val (centerWorldX, centerWorldY) = WebMercator.latLngToWorldPx(
                        latestLat, latestLng, latestZoom.toDouble(), baseTilePx.toDouble()
                    )
                    val halfW = viewportSize.width / 2.0
                    val halfH = viewportSize.height / 2.0

                    var bestRoad: RoadSegment? = null
                    var bestDist = Double.MAX_VALUE

                    for (road in latestRoads) {
                        val geoPts = latestPaths[road.roadCode] ?: RoadGeometryResolver.immediatePathFor(road)
                        if (geoPts.size < 2) continue
                        val screenPts = geoPts.map { (lat, lng) ->
                            val (wx, wy) = WebMercator.latLngToWorldPx(lat, lng, latestZoom.toDouble(), baseTilePx.toDouble())
                            (wx - centerWorldX + halfW) to (wy - centerWorldY + halfH)
                        }
                        for (i in 0 until screenPts.lastIndex) {
                            val (p1x, p1y) = screenPts[i]
                            val (p2x, p2y) = screenPts[i + 1]
                            val d = pointToSegmentDistPx(tap.x.toDouble(), tap.y.toDouble(), p1x, p1y, p2x, p2y)
                            if (d < bestDist) {
                                bestDist = d
                                bestRoad = road
                            }
                        }
                    }

                    if (bestRoad != null && bestDist <= hitThresholdPx) {
                        latestOnRoadTapped(bestRoad)
                    }
                }
            }
    ) {
        // Layer 1: Live OpenStreetMap Cartographic Tiles
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            val (centerWorldX, centerWorldY) = WebMercator.latLngToWorldPx(
                centerLat, centerLng, tileZ.toDouble(), renderedTilePx.toDouble()
            )
            val halfW = viewportSize.width / 2.0
            val halfH = viewportSize.height / 2.0
            val maxTileIndex = (1 shl tileZ) - 1

            val minTx = floor((centerWorldX - halfW) / renderedTilePx).toInt().coerceIn(0, maxTileIndex)
            val maxTx = floor((centerWorldX + halfW) / renderedTilePx).toInt().coerceIn(0, maxTileIndex)
            val minTy = floor((centerWorldY - halfH) / renderedTilePx).toInt().coerceIn(0, maxTileIndex)
            val maxTy = floor((centerWorldY + halfH) / renderedTilePx).toInt().coerceIn(0, maxTileIndex)

            val tileSizeDp = with(density) { ceil(renderedTilePx.toDouble()).toInt().toDp() }

            for (tx in minTx..maxTx) {
                for (ty in minTy..maxTy) {
                    val leftPx = (tx * renderedTilePx - centerWorldX + halfW).roundToInt()
                    val topPx = (ty * renderedTilePx - centerWorldY + halfH).roundToInt()
                    val tileUrl = "https://tile.openstreetmap.org/$tileZ/$tx/$ty.png"

                    key(tileZ, tx, ty) {
                        val request = remember(tileUrl) {
                            ImageRequest.Builder(context)
                                .data(tileUrl)
                                .addHeader("User-Agent", "DigSafeMumbaiApp/1.0 (Android; Municipal GIS)")
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .crossfade(150)
                                .build()
                        }
                        AsyncImage(
                            model = request,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .offset { IntOffset(leftPx, topPx) }
                                .size(tileSizeDp + 1.dp)
                        )
                    }
                }
            }
        }

        // Subtle dark-mode dim overlay so bright OSM tiles remain comfortable at night
        if (isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0B1320).copy(alpha = 0.42f))
            )
        }

        // Layer 2: Exact Web-Mercator Projected Curved Road Polylines & Underground Pipelines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val halfW = size.width / 2.0
            val halfH = size.height / 2.0
            val (centerWorldX, centerWorldY) = WebMercator.latLngToWorldPx(
                centerLat, centerLng, zoomLevel.toDouble(), baseTilePx.toDouble()
            )

            fun project(lat: Double, lng: Double): Offset {
                val (wx, wy) = WebMercator.latLngToWorldPx(lat, lng, zoomLevel.toDouble(), baseTilePx.toDouble())
                return Offset(
                    x = (wx - centerWorldX + halfW).toFloat(),
                    y = (wy - centerWorldY + halfH).toFloat()
                )
            }

            roads.forEach { road ->
                val geoPts = roadPaths[road.roadCode] ?: RoadGeometryResolver.immediatePathFor(road)
                if (geoPts.size < 2) return@forEach
                val pts = geoPts.map { (lat, lng) -> project(lat, lng) }

                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x, pts[i].y)
                    }
                }

                val isSelected = road.roadCode == selectedRoadCode
                val isConflict = road.roadCode in conflictRoadIds
                val isActive = road.roadCode in activeWorkRoadIds
                val isUpcoming = road.roadCode in upcomingWorkRoadIds

                val lineColor = when {
                    isConflict -> MapConflictRed
                    isActive -> MapActiveOrange
                    isUpcoming -> MapUpcomingPurple
                    else -> MapClearTeal
                }

                val strokeW = if (isSelected) 11.dp.toPx() else 7.5.dp.toPx()
                val casingW = strokeW + 4.dp.toPx()

                // Soft selection glow halo following road curve
                if (isSelected) {
                    drawPath(
                        path = path,
                        color = lineColor.copy(alpha = 0.28f),
                        style = Stroke(
                            width = strokeW + 12.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Crisp white cartographic casing so actual roads stand out cleanly over OSM streets
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.92f),
                    style = Stroke(
                        width = casingW,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Bold primary road-following polyline
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(
                        width = strokeW,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Subtle start/end pins
                val pinR = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx()
                val pStart = pts.first()
                val pEnd = pts.last()
                drawCircle(Color.White, radius = pinR + 1.5.dp.toPx(), center = pStart)
                drawCircle(lineColor, radius = pinR, center = pStart)
                drawCircle(Color.White, radius = pinR + 1.5.dp.toPx(), center = pEnd)
                drawCircle(lineColor, radius = pinR, center = pEnd)

                // Conflict indicator pulse at true polyline midpoint
                if (isConflict) {
                    val mid = pts[pts.size / 2]
                    drawCircle(MapConflictRed.copy(alpha = 0.24f), radius = 15.dp.toPx(), center = mid)
                    drawCircle(Color.White, radius = 6.5.dp.toPx(), center = mid)
                    drawCircle(MapConflictRed, radius = 4.5.dp.toPx(), center = mid)
                }

                // Optional parallel underground pipeline curves following road geometry
                if (showPipelines) {
                    var idx = 1

                    fun drawPipe(enabled: Boolean, key: String, pipeCol: Color) {
                        if (enabled && road.utilities.contains(key)) {
                            val offsetDist = (casingW / 2f) + (idx * 5.dp.toPx())
                            val offsetPts = offsetPolyline(pts, offsetDist)
                            if (offsetPts.size >= 2) {
                                val pipePath = Path().apply {
                                    moveTo(offsetPts.first().x, offsetPts.first().y)
                                    for (i in 1 until offsetPts.size) {
                                        lineTo(offsetPts[i].x, offsetPts[i].y)
                                    }
                                }
                                drawPath(
                                    path = pipePath,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = Stroke(
                                        width = 4.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                                drawPath(
                                    path = pipePath,
                                    color = pipeCol,
                                    style = Stroke(
                                        width = 2.6.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
                                    )
                                )
                            }
                            idx++
                        }
                    }

                    drawPipe(showWater, "WATER", UtilityWaterColor)
                    drawPipe(showPower, "ELECTRICITY", UtilityElectricityColor)
                    drawPipe(showGas, "GAS", UtilityGasColor)
                    drawPipe(showFibre, "TELECOM", UtilityTelecomColor)
                    drawPipe(showSewer, "SEWERAGE", UtilitySewerageColor)
                }
            }
        }
    }
}

private fun offsetPolyline(pts: List<Offset>, distance: Float): List<Offset> {
    if (pts.size < 2) return pts
    return pts.indices.map { i ->
        val prev = pts[(i - 1).coerceAtLeast(0)]
        val next = pts[(i + 1).coerceAtMost(pts.lastIndex)]
        val dx = next.x - prev.x
        val dy = next.y - prev.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        Offset(pts[i].x + nx * distance, pts[i].y + ny * distance)
    }
}

private fun pointToSegmentDistPx(
    px: Double, py: Double,
    x1: Double, y1: Double,
    x2: Double, y2: Double
): Double {
    val dx = x2 - x1
    val dy = y2 - y1
    if (dx == 0.0 && dy == 0.0) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy)).coerceIn(0.0, 1.0)
    val projX = x1 + t * dx
    val projY = y1 + t * dy
    return hypot(px - projX, py - projY)
}
