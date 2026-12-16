package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeWorkspaceData

/**
 * Homepage: Real OpenStreetMap Mumbai Western Line Pipeline & Roadwork Map.
 * Uses cohesive app colors (White/DeepNavy/InfraBlue/Amber/Teal/Red), non-overlapping floating pills,
 * real cartographic basemap, and tap-to-inspect details sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GisMapScreen(
    data: DigSafeWorkspaceData,
    isGuestMode: Boolean = false,
    onNavigateToPlanning: () -> Unit,
    onNavigateToAlerts: () -> Unit = {},
    onRequestSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isCitizenOrGuest = isGuestMode || data.activeRole == UserRole.CITIZEN

    // Map camera centered on Mumbai Western Line (Bandra W – Juhu – Andheri W – Oshiwara)
    var centerLat by remember { mutableDoubleStateOf(19.1020) }
    var centerLng by remember { mutableDoubleStateOf(72.8380) }
    var zoomLevel by remember { mutableFloatStateOf(13.0f) }

    // Pipeline Layer Toggles (expandable pill for BMC & Utility Companies so map stays clean!)
    var showPipelineTray by remember { mutableStateOf(false) }
    var showWater by remember { mutableStateOf(true) }
    var showPower by remember { mutableStateOf(true) }
    var showGas by remember { mutableStateOf(true) }
    var showFibre by remember { mutableStateOf(false) }
    var showSewer by remember { mutableStateOf(false) }

    // Filter Mode: ALL | ACTIVE | UPCOMING | CONFLICTS
    var filterMode by remember { mutableStateOf("ALL") }
    var selectedRoad by remember { mutableStateOf<RoadSegment?>(null) }

    val conflictRoadIds = remember(data.conflicts) { data.conflicts.map { it.roadId }.toSet() }
    val activeWorkRoadIds = remember(data.proposals, data.roads) {
        data.roads.filter { it.status == "ACTIVE_EXCAVATION" || it.status == "PARTIAL_CLOSURE" }
            .map { it.roadCode }.toSet() +
            data.proposals.filter { it.status in listOf("IN_EXECUTION", "RESTORATION") }
                .map { it.roadId }.toSet()
    }
    val upcomingWorkRoadIds = remember(data.proposals, data.roads) {
        data.roads.filter { it.status == "PLANNED_EXCAVATION" }.map { it.roadCode }.toSet() +
            data.proposals.filter { it.status in listOf("SUBMITTED", "CONFLICT_DETECTED", "IN_COORDINATION", "APPROVED") }
                .map { it.roadId }.toSet()
    }

    val filteredRoads = remember(data.roads, filterMode, conflictRoadIds, activeWorkRoadIds, upcomingWorkRoadIds) {
        data.roads.filter { road ->
            when (filterMode) {
                "ACTIVE" -> road.roadCode in activeWorkRoadIds
                "UPCOMING" -> road.roadCode in upcomingWorkRoadIds
                "CONFLICTS" -> road.roadCode in conflictRoadIds
                else -> true
            }
        }
    }

    val activeAndUpcomingProposals = remember(data.proposals, filterMode) {
        data.proposals.filter { prop ->
            when (filterMode) {
                "ACTIVE" -> prop.status in listOf("IN_EXECUTION", "RESTORATION")
                "UPCOMING" -> prop.status in listOf("SUBMITTED", "CONFLICT_DETECTED", "IN_COORDINATION", "APPROVED")
                "CONFLICTS" -> prop.status == "CONFLICT_DETECTED"
                else -> prop.status != "COMPLETED" && prop.status != "REJECTED"
            }
        }
    }

    fun focusOnRoad(road: RoadSegment) {
        val s = WebMercator.parseCoord(road.startCoord)
        val e = WebMercator.parseCoord(road.endCoord)
        if (s != null && e != null) {
            centerLat = (s.first + e.first) / 2.0
            centerLng = (s.second + e.second) / 2.0
            zoomLevel = 14.0f
        }
        selectedRoad = road
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GovBackground)
            .testTag("gis_map_screen")
    ) {
        // Real OpenStreetMap Viewport with Clean Floating Controls (Zero Overlapping Text!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("gis_interactive_canvas")
        ) {
            WesternLineOsmMap(
                roads = filteredRoads,
                conflictRoadIds = conflictRoadIds,
                activeWorkRoadIds = activeWorkRoadIds,
                upcomingWorkRoadIds = upcomingWorkRoadIds,
                selectedRoadCode = selectedRoad?.roadCode,
                centerLat = centerLat,
                centerLng = centerLng,
                zoomLevel = zoomLevel,
                showPipelines = !isCitizenOrGuest && showPipelineTray,
                showWater = showWater,
                showPower = showPower,
                showGas = showGas,
                showFibre = showFibre,
                showSewer = showSewer,
                onCameraChange = { lat, lng, z ->
                    centerLat = lat
                    centerLng = lng
                    zoomLevel = z
                },
                onRoadTapped = { road -> focusOnRoad(road) }
            )

            // Top Floating Filter Strip (Cohesive White/DeepNavy surfaces, clean shadows, never overlaps map legend)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FloatingMapFilterChip(
                        label = "All (${data.roads.size})",
                        dotColor = DeepNavy,
                        selected = filterMode == "ALL",
                        onClick = { filterMode = "ALL" }
                    )
                    FloatingMapFilterChip(
                        label = "Active",
                        dotColor = MapActiveOrange,
                        selected = filterMode == "ACTIVE",
                        onClick = { filterMode = "ACTIVE" }
                    )
                    FloatingMapFilterChip(
                        label = "Upcoming",
                        dotColor = MapUpcomingBlue,
                        selected = filterMode == "UPCOMING",
                        onClick = { filterMode = "UPCOMING" }
                    )
                    if (conflictRoadIds.isNotEmpty()) {
                        FloatingMapFilterChip(
                            label = "Overlap (${conflictRoadIds.size})",
                            dotColor = MapConflictRed,
                            selected = filterMode == "CONFLICTS",
                            onClick = { filterMode = "CONFLICTS" }
                        )
                    }
                    if (!isCitizenOrGuest) {
                        FloatingMapFilterChip(
                            label = if (showPipelineTray) "Pipes On" else "Pipes",
                            dotColor = TealAccent,
                            selected = showPipelineTray,
                            onClick = { showPipelineTray = !showPipelineTray }
                        )
                    }
                }

                // Expandable Underground Pipeline Toggle Strip (BMC & Utility Companies only)
                AnimatedVisibility(
                    visible = !isCitizenOrGuest && showPipelineTray,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            PipelineDotChip("Water", showWater, UtilityWaterColor) { showWater = !showWater }
                            PipelineDotChip("Power", showPower, UtilityElectricityColor) { showPower = !showPower }
                            PipelineDotChip("Gas", showGas, UtilityGasColor) { showGas = !showGas }
                            PipelineDotChip("Fibre", showFibre, UtilityTelecomColor) { showFibre = !showFibre }
                            PipelineDotChip("Sewer", showSewer, UtilitySewerageColor) { showSewer = !showSewer }
                        }
                    }
                }
            }

            // Right-Side Floating Map Controls (Zoom +, Zoom -, Recenter — matches App White/Navy Theme)
            Surface(
                color = Color.White.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, SlateBorder),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel + 0.7f).coerceAtMost(15.6f) },
                        modifier = Modifier.size(44.dp).testTag("gis_zoom_in")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = DeepNavy)
                    }
                    HorizontalDivider(modifier = Modifier.width(28.dp), color = SlateBorder)
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel - 0.7f).coerceAtLeast(11.6f) },
                        modifier = Modifier.size(44.dp).testTag("gis_zoom_out")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = DeepNavy)
                    }
                    HorizontalDivider(modifier = Modifier.width(28.dp), color = SlateBorder)
                    IconButton(
                        onClick = {
                            centerLat = 19.1020
                            centerLng = 72.8380
                            zoomLevel = 13.0f
                        },
                        modifier = Modifier.size(44.dp).testTag("gis_recenter")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Recenter Western Line", tint = InfraBlue, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Bottom Floating Legend + Attribution Row (Spaced cleanly in a single Row so they NEVER overlap!)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                // Clean Frosted White Legend Pill (Matches Reference Screenshot + App Theme)
                Surface(
                    color = Color.White.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        MapLegendLine(MapActiveOrange, "Active")
                        MapLegendLine(MapUpcomingBlue, "Upcoming")
                        MapLegendLine(MapConflictRed, "Overlap")
                        MapLegendLine(MapClearTeal, "Clear")
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Compact OSM Attribution Pill
                Surface(
                    color = Color.White.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "© OpenStreetMap",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = SlateMuted,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Crisp Elevated Bottom Carousel: Active & Upcoming Western Line Works (Tap -> Zooms & Opens Details!)
        Surface(
            color = Color.White,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)) {
                // Drag indicator pill
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(SlateBorder)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "Western Line Works",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeepNavy
                    )
                    Surface(
                        color = InfraBlueLight,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${activeAndUpcomingProposals.size} active & upcoming",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = InfraBlue,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(activeAndUpcomingProposals, key = { it.id }) { prop ->
                        val roadMatch = data.roads.firstOrNull { it.roadCode == prop.roadId }
                        val isConflict = prop.status == "CONFLICT_DETECTED"
                        val isUpcoming = prop.status !in listOf("IN_EXECUTION", "RESTORATION")
                        val statusColor = when {
                            isConflict -> MapConflictRed
                            isUpcoming -> MapUpcomingBlue
                            else -> MapActiveOrange
                        }
                        val statusBg = when {
                            isConflict -> CriticalRedContainer
                            isUpcoming -> InfraBlueLight
                            else -> WarningAmberContainer
                        }
                        val statusLabel = when {
                            isConflict -> "Overlap"
                            isUpcoming -> "Upcoming"
                            else -> "Active"
                        }

                        Card(
                            onClick = { if (roadMatch != null) focusOnRoad(roadMatch) },
                            colors = CardDefaults.cardColors(containerColor = GovBackground),
                            border = BorderStroke(
                                width = if (selectedRoad?.roadCode == prop.roadId) 1.5.dp else 1.dp,
                                color = if (selectedRoad?.roadCode == prop.roadId) InfraBlue else SlateBorder
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(236.dp)
                                .testTag("map_work_card_${prop.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    UtilityPill(prop.utilityCategory)
                                    Surface(color = statusBg, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = prop.projectName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = DeepNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = prop.roadName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${IndianFormatters.formatIsoToIndianDate(prop.startDate)} • ${prop.durationDays}d",
                                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                                        color = SlateInk
                                    )
                                    Text(
                                        text = "Details →",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InfraBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Crisp "Details to Know More" Bottom Sheet
    selectedRoad?.let { road ->
        val roadProposals = data.proposals.filter { it.roadId == road.roadCode }
        val roadAdvisories = data.trafficAdvisories.filter { it.roadId == road.roadCode && it.status == "PUBLISHED" }
        val hasConflict = road.roadCode in conflictRoadIds

        ModalBottomSheet(
            onDismissRequest = { selectedRoad = null },
            containerColor = Color.White
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = road.ward,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = InfraBlue
                            )
                            Text(
                                text = road.name,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = DeepNavy
                            )
                        }
                        StatusBadge(if (hasConflict) "CONFLICT_DETECTED" else road.status)
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickStatChip("Corridor", "${road.lengthKm} km", Modifier.weight(1f))
                        QuickStatChip("Surface", road.condition.replace("_", " "), Modifier.weight(1.25f))
                        QuickStatChip("Works", "${roadProposals.size}", Modifier.weight(0.75f))
                    }
                }

                if (!isCitizenOrGuest) {
                    item {
                        Text("Underground Pipelines", style = MaterialTheme.typography.labelLarge, color = DeepNavy)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            road.utilities.forEach { UtilityPill(it) }
                        }
                    }
                }

                item {
                    Text(
                        text = if (roadProposals.isEmpty()) "No Active or Upcoming Work" else "Pipeline Works (${roadProposals.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepNavy
                    )
                }

                items(roadProposals) { prop ->
                    Surface(
                        color = GovBackground,
                        border = BorderStroke(1.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                UtilityPill(prop.utilityCategory)
                                StatusBadge(prop.status)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(prop.projectName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = DeepNavy)
                            Text(
                                text = "${prop.agencyName} • ${IndianFormatters.formatIsoToIndianDate(prop.startDate)} → ${IndianFormatters.formatIsoToIndianDate(prop.endDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                            if (!isCitizenOrGuest) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Depth ${prop.depthM}m • Length ${prop.lengthM.toInt()}m • ${prop.technicalSpecs}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealAccent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (roadAdvisories.isNotEmpty()) {
                    item {
                        val adv = roadAdvisories.first()
                        Surface(
                            color = WarningAmberContainer,
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Default.AltRoute, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Official Diversion", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DeepNavy)
                                    Text("${adv.laneClosure} • ${adv.alternativeRoute}", style = MaterialTheme.typography.bodySmall, color = SlateInk)
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    when {
                        isGuestMode -> {
                            Button(
                                onClick = {
                                    selectedRoad = null
                                    onRequestSignIn()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Sign In to Report Issue or Propose Plan")
                            }
                        }
                        data.activeRole == UserRole.CITIZEN -> {
                            Button(
                                onClick = {
                                    selectedRoad = null
                                    onNavigateToAlerts()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Open Updates or Report Issue")
                            }
                        }
                        else -> {
                            Button(
                                onClick = {
                                    selectedRoad = null
                                    onNavigateToPlanning()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("road_drawer_plan_btn")
                            ) {
                                Text(
                                    if (data.activeRole == UserRole.UTILITY_COMPANY) {
                                        "Propose Pipeline Plan Here"
                                    } else {
                                        "Review & Coordinate in BMC Plans"
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
private fun FloatingMapFilterChip(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) DeepNavy else Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, if (selected) DeepNavy else SlateBorder),
        shape = RoundedCornerShape(50),
        shadowElevation = 3.dp,
        modifier = Modifier.heightIn(min = 36.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (selected && dotColor == DeepNavy) Color(0xFF38BDF8) else dotColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) Color.White else DeepNavy
            )
        }
    }
}

@Composable
private fun PipelineDotChip(
    label: String,
    active: Boolean,
    color: Color,
    onToggle: () -> Unit
) {
    Surface(
        onClick = onToggle,
        color = if (active) color.copy(alpha = 0.14f) else GovSurfaceVariant,
        border = BorderStroke(1.dp, if (active) color else SlateBorder),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) color else SlateMuted.copy(alpha = 0.4f))
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) DeepNavy else SlateMuted
            )
        }
    }
}

@Composable
private fun MapLegendLine(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            color = DeepNavy
        )
    }
}

@Composable
private fun QuickStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = GovBackground,
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = DeepNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
