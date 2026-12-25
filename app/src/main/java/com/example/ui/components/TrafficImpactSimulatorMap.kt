package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.*
import com.example.ui.theme.*
import kotlin.math.*

/**
 * Interactive OpenStreetMap-based What-if Traffic Impact Simulator Map.
 * Highlights the simulated target road, nearby spillover roads, recommended
 * alternative route, overlapping excavation markers, and emergency access state.
 */
@Composable
fun TrafficImpactSimulatorMap(
    result: TrafficImpactResult,
    allRoads: List<RoadSegment>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val baseTilePx = with(density) { 256.dp.toPx() }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val relevantRoads = remember(result, allRoads) {
        val codes = buildSet {
            add(result.targetRoad.roadCode)
            result.affectedNearbyRoads.forEach { add(it.road.roadCode) }
            result.overlappingWorks.forEach { add(it.roadId) }
        }
        allRoads.filter { it.roadCode in codes }
    }

    var roadPaths by remember(relevantRoads) {
        mutableStateOf(relevantRoads.associate { it.roadCode to RoadGeometryResolver.immediatePathFor(it) })
    }
    LaunchedEffect(relevantRoads) {
        if (relevantRoads.isNotEmpty()) {
            roadPaths = RoadGeometryResolver.resolveRoadPaths(context, relevantRoads)
        }
    }

    val targetMid = remember(result.targetRoad) { TrafficSimulatorEngine.roadMidpoint(result.targetRoad) }
    var centerLat by remember(result.targetRoad.roadCode) { mutableDoubleStateOf(targetMid.first) }
    var centerLng by remember(result.targetRoad.roadCode) { mutableDoubleStateOf(targetMid.second) }
    var zoomLevel by remember(result.targetRoad.roadCode) { mutableFloatStateOf(13.2f) }

    val latestLat by rememberUpdatedState(centerLat)
    val latestLng by rememberUpdatedState(centerLng)
    val latestZoom by rememberUpdatedState(zoomLevel)

    val tileZ = zoomLevel.roundToInt().coerceIn(11, 16)
    val scaleFactor = 2.0.pow((zoomLevel - tileZ).toDouble()).toFloat()
    val renderedTilePx = (baseTilePx * scaleFactor).coerceAtLeast(128f)

    val targetColor = when (result.impactLevel) {
        "HIGH" -> MapConflictRed
        "MODERATE" -> MapActiveOrange
        else -> MapClearTeal
    }
    val emergencyColor = when (result.emergencyAccessStatus) {
        "BLOCKED" -> MapConflictRed
        "RESTRICTED" -> WarningAmber
        else -> SuccessGreen
    }
    val overlapRoadCodes = remember(result.overlappingWorks) {
        result.overlappingWorks.map { it.roadId }.toSet()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (isDark) Color(0xFF0F172A) else Color(0xFFE9ECEF))
            .clipToBounds()
            .onSizeChanged { viewportSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val zoomDelta = if (zoom > 0f) ln(zoom.toDouble()) / ln(2.0) else 0.0
                    zoomLevel = (latestZoom + zoomDelta.toFloat()).coerceIn(11.0f, 15.8f)
                    val (nLat, nLng) = WebMercator.worldPxDeltaToLatLng(
                        centerLat = latestLat,
                        centerLng = latestLng,
                        dxPx = pan.x.toDouble(),
                        dyPx = pan.y.toDouble(),
                        zoom = latestZoom.toDouble(),
                        tileSizePx = baseTilePx.toDouble()
                    )
                    centerLat = nLat
                    centerLng = nLng
                }
            }
            .testTag("traffic_simulator_map")
    ) {
        // Layer 1: OSM Tiles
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
                                .crossfade(120)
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

        if (isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0B1320).copy(alpha = 0.44f))
            )
        }

        // Layer 2: Simulated Road Paths, Spillover, Alternative Route & Overlap Markers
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

            fun drawRoadPath(geoPts: List<Pair<Double, Double>>, color: Color, widthPx: Float, dashed: Boolean = false) {
                if (geoPts.size < 2) return
                val path = Path()
                geoPts.forEachIndexed { idx, (lat, lng) ->
                    val pt = project(lat, lng)
                    if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = widthPx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f) else null
                    )
                )
            }

            // 1. Nearby Spillover Roads (Amber dashed or Orange if high)
            result.affectedNearbyRoads.filter { !it.isRecommendedAlt }.forEach { nearby ->
                val pts = roadPaths[nearby.road.roadCode] ?: RoadGeometryResolver.immediatePathFor(nearby.road)
                val col = when (nearby.spilloverLevel) {
                    "HIGH" -> MapActiveOrange
                    "MODERATE" -> WarningAmber
                    else -> SlateMuted
                }
                drawRoadPath(pts, Color.White.copy(alpha = 0.72f), 11f, dashed = false)
                drawRoadPath(pts, col, 6.5f, dashed = true)
            }

            // 2. Recommended Alternative Route (Vibrant Teal/Green solid highlight)
            result.recommendedAltRoute?.let { altRoad ->
                val pts = roadPaths[altRoad.roadCode] ?: RoadGeometryResolver.immediatePathFor(altRoad)
                drawRoadPath(pts, Color.White.copy(alpha = 0.9f), 14f, dashed = false)
                drawRoadPath(pts, SuccessGreen, 8.5f, dashed = false)
                if (pts.isNotEmpty()) {
                    val mid = project(pts[pts.size / 2].first, pts[pts.size / 2].second)
                    drawCircle(color = Color.White, radius = 9f, center = mid)
                    drawCircle(color = SuccessGreen, radius = 6f, center = mid)
                }
            }

            // 3. Target Simulated Closure Road (Cased, bold, scenario-styled)
            val targetPts = roadPaths[result.targetRoad.roadCode] ?: RoadGeometryResolver.immediatePathFor(result.targetRoad)
            drawRoadPath(targetPts, targetColor.copy(alpha = 0.25f), 28f, dashed = false)
            drawRoadPath(targetPts, Color.White, 17f, dashed = false)
            val targetDashed = result.scenario == TrafficScenarioType.PLAN_B
            drawRoadPath(targetPts, targetColor, 10.5f, dashed = targetDashed)
            if (result.scenario == TrafficScenarioType.PLAN_C) {
                // Inner teal coordination stripe for Plan C joint dig
                drawRoadPath(targetPts, TealAccent, 4f, dashed = true)
            }

            // 4. Emergency Access Ring on Target Midpoint
            if (targetPts.isNotEmpty()) {
                val midPt = project(targetPts[targetPts.size / 2].first, targetPts[targetPts.size / 2].second)
                drawCircle(color = emergencyColor.copy(alpha = 0.28f), radius = 24f, center = midPt)
                drawCircle(color = Color.White, radius = 12f, center = midPt)
                drawCircle(color = emergencyColor, radius = 8.5f, center = midPt)
            }

            // 5. Overlapping Excavation Conflict Dots (Purple/Red)
            allRoads.filter { it.roadCode in overlapRoadCodes }.forEach { overlapRoad ->
                val pts = roadPaths[overlapRoad.roadCode] ?: RoadGeometryResolver.immediatePathFor(overlapRoad)
                if (pts.isNotEmpty()) {
                    val mid = project(pts[pts.size / 2].first, pts[pts.size / 2].second)
                    drawCircle(color = MapUpcomingPurple.copy(alpha = 0.28f), radius = 20f, center = mid)
                    drawCircle(color = Color.White, radius = 10f, center = mid)
                    drawCircle(color = MapUpcomingPurple, radius = 7f, center = mid)
                }
            }
        }

        // Top-left Scenario Badge
        Surface(
            color = if (isDark) DarkSurface.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, targetColor.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(targetColor))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${result.scenario.shortCode.uppercase()} · ${result.disruptionScore}/100",
                    style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Top-right Compact Zoom Controls
        Surface(
            color = if (isDark) DarkSurface.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { zoomLevel = (zoomLevel + 0.6f).coerceAtMost(15.6f) },
                    modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                }
                HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outlineVariant)
                IconButton(
                    onClick = { zoomLevel = (zoomLevel - 0.6f).coerceAtLeast(11.0f) },
                    modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                }
                HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outlineVariant)
                IconButton(
                    onClick = {
                        centerLat = targetMid.first
                        centerLng = targetMid.second
                        zoomLevel = 13.2f
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Recenter on simulated road", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Bottom Compact Legend Bar
        Surface(
            color = if (isDark) DarkSurface.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                SimLegendDot(targetColor, "Target")
                SimLegendDot(WarningAmber, "Spillover")
                SimLegendDot(SuccessGreen, "Alt Route")
                SimLegendDot(MapUpcomingPurple, "Overlap")
            }
        }
    }
}

@Composable
private fun SimLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
