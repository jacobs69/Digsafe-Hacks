package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeWorkspaceData

@Composable
fun TrafficSimulatorPanel(
    data: DigSafeWorkspaceData,
    onSaveDraftAdvisory: (TrafficImpactResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current

    // Default to a road with an active overlap conflict so Plan A vs B vs C differences show immediately
    val initialRoad = remember(data.roads, data.conflicts) {
        val conflictCode = data.conflicts.firstOrNull()?.roadId
        data.roads.firstOrNull { it.roadCode == conflictCode } ?: data.roads.firstOrNull()
    }

    if (initialRoad == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize().padding(24.dp)
        ) {
            Text(
                text = "No roads loaded for simulation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedRoadCode by remember { mutableStateOf(initialRoad.roadCode) }
    var showRoadPicker by remember { mutableStateOf(false) }
    var selectedScenario by remember { mutableStateOf(TrafficScenarioType.PLAN_A) }
    var closureMode by remember { mutableStateOf(TrafficClosureMode.FULL_CLOSURE) }
    var durationSlider by remember { mutableFloatStateOf(5f) }
    var shiftDaysPlanB by remember { mutableIntStateOf(14) }

    val selectedRoad = remember(data.roads, selectedRoadCode) {
        data.roads.firstOrNull { it.roadCode == selectedRoadCode } ?: initialRoad
    }
    val primaryProposal = remember(data.proposals, selectedRoad) {
        data.proposals.firstOrNull {
            it.roadId == selectedRoad.roadCode && it.status !in listOf("COMPLETED", "REJECTED")
        }
    }

    val scenarios = remember(
        selectedRoad,
        primaryProposal,
        data.roads,
        data.proposals,
        durationSlider,
        closureMode,
        shiftDaysPlanB
    ) {
        TrafficSimulatorEngine.simulateAllScenarios(
            targetRoad = selectedRoad,
            primaryProposal = primaryProposal,
            allRoads = data.roads,
            allProposals = data.proposals,
            durationDays = durationSlider.toInt(),
            closureMode = closureMode,
            shiftDaysPlanB = shiftDaysPlanB
        )
    }

    val activeResult = scenarios[selectedScenario] ?: scenarios.values.first()
    val planA = scenarios[TrafficScenarioType.PLAN_A]!!
    val planB = scenarios[TrafficScenarioType.PLAN_B]!!
    val planC = scenarios[TrafficScenarioType.PLAN_C]!!

    BackHandler(enabled = showRoadPicker) { showRoadPicker = false }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("traffic_simulator_panel")
    ) {
        // 1. Header + Estimated Disclaimer Tag
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Traffic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "WHAT-IF SIMULATOR",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = WarningAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(
                        text = "ESTIMATED ONLY",
                        style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = WarningAmber,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // 2. Road Corridor Selector (in-window expandable — avoids PopupWindow teardown errors)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { showRoadPicker = !showRoadPicker },
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("simulator_road_selector")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedRoad.roadCode} · ${selectedRoad.ward} · ${selectedRoad.category}",
                                style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedRoad.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showRoadPicker) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Choose road",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showRoadPicker,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("simulator_road_picker_list")
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            data.roads.forEach { road ->
                                val hasConf = data.conflicts.any { it.roadId == road.roadCode }
                                val isSel = road.roadCode == selectedRoad.roadCode
                                Surface(
                                    onClick = {
                                        selectedRoadCode = road.roadCode
                                        showRoadPicker = false
                                    },
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("sim_road_opt_${road.roadCode}")
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = road.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${road.roadCode} · ${road.ward}",
                                                style = MonoCodeStyle.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        if (hasConf) {
                                            Surface(
                                                color = MapConflictRed.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(3.dp)
                                            ) {
                                                Text(
                                                    text = "OVERLAP",
                                                    style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = MapConflictRed,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        // 3. Three Scenarios Switcher (Plan A | Plan B | Plan C)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(planA, planB, planC).forEach { sim ->
                    val isSelected = selectedScenario == sim.scenario
                    val col = impactToneColor(sim.impactLevel)
                    Surface(
                        onClick = { selectedScenario = sim.scenario },
                        color = if (isSelected) {
                            if (isDark) Color(0xFF0E2A38) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 66.dp)
                            .testTag("sim_scenario_${sim.scenario.name}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = sim.scenario.shortCode,
                                    style = MonoCodeStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${sim.disruptionScore}",
                                    style = MonoCodeStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = col
                                )
                            }
                            Text(
                                text = sim.scenario.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(col.copy(alpha = if (isSelected) 1f else 0.45f))
                            )
                        }
                    }
                }
            }
        }

        // 4. Standout Map with Simulated Target, Spillover, Alt Route & Overlaps
        item {
            TrafficImpactSimulatorMap(
                result = activeResult,
                allRoads = data.roads
            )
        }

        // 5. Compact What-If Controls (Duration, Closure Mode, Plan B Shift)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                        Text(
                            text = "Closure Duration",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${durationSlider.toInt()} days",
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = durationSlider,
                        onValueChange = { durationSlider = it },
                        valueRange = 1f..30f,
                        steps = 28,
                        modifier = Modifier.testTag("sim_duration_slider")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(5, 10, 15, 21).forEach { preset ->
                            FilterChip(
                                selected = durationSlider.toInt() == preset,
                                onClick = { durationSlider = preset.toFloat() },
                                label = { Text("${preset}d", maxLines = 1) },
                                modifier = Modifier.testTag("sim_preset_${preset}d")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TrafficClosureMode.entries.forEach { mode ->
                            FilterChip(
                                selected = closureMode == mode,
                                onClick = { closureMode = mode },
                                label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.weight(1f).testTag("sim_closure_${mode.name}")
                            )
                        }
                    }

                    if (selectedScenario == TrafficScenarioType.PLAN_B) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "Shift:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            listOf(7, 14, 21, 30).forEach { shift ->
                                FilterChip(
                                    selected = shiftDaysPlanB == shift,
                                    onClick = { shiftDaysPlanB = shift },
                                    label = { Text("+${shift}d", maxLines = 1) },
                                    modifier = Modifier.testTag("sim_shift_${shift}d")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Scenario Summary & 5-Point Impact Breakdown
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, impactToneColor(activeResult.impactLevel).copy(alpha = 0.55f)),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sim_impact_breakdown_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeResult.scenario.shortCode} · ${activeResult.scenario.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${IndianFormatters.formatIsoToIndianDate(activeResult.startDateIso)} → ${IndianFormatters.formatIsoToIndianDate(activeResult.endDateIso)} (${activeResult.durationDays}d · ${activeResult.closureMode.label})",
                                style = MonoCodeStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = impactToneColor(activeResult.impactLevel).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, impactToneColor(activeResult.impactLevel).copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(3.dp)
                        ) {
                            Text(
                                text = "${activeResult.impactLevel} · ${activeResult.disruptionScore}",
                                style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = impactToneColor(activeResult.impactLevel),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = activeResult.summaryNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ImpactDetailRow(
                        icon = Icons.Default.AltRoute,
                        tint = SuccessGreen,
                        label = "Recommended Alt Route",
                        value = activeResult.recommendedAltNote
                    )

                    ImpactDetailRow(
                        icon = Icons.Default.LocalHospital,
                        tint = emergencyToneColor(activeResult.emergencyAccessStatus),
                        label = "Emergency Vehicle Access · ${activeResult.emergencyAccessStatus}",
                        value = activeResult.emergencyAccessNote
                    )

                    ImpactDetailRow(
                        icon = Icons.Default.Layers,
                        tint = if (activeResult.overlappingWorks.isNotEmpty()) MapUpcomingPurple else SuccessGreen,
                        label = "Overlapping Excavations (${activeResult.overlappingWorks.size})",
                        value = if (activeResult.overlappingWorks.isEmpty()) {
                            "No overlapping works detected in this window."
                        } else {
                            activeResult.overlappingWorks.joinToString("\n") {
                                "• ${it.roadId}: ${it.agencyName} (${it.durationDays}d)"
                            }
                        }
                    )

                    if (activeResult.affectedNearbyRoads.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "NEARBY DIVERTED TRAFFIC",
                                style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            activeResult.affectedNearbyRoads.forEach { nearby ->
                                val tone = impactToneColor(nearby.spilloverLevel)
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${nearby.road.name} (${"%.1f".format(nearby.distanceKm)} km)${if (nearby.isRecommendedAlt) " · ALT" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                                    )
                                    Surface(
                                        color = tone.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(3.dp)
                                    ) {
                                        Text(
                                            text = nearby.spilloverLevel,
                                            style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                            color = tone,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onSaveDraftAdvisory(activeResult) },
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sim_save_draft_advisory_btn")
                    ) {
                        Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save ${activeResult.scenario.shortCode} as Draft Advisory")
                    }
                }
            }
        }

        // 7. Side-by-Side Scenario Comparison Table
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sim_comparison_matrix_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "SCENARIO COMPARISON",
                        style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    ComparisonRow("Metric", "Plan A", "Plan B", "Plan C", isHeader = true)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ComparisonRow("Disruption", "${planA.disruptionScore}/100", "${planB.disruptionScore}/100", "${planC.disruptionScore}/100")
                    ComparisonRow("Duration", "${planA.durationDays}d", "${planB.durationDays}d", "${planC.durationDays}d")
                    ComparisonRow("Overlaps", "${planA.overlappingWorks.size}", "${planB.overlappingWorks.size}", "${planC.overlappingWorks.size}")
                    ComparisonRow("Emergency", planA.emergencyAccessStatus.take(5), planB.emergencyAccessStatus.take(5), planC.emergencyAccessStatus.take(5))
                    ComparisonRow("Saved", "0d", "0d", "${planC.daysSavedVsPlanA}d")
                }
            }
        }

        // 8. Clear Disclaimer Strip
        item {
            Text(
                text = "Estimated disruption indicators derived from road class, duration, corridor proximity, and scheduled overlaps — not guaranteed live traffic predictions.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun ImpactDetailRow(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(top = 2.dp).size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ComparisonRow(
    col1: String,
    colA: String,
    colB: String,
    colC: String,
    isHeader: Boolean = false
) {
    val style = MonoCodeStyle.copy(
        fontSize = 10.5.sp,
        fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal
    )
    val col = if (isHeader) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(col1, style = style, color = col, modifier = Modifier.weight(1.3f))
        Text(colA, style = style, color = col, modifier = Modifier.weight(1f))
        Text(colB, style = style, color = col, modifier = Modifier.weight(1f))
        Text(colC, style = style, color = if (isHeader) col else TealAccent, modifier = Modifier.weight(1f))
    }
}

private fun impactToneColor(level: String): Color = when (level.uppercase()) {
    "HIGH" -> MapConflictRed
    "MODERATE" -> MapActiveOrange
    else -> MapClearTeal
}

private fun emergencyToneColor(status: String): Color = when (status.uppercase()) {
    "BLOCKED" -> MapConflictRed
    "RESTRICTED" -> WarningAmber
    else -> SuccessGreen
}
