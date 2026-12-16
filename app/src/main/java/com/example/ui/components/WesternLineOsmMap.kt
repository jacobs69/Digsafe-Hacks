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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
        val newLng = ((newX / worldSize) * 360.0 - 180.0).coerceIn(72.72, 72.98)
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

val MapActiveOrange = Color(0xFFEA580C)
val MapUpcomingBlue = Color(0xFF2563EB)
val MapClearTeal = Color(0xFF0D9488)
val MapConflictRed = Color(0xFFDC2626)

/**
 * Interactive real OpenStreetMap slippy-tile basemap for Mumbai Western Line
 * with exact GPS-projected roadwork & underground pipeline polylines.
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

    // Keep latest camera values in State so gesture pointerInput never resets mid-drag
    val latestLat by rememberUpdatedState(centerLat)
    val latestLng by rememberUpdatedState(centerLng)
    val latestZoom by rememberUpdatedState(zoomLevel)
    val latestRoads by rememberUpdatedState(roads)
    val latestOnCameraChange by rememberUpdatedState(onCameraChange)
    val latestOnRoadTapped by rememberUpdatedState(onRoadTapped)

    val tileZ = zoomLevel.roundToInt().coerceIn(11, 16)
    val scaleFactor = 2.0.pow((zoomLevel - tileZ).toDouble()).toFloat()
    val renderedTilePx = (baseTilePx * scaleFactor).coerceAtLeast(128f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE9ECEF))
            .clipToBounds()
            .onSizeChanged { viewportSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val zoomDelta = if (zoom > 0f) ln(zoom.toDouble()) / ln(2.0) else 0.0
                    val updatedZoom = (latestZoom + zoomDelta.toFloat()).coerceIn(11.6f, 15.6f)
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
                        val s = WebMercator.parseCoord(road.startCoord) ?: continue
                        val e = WebMercator.parseCoord(road.endCoord) ?: continue
                        val (sx, sy) = WebMercator.latLngToWorldPx(s.first, s.second, latestZoom.toDouble(), baseTilePx.toDouble())
                        val (ex, ey) = WebMercator.latLngToWorldPx(e.first, e.second, latestZoom.toDouble(), baseTilePx.toDouble())
                        val p1x = sx - centerWorldX + halfW
                        val p1y = sy - centerWorldY + halfH
                        val p2x = ex - centerWorldX + halfW
                        val p2y = ey - centerWorldY + halfH
                        val d = pointToSegmentDistPx(tap.x.toDouble(), tap.y.toDouble(), p1x, p1y, p2x, p2y)
                        if (d < bestDist) {
                            bestDist = d
                            bestRoad = road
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
                                .size(tileSizeDp + 1.dp) // +1dp eliminates subpixel seams between tiles
                        )
                    }
                }
            }
        }

        // Layer 2: Exact Web-Mercator Projected Roadwork & Underground Pipeline Vector Overlay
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
                val s = WebMercator.parseCoord(road.startCoord) ?: return@forEach
                val e = WebMercator.parseCoord(road.endCoord) ?: return@forEach
                val p1 = project(s.first, s.second)
                val p2 = project(e.first, e.second)

                val isSelected = road.roadCode == selectedRoadCode
                val isConflict = road.roadCode in conflictRoadIds
                val isActive = road.roadCode in activeWorkRoadIds
                val isUpcoming = road.roadCode in upcomingWorkRoadIds

                val lineColor = when {
                    isConflict -> MapConflictRed
                    isActive -> MapActiveOrange
                    isUpcoming -> MapUpcomingBlue
                    else -> MapClearTeal
                }

                val strokeW = if (isSelected) 11.dp.toPx() else 7.5.dp.toPx()
                val casingW = strokeW + 4.dp.toPx()

                // Soft selection glow halo
                if (isSelected) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.28f),
                        start = p1,
                        end = p2,
                        strokeWidth = strokeW + 12.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Crisp white cartographic casing so roadwork lines stand out cleanly over OSM streets
                drawLine(
                    color = Color.White.copy(alpha = 0.92f),
                    start = p1,
                    end = p2,
                    strokeWidth = casingW,
                    cap = StrokeCap.Round
                )

                // Bold primary corridor work line
                drawLine(
                    color = lineColor,
                    start = p1,
                    end = p2,
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // Subtle endpoint pins
                val pinR = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx()
                drawCircle(Color.White, radius = pinR + 1.5.dp.toPx(), center = p1)
                drawCircle(lineColor, radius = pinR, center = p1)
                drawCircle(Color.White, radius = pinR + 1.5.dp.toPx(), center = p2)
                drawCircle(lineColor, radius = pinR, center = p2)

                // Conflict indicator pulse at road midpoint
                if (isConflict) {
                    val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                    drawCircle(MapConflictRed.copy(alpha = 0.24f), radius = 15.dp.toPx(), center = mid)
                    drawCircle(Color.White, radius = 6.5.dp.toPx(), center = mid)
                    drawCircle(MapConflictRed, radius = 4.5.dp.toPx(), center = mid)
                }

                // Optional parallel underground pipeline lines (offset cleanly perpendicular to road)
                if (showPipelines) {
                    val dx = p2.x - p1.x
                    val dy = p2.y - p1.y
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val nx = -dy / len
                    val ny = dx / len
                    var idx = 1

                    fun drawPipe(enabled: Boolean, key: String, pipeCol: Color) {
                        if (enabled && road.utilities.contains(key)) {
                            val offsetDist = (casingW / 2f) + (idx * 5.dp.toPx())
                            val o1 = Offset(p1.x + nx * offsetDist, p1.y + ny * offsetDist)
                            val o2 = Offset(p2.x + nx * offsetDist, p2.y + ny * offsetDist)
                            drawLine(
                                color = Color.White.copy(alpha = 0.85f),
                                start = o1,
                                end = o2,
                                strokeWidth = 4.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = pipeCol,
                                start = o1,
                                end = o2,
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
                            )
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
