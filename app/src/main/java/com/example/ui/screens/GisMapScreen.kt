package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeWorkspaceData

enum class MumbaiCorridor(
    val prefix: String?,
    val centerLat: Double,
    val centerLng: Double,
    val defaultZoom: Float
) {
    WESTERN("WL-", 19.0850, 72.8380, 12.6f),
    CENTRAL("CL-", 19.0880, 72.9050, 11.8f),
    HARBOUR("HL-", 19.0260, 72.9480, 11.4f),
    ALL(null, 19.0620, 72.9120, 10.9f)
}

/**
 * Homepage: Real OpenStreetMap Mumbai Pipeline & Roadwork Map (Western, Central & Harbour Lines).
 * Features one-tap corridor switching, quick area jump chips, vivid Active (Orange) vs
 * Upcoming (Purple) line colors, dark-theme support, and responsive sizing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GisMapScreen(
    data: DigSafeWorkspaceData,
    isGuestMode: Boolean = false,
    focusedRoadRequest: RoadSegment? = null,
    onFocusedRoadHandled: () -> Unit = {},
    onNavigateToPlanning: () -> Unit,
    onNavigateToAlerts: () -> Unit = {},
    onRequestSignIn: () -> Unit = {},
    onSubmitCitizenReport: (RoadSegment, CitizenIssueCategory, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onSubmitCitizenRating: ((WorkProposal, String, String, Int, Int, Int, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val isCitizenOrGuest = isGuestMode || data.activeRole == UserRole.CITIZEN

    var selectedCorridor by remember { mutableStateOf(MumbaiCorridor.ALL) }
    var centerLat by remember { mutableDoubleStateOf(MumbaiCorridor.ALL.centerLat) }
    var centerLng by remember { mutableDoubleStateOf(MumbaiCorridor.ALL.centerLng) }
    var zoomLevel by remember { mutableFloatStateOf(MumbaiCorridor.ALL.defaultZoom) }

    var searchQuery by remember { mutableStateOf("") }
    var showLinesMenu by remember { mutableStateOf(false) }

    var showPipelineTray by remember { mutableStateOf(false) }
    var showWater by remember { mutableStateOf(true) }
    var showPower by remember { mutableStateOf(true) }
    var showGas by remember { mutableStateOf(true) }
    var showFibre by remember { mutableStateOf(false) }
    var showSewer by remember { mutableStateOf(false) }

    var filterMode by remember { mutableStateOf("ALL") }
    var selectedRoad by remember { mutableStateOf<RoadSegment?>(null) }
    var photoReportRequest by remember { mutableStateOf<Triple<RoadSegment, CitizenIssueCategory, String>?>(null) }
    var ratingRequest by remember { mutableStateOf<Triple<WorkProposal, String, String>?>(null) }

    fun jumpToCorridor(corridor: MumbaiCorridor) {
        selectedCorridor = corridor
        centerLat = corridor.centerLat
        centerLng = corridor.centerLng
        zoomLevel = corridor.defaultZoom
    }

    fun focusOnRoad(road: RoadSegment, switchCorridor: Boolean = false) {
        if (switchCorridor) {
            selectedCorridor = when {
                road.roadCode.startsWith("CL-") -> MumbaiCorridor.CENTRAL
                road.roadCode.startsWith("HL-") -> MumbaiCorridor.HARBOUR
                road.roadCode.startsWith("WL-") -> MumbaiCorridor.WESTERN
                else -> MumbaiCorridor.ALL
            }
        }
        val start = WebMercator.parseCoord(road.startCoord)
        val end = WebMercator.parseCoord(road.endCoord)
        if (start != null && end != null) {
            centerLat = (start.first + end.first) / 2.0
            centerLng = (start.second + end.second) / 2.0
            zoomLevel = if (road.lengthKm <= 1.2) 14.8f else 14.2f
        }
        selectedRoad = road
    }

    // Handle external "View on Map" jumps from Notifications sheet
    LaunchedEffect(focusedRoadRequest) {
        if (focusedRoadRequest != null) {
            focusOnRoad(focusedRoadRequest, switchCorridor = true)
            onFocusedRoadHandled()
        }
    }

    val corridorRoads = remember(data.roads, selectedCorridor) {
        val prefix = selectedCorridor.prefix
        if (prefix == null) data.roads
        else data.roads.filter { it.roadCode.startsWith(prefix) }
    }

    val corridorRoadCodes = remember(corridorRoads) { corridorRoads.map { it.roadCode }.toSet() }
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

    val filteredRoads = remember(corridorRoads, filterMode, conflictRoadIds, activeWorkRoadIds, upcomingWorkRoadIds) {
        corridorRoads.filter { road ->
            when (filterMode) {
                "ACTIVE" -> road.roadCode in activeWorkRoadIds
                "UPCOMING" -> road.roadCode in upcomingWorkRoadIds
                "CONFLICTS" -> road.roadCode in conflictRoadIds
                "CLEAR" -> road.roadCode !in activeWorkRoadIds && road.roadCode !in upcomingWorkRoadIds && road.roadCode !in conflictRoadIds
                else -> true
            }
        }
    }

    val activeAndUpcomingProposals = remember(data.proposals, corridorRoadCodes, filterMode) {
        data.proposals.filter { prop ->
            val inCorridor = prop.roadId in corridorRoadCodes
            val matchesFilter = when (filterMode) {
                "ACTIVE" -> prop.status in listOf("IN_EXECUTION", "RESTORATION")
                "UPCOMING" -> prop.status in listOf("SUBMITTED", "CONFLICT_DETECTED", "IN_COORDINATION", "APPROVED")
                "CONFLICTS" -> prop.status == "CONFLICT_DETECTED"
                "CLEAR" -> prop.status == "COMPLETED"
                else -> prop.status != "COMPLETED" && prop.status != "REJECTED"
            }
            inCorridor && matchesFilter
        }
    }

    val overlaySurface = if (isDark) DarkSurface.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
    val overlayBorder = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("gis_map_screen")
    ) {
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

            BackHandler(enabled = showLinesMenu) {
                showLinesMenu = false
            }

            // Top Floating Corridor & Status Filter Strips
            // Layer 1 (Pinned Top Bar + Filter Chips — never pushed downward by dropdowns)
            val searchResults = remember(searchQuery, data.roads, data.proposals) {
                val q = searchQuery.trim()
                if (q.isEmpty()) emptyList()
                else data.roads.filter { road ->
                    road.name.contains(q, ignoreCase = true) ||
                        road.ward.contains(q, ignoreCase = true) ||
                        road.roadCode.contains(q, ignoreCase = true) ||
                        road.city.contains(q, ignoreCase = true) ||
                        data.proposals.any { p ->
                            p.roadId == road.roadCode &&
                                (p.projectName.contains(q, ignoreCase = true) ||
                                    p.contractorName.contains(q, ignoreCase = true) ||
                                    p.agencyName.contains(q, ignoreCase = true))
                        }
                }.take(6)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .zIndex(2f)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                // Row 1: Curved Glass Search Bar + Unified "All Lines ▾" Dropdown
                val capsuleBorderBrush = remember(isDark) {
                    if (isDark) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.16f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f),
                                Color(0xFFCBD5E1).copy(alpha = 0.85f)
                            )
                        )
                    }
                }
                val glassBg = if (isDark) Color(0xCC0B1628) else Color(0xF0FFFFFF)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Curved Search Bar
                    Surface(
                        color = glassBg,
                        border = BorderStroke(width = 1.dp, brush = capsuleBorderBrush),
                        shape = RoundedCornerShape(50),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("map_search_container")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search map",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search road or area",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        if (showLinesMenu) showLinesMenu = false
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("map_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("map_search_clear_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(8.dp))
                            }
                        }
                    }

                    // Unified "All Lines ▾" Toggle Pill (in-window menu avoids PopupWindow teardown errors)
                    val currentLineLabel = when (selectedCorridor) {
                        MumbaiCorridor.ALL -> s.corridorAll
                        MumbaiCorridor.WESTERN -> s.corridorWestern
                        MumbaiCorridor.CENTRAL -> s.corridorCentral
                        MumbaiCorridor.HARBOUR -> s.corridorHarbour
                    }
                    Surface(
                        onClick = {
                            if (!showLinesMenu && searchQuery.isNotEmpty()) searchQuery = ""
                            showLinesMenu = !showLinesMenu
                        },
                        color = if (isDark) BentoVolt else DeepNavy,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) BentoVolt else Color(0xFF262630)
                        ),
                        shape = RoundedCornerShape(50),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("corridor_all_lines_dropdown_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = currentLineLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) BentoInk else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = if (showLinesMenu) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                contentDescription = "Select railway line corridor",
                                tint = if (isDark) BentoInk else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Row 2: Status Filters (Active Orange | Upcoming Purple | Overlap Red)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FloatingMapFilterChip(
                        label = "${s.filterAll} (${corridorRoads.size})",
                        dotColor = MaterialTheme.colorScheme.onSurface,
                        selected = filterMode == "ALL",
                        onClick = { filterMode = "ALL" }
                    )
                    FloatingMapFilterChip(
                        label = s.filterActive,
                        dotColor = MapActiveOrange,
                        selected = filterMode == "ACTIVE",
                        onClick = { filterMode = "ACTIVE" }
                    )
                    FloatingMapFilterChip(
                        label = s.filterUpcoming,
                        dotColor = MapUpcomingPurple,
                        selected = filterMode == "UPCOMING",
                        onClick = { filterMode = "UPCOMING" }
                    )
                    val corridorConflicts = corridorRoads.count { it.roadCode in conflictRoadIds }
                    if (corridorConflicts > 0) {
                        FloatingMapFilterChip(
                            label = "${s.filterOverlap} ($corridorConflicts)",
                            dotColor = MapConflictRed,
                            selected = filterMode == "CONFLICTS",
                            onClick = { filterMode = "CONFLICTS" }
                        )
                    }
                    FloatingMapFilterChip(
                        label = s.legendClear,
                        dotColor = MapClearTeal,
                        selected = filterMode == "CLEAR",
                        onClick = { filterMode = "CLEAR" }
                    )
                    if (!isCitizenOrGuest) {
                        FloatingMapFilterChip(
                            label = if (showPipelineTray) s.filterPipesOn else s.filterPipes,
                            dotColor = TealAccent,
                            selected = showPipelineTray,
                            onClick = { showPipelineTray = !showPipelineTray }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !isCitizenOrGuest && showPipelineTray,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = overlaySurface,
                        border = BorderStroke(1.dp, overlayBorder),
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

            // Layer 2: Right-Side Floating Zoom Rail (anchored BottomEnd above © OSM — never overlaps top dropdown or chips)
            Surface(
                color = overlaySurface,
                border = BorderStroke(1.dp, overlayBorder),
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(1f)
                    .padding(end = 10.dp, bottom = 34.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel + 0.7f).coerceAtMost(15.6f) },
                        modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("gis_zoom_in")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = overlayBorder)
                    IconButton(
                        onClick = { zoomLevel = (zoomLevel - 0.7f).coerceAtLeast(10.5f) },
                        modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("gis_zoom_out")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = overlayBorder)
                    IconButton(
                        onClick = { jumpToCorridor(MumbaiCorridor.ALL) },
                        modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("gis_fit_all")
                    ) {
                        Icon(Icons.Default.ZoomOutMap, contentDescription = s.fitAll, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = overlayBorder)
                    IconButton(
                        onClick = { jumpToCorridor(selectedCorridor) },
                        modifier = Modifier.minimumInteractiveComponentSize().size(48.dp).testTag("gis_recenter")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Recenter", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Compact OSM Attribution Badge
            Surface(
                color = overlaySurface,
                border = BorderStroke(1.dp, overlayBorder.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(1f)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "© OSM",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            // Layer 3 (Highest zIndex): Floating "All Lines" Menu — always 100% visible, never clipped or behind zoom buttons
            if (showLinesMenu) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(10f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showLinesMenu = false }
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showLinesMenu,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(12f)
                    .padding(top = 62.dp, end = 10.dp)
            ) {
                val menuOptions = listOf(
                    Triple(s.corridorAll, MumbaiCorridor.ALL, data.roads.size),
                    Triple(s.corridorWestern, MumbaiCorridor.WESTERN, data.roads.count { it.roadCode.startsWith("WL-") }),
                    Triple(s.corridorCentral, MumbaiCorridor.CENTRAL, data.roads.count { it.roadCode.startsWith("CL-") }),
                    Triple(s.corridorHarbour, MumbaiCorridor.HARBOUR, data.roads.count { it.roadCode.startsWith("HL-") })
                )
                Surface(
                    color = if (isDark) DarkSurface else Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .widthIn(min = 200.dp, max = 236.dp)
                        .testTag("corridor_lines_menu")
                ) {
                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        menuOptions.forEach { (label, corridor, count) ->
                            val active = selectedCorridor == corridor
                            Surface(
                                onClick = {
                                    showLinesMenu = false
                                    jumpToCorridor(corridor)
                                },
                                color = if (active) BentoVolt else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("corridor_option_${corridor.name.lowercase()}")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = if (active) Icons.Default.Check else Icons.Default.Train,
                                            contentDescription = null,
                                            tint = if (active) BentoInk else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (active) BentoInk else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Surface(
                                        color = if (active) BentoInk.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) BentoInk else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Layer 3 (Highest zIndex): Floating Search Results Dropdown Card
            androidx.compose.animation.AnimatedVisibility(
                visible = searchQuery.trim().isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .zIndex(12f)
                    .padding(top = 62.dp, start = 10.dp, end = 10.dp)
            ) {
                Surface(
                    color = if (isDark) DarkSurface else Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_search_results")
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (searchResults.isEmpty()) {
                            Text(
                                text = "No matching road or area",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        } else {
                            searchResults.forEach { road ->
                                val dotColor = when {
                                    road.roadCode in conflictRoadIds -> MapConflictRed
                                    road.roadCode in activeWorkRoadIds -> MapActiveOrange
                                    road.roadCode in upcomingWorkRoadIds -> MapUpcomingPurple
                                    else -> MapClearTeal
                                }
                                val lineLabel = when {
                                    road.roadCode.startsWith("CL-") -> "Central"
                                    road.roadCode.startsWith("HL-") -> "Harbour"
                                    else -> "Western"
                                }
                                Surface(
                                    onClick = {
                                        searchQuery = ""
                                        focusOnRoad(road, switchCorridor = true)
                                    },
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("map_search_item_${road.roadCode}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = road.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${road.ward} · $lineLabel · ${road.city}",
                                                style = MonoCodeStyle.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Icon(
                                            Icons.Default.NorthWest,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        // Slim Bottom Works Carousel (Jump row removed to maximize map viewport)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(34.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    val corridorTitle = when (selectedCorridor) {
                        MumbaiCorridor.WESTERN -> s.corridorWestern
                        MumbaiCorridor.CENTRAL -> s.corridorCentral
                        MumbaiCorridor.HARBOUR -> s.corridorHarbour
                        MumbaiCorridor.ALL -> s.corridorAll
                    }
                    Text(
                        text = corridorTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${activeAndUpcomingProposals.size} ${s.activeAndUpcomingLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (activeAndUpcomingProposals.isEmpty()) {
                    Text(
                        text = s.noMatchingAdvisories,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeAndUpcomingProposals, key = { it.id }) { prop ->
                            val roadMatch = data.roads.firstOrNull { it.roadCode == prop.roadId }
                            val isConflict = prop.status == "CONFLICT_DETECTED"
                            val isUpcoming = prop.status !in listOf("IN_EXECUTION", "RESTORATION")
                            val statusColor = when {
                                isConflict -> MapConflictRed
                                isUpcoming -> MapUpcomingPurple
                                else -> MapActiveOrange
                            }
                            val statusBg = statusColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                            val statusLabel = when {
                                isConflict -> s.legendOverlap
                                isUpcoming -> s.legendUpcoming
                                else -> s.legendActive
                            }

                            Surface(
                                onClick = { if (roadMatch != null) focusOnRoad(roadMatch) },
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (selectedRoad?.roadCode == prop.roadId) 1.5.dp else 1.dp,
                                    color = if (selectedRoad?.roadCode == prop.roadId) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .widthIn(min = 212.dp, max = 244.dp)
                                    .testTag("map_work_card_${prop.id}")
                            ) {
                                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(statusColor)
                                    )
                                    Column(modifier = Modifier.padding(11.dp).weight(1f)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            UtilityPill(prop.utilityCategory)
                                            Text(
                                                text = statusLabel.uppercase(),
                                                style = MonoCodeStyle.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = statusColor,
                                                maxLines = 1
                                            )
                                        }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = prop.projectName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = prop.roadName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                            text = "${IndianFormatters.formatIsoToIndianDate(prop.startDate)} · ${prop.durationDays}d",
                                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = s.detailsArrow,
                                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Crisp "Details to Know More" Bottom Sheet (fully dark-mode aware)
    selectedRoad?.let { road ->
        val roadProposals = data.proposals.filter { it.roadId == road.roadCode }
        val roadAdvisories = data.trafficAdvisories.filter { it.roadId == road.roadCode && it.status == "PUBLISHED" }
        val hasConflict = road.roadCode in conflictRoadIds

        ModalBottomSheet(
            onDismissRequest = { selectedRoad = null },
            containerColor = MaterialTheme.colorScheme.surface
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
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "${road.city} • ${road.ward}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = road.name,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusBadge(if (hasConflict) "CONFLICT_DETECTED" else road.status)
                    }
                }

                item {
                    val roadInspection = data.inspections.firstOrNull { it.roadId == road.roadCode }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            QuickStatChip("Corridor", "${road.lengthKm} km", Modifier.weight(1f))
                            QuickStatChip("Surface", road.condition.replace("_", " "), Modifier.weight(1.25f))
                            QuickStatChip("Works", "${roadProposals.size}", Modifier.weight(0.75f))
                        }
                        if (roadInspection != null) {
                            val st = roadInspection.statusEnum
                            val qsColor = when {
                                roadInspection.qualityScore >= 80 -> SuccessGreen
                                roadInspection.qualityScore >= 60 -> WarningAmber
                                roadInspection.qualityScore > 0 -> CriticalRed
                                else -> SlateMuted
                            }
                            Surface(
                                color = qsColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                border = BorderStroke(1.dp, qsColor.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = qsColor, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (roadInspection.qualityScore > 0) "Quality Score ${roadInspection.qualityScore}/100" else "Restoration Pending",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    StatusBadge(st.name)
                                }
                            }
                        }
                    }
                }

                if (!isCitizenOrGuest) {
                    item {
                        Text("Underground Pipelines", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                items(roadProposals) { prop ->
                    val linkedContract = data.contracts.firstOrNull {
                        it.projectId == prop.id || it.roadId == prop.roadId
                    }
                    val linkedContractor = data.contractors.firstOrNull {
                        it.id == prop.contractorId || it.companyName.equals(prop.contractorName, ignoreCase = true)
                    }
                    val overdueDays = remember(prop.endDate, prop.status) {
                        computeOverdueDays(prop.endDate, prop.status)
                    }
                    val isExtended = overdueDays > 0 || (linkedContract?.amendmentCount ?: 0) > 0 ||
                        prop.technicalSpecs.contains("Extended", ignoreCase = true)
                    val isCompleted = prop.status == "COMPLETED"

                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                isExtended && !isCompleted -> MapActiveOrange
                                isCompleted -> MapClearTeal
                                else -> MaterialTheme.colorScheme.outline
                            }
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                UtilityPill(prop.utilityCategory)
                                StatusBadge(prop.status)
                            }

                            Text(
                                text = prop.projectName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (isExtended && !isCompleted) {
                                Surface(
                                    color = MapActiveOrange.copy(alpha = if (isDark) 0.20f else 0.12f),
                                    border = BorderStroke(1.dp, MapActiveOrange.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (overdueDays > 0) "EXTENDED · +${overdueDays}d OVERDUE" else "EXTENDED · AMENDED",
                                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                        color = if (isDark) Color(0xFFFDBA74) else Color(0xFF9A3412),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                RoadDetailRow(
                                    icon = Icons.Default.Business,
                                    label = "Company",
                                    value = prop.agencyName
                                )
                                RoadDetailRow(
                                    icon = Icons.Default.Gavel,
                                    label = "Tender",
                                    value = buildString {
                                        append(linkedContract?.contractorName ?: prop.contractorName.ifBlank { "BMC" })
                                        if (linkedContractor != null) append(" · ${linkedContractor.onTimeRatePct}%")
                                    }
                                )
                                if (linkedContract != null) {
                                    RoadDetailRow(
                                        icon = Icons.Default.Description,
                                        label = "Value",
                                        value = "${linkedContract.tenderRef} · ${IndianFormatters.formatInrCompact(linkedContract.revisedAmountInr)}"
                                    )
                                }
                                RoadDetailRow(
                                    icon = Icons.Default.DateRange,
                                    label = "Window",
                                    value = "${prop.durationDays}d · ${IndianFormatters.formatIsoToIndianDate(prop.startDate)} → ${IndianFormatters.formatIsoToIndianDate(prop.endDate)}"
                                )
                            }

                            // Progress bar (for active / completed projects)
                            if (prop.verifiedProgressPct > 0) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Verified Progress",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${prop.verifiedProgressPct}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isCompleted) MapClearTeal else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (prop.verifiedProgressPct / 100f).coerceIn(0f, 1f) },
                                        color = if (isCompleted) MapClearTeal else MapActiveOrange,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                                    )
                                }
                            }

                            val resolvedTenderMaker = linkedContract?.awardingOrg?.ifBlank { prop.agencyName } ?: prop.agencyName
                            val resolvedCompany = linkedContract?.contractorName?.ifBlank { prop.contractorName }
                                ?: prop.contractorName.ifBlank { prop.agencyName }
                            val propRatings = data.citizenRatings.filter {
                                it.proposalId == prop.id || it.proposalCode == prop.proposalCode
                            }
                            val avgCitizenScore = if (propRatings.isNotEmpty()) {
                                propRatings.map { it.averageOutOfFive }.average()
                            } else 0.0

                            // Citizen-exclusive rating & photo reporting controls (hidden for BMC, Utility, Auditor & Traffic Police)
                            if (isCitizenOrGuest) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (propRatings.isNotEmpty()) {
                                        Surface(
                                            color = ratingToneColor(avgCitizenScore).copy(alpha = if (isDark) 0.18f else 0.12f),
                                            border = BorderStroke(1.dp, ratingToneColor(avgCitizenScore).copy(alpha = 0.45f)),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = WarningAmber,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "Citizen ${"%.1f".format(avgCitizenScore)}/5 · ${propRatings.size}",
                                                    style = MonoCodeStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "No citizen ratings yet",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (isGuestMode) {
                                                selectedRoad = null
                                                onRequestSignIn()
                                            } else {
                                                ratingRequest = Triple(prop, resolvedTenderMaker, resolvedCompany)
                                            }
                                        },
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("map_rate_project_btn_${prop.id}")
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isGuestMode) "Sign In" else "Rate",
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Direct Citizen Photo Reporting Actions
                                if (isExtended && !isCompleted) {
                                    Button(
                                        onClick = {
                                            if (isGuestMode) {
                                                selectedRoad = null
                                                onRequestSignIn()
                                            } else {
                                                photoReportRequest = Triple(
                                                    road,
                                                    CitizenIssueCategory.TIMELINE_EXCEEDED,
                                                    prop.projectName
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MapActiveOrange),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("report_extended_photo_btn_${prop.id}")
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isGuestMode) "Sign In · Report Delay" else "Extended · Photo",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else if (isCompleted) {
                                    Button(
                                        onClick = {
                                            if (isGuestMode) {
                                                selectedRoad = null
                                                onRequestSignIn()
                                            } else {
                                                photoReportRequest = Triple(
                                                    road,
                                                    CitizenIssueCategory.ROAD_DAMAGED,
                                                    prop.projectName
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MapConflictRed),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("report_not_remade_photo_btn_${prop.id}")
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isGuestMode) "Sign In · Report Road" else "Not Remade · Photo",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (roadAdvisories.isNotEmpty()) {
                    item {
                        val adv = roadAdvisories.first()
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Default.AltRoute, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Official Diversion",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "${adv.laneClosure} • ${adv.alternativeRoute}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InfraBlue,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text(s.signInToReport)
                            }
                        }
                        data.activeRole == UserRole.CITIZEN -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val isDone = road.status == "RESTORED" || road.status == "OPEN"
                                        photoReportRequest = Triple(
                                            road,
                                            if (isDone) CitizenIssueCategory.ROAD_DAMAGED else CitizenIssueCategory.TIMELINE_EXCEEDED,
                                            roadProposals.firstOrNull()?.projectName.orEmpty()
                                        )
                                    },
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("road_drawer_photo_report_btn")
                                ) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Photo", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        selectedRoad = null
                                        onNavigateToAlerts()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealAccent,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Updates", maxLines = 1)
                                }
                            }
                        }
                        else -> {
                            Button(
                                onClick = {
                                    selectedRoad = null
                                    onNavigateToPlanning()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = InfraBlue,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("road_drawer_plan_btn")
                            ) {
                                Text(
                                    if (data.activeRole == UserRole.UTILITY_COMPANY) "New Plan" else "Review Plans",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }

    // Citizen Photo Evidence Dialog (Take Photo / Upload Photo -> Submit to Firestore)
    photoReportRequest?.let { (road, initialCategory, projectTitle) ->
        CitizenPhotoReportDialog(
            road = road,
            initialCategory = initialCategory,
            defaultReporterName = data.profile.displayName.ifBlank { "Mumbai Citizen" },
            projectTitleHint = projectTitle,
            onDismiss = { photoReportRequest = null },
            onSubmitReport = { repRoad, cat, desc, name, photoTag, photoBase64 ->
                photoReportRequest = null
                selectedRoad = null
                onSubmitCitizenReport(repRoad, cat, desc, name, photoTag, photoBase64)
                onNavigateToAlerts()
            }
        )
    }

    // Citizen Rating Dialog (rate Project, Tender Maker & Company out of 5)
    ratingRequest?.let { (prop, tenderMaker, company) ->
        CitizenRatingDialog(
            proposal = prop,
            tenderMaker = tenderMaker,
            companyName = company,
            onDismiss = { ratingRequest = null },
            onSubmit = { projectScore, tenderScore, companyScore, comment ->
                ratingRequest = null
                onSubmitCitizenRating?.invoke(prop, tenderMaker, company, projectScore, tenderScore, companyScore, comment)
            }
        )
    }
}

@Composable
private fun RoadDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp).size(15.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun computeOverdueDays(endDateIso: String, status: String): Int {
    if (status == "COMPLETED" || status == "REJECTED" || endDateIso.length < 10) return 0
    return try {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val end = sdf.parse(endDateIso.take(10)) ?: return 0
        val today = sdf.parse(sdf.format(java.util.Date())) ?: return 0
        val diffMs = today.time - end.time
        if (diffMs > 0L) (diffMs / (1000L * 60L * 60L * 24L)).toInt() else 0
    } catch (_: Exception) {
        0
    }
}

@Composable
private fun CorridorChip(
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        onClick = onClick,
        color = when {
            selected && isDark -> Color.White.copy(alpha = 0.22f)
            selected -> MaterialTheme.colorScheme.primary
            else -> Color.Transparent
        },
        border = if (selected && isDark) {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
        } else null,
        shape = RoundedCornerShape(50),
        modifier = modifier
            .heightIn(min = 40.dp)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = when {
                    selected && isDark -> Color.White
                    selected -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    val isDark = LocalIsDarkTheme.current
    Surface(
        onClick = onClick,
        color = if (selected) {
            if (isDark) MaterialTheme.colorScheme.primary else DeepNavy
        } else {
            if (isDark) Color(0xD90B1628) else Color(0xEBFFFFFF)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                if (isDark) MaterialTheme.colorScheme.primary else DeepNavy
            } else {
                if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)
            }
        ),
        shape = RoundedCornerShape(50),
        shadowElevation = 3.dp,
        modifier = Modifier.heightIn(min = 36.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            val effectiveDotColor = if (selected && dotColor == MaterialTheme.colorScheme.onSurface) {
                if (isDark) BentoInk else BentoVolt
            } else dotColor
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(effectiveDotColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) {
                    if (isDark) BentoInk else Color.White
                } else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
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
        color = if (active) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (active) color else MaterialTheme.colorScheme.outlineVariant),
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
                    .background(if (active) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
