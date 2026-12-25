package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeWorkspaceData

// ============================================================================
// 1. BMC OFFICIAL / SUPER ADMIN — BENTO COMMAND DASHBOARD
// ============================================================================

@Composable
fun BmcCommandDashboard(
    data: DigSafeWorkspaceData,
    onOpenApprovals: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenQc: () -> Unit,
    onOpenRoadOnMap: (RoadSegment) -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingApprovals = remember(data.proposals) {
        data.proposals.filter { it.status in listOf("SUBMITTED", "CONFLICT_DETECTED", "IN_COORDINATION") }
    }
    val approvedCount = remember(data.proposals) {
        data.proposals.count { it.status in listOf("APPROVED", "IN_EXECUTION", "RESTORATION", "CLOSED") }
    }
    val coordPct = if (data.proposals.isNotEmpty()) {
        ((approvedCount.toFloat() / data.proposals.size) * 100f).toInt().coerceIn(0, 100)
    } else 0
    val activeRoads = remember(data.roads) {
        data.roads.count { it.status in listOf("ACTIVE_EXCAVATION", "PARTIAL_CLOSURE", "CLOSED") }
    }
    val openAnomalies = remember(data.financialAlerts) {
        data.financialAlerts.count { it.reviewStatus != "RESOLVED" }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("bmc_command_dashboard")
    ) {
        item {
            BentoRoleHeader(
                title = "BMC Control",
                subtitle = "${data.totalRoads} corridors · $approvedCount approved",
                progressPct = coordPct
            )
        }

        // Electric Volt Hero Spotlight Card
        item {
            BentoVoltHeroCard(
                title = "Approvals Flow",
                subtitle = "${pendingApprovals.size} waiting · ${data.jointPlans.size} joint",
                progressFraction = coordPct / 100f,
                icon = Icons.Default.Approval,
                tag = "bmc_quick_approvals",
                onClick = onOpenApprovals
            )
        }

        // Asymmetric 2-Column Neon Bento Grid
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                BentoBigTile(
                    title = "Overlaps",
                    bigNumber = "${data.conflicts.size}",
                    caption = if (data.conflicts.isEmpty()) "All clear" else "Tap to merge",
                    bg = BentoPink,
                    icon = Icons.Default.WarningAmber,
                    tag = "bmc_quick_overlaps",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onOpenApprovals
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BentoCompactTile(
                        title = "Pipe Map",
                        bigNumber = "$activeRoads",
                        caption = "Active digs",
                        bg = BentoSky,
                        icon = Icons.Default.Map,
                        tag = "bmc_quick_map",
                        onClick = onOpenMap
                    )
                    BentoCompactTile(
                        title = "Field QC",
                        bigNumber = "$openAnomalies",
                        caption = "Open flags",
                        bg = BentoGreen,
                        icon = Icons.Default.FactCheck,
                        tag = "bmc_quick_qc",
                        onClick = onOpenQc
                    )
                }
            }
        }

        // Crisp White Pill Action Row
        item {
            BentoWhitePillRow(
                label = "Budget  ·  ${IndianFormatters.formatInrCompact(data.totalSanctionedInr)}",
                tag = "bmc_budget_pill",
                onClick = onOpenQc
            )
        }

        item {
            BentoSectionHeader("Overlap Queue", "${data.conflicts.size}", onOpenApprovals)
        }

        if (data.conflicts.isEmpty()) {
            item { BentoEmptyRow("No road overlaps right now.") }
        } else {
            items(data.conflicts.take(4), key = { it.conflictId }) { conflict ->
                val road = data.roads.firstOrNull { it.roadCode == conflict.roadId }
                BentoListCard(
                    title = conflict.roadName,
                    subtitle = "${conflict.agencies.joinToString(" + ")} · ${conflict.dateWindow}",
                    badge = "${conflict.proposalCodes.size} DIGS",
                    accent = BentoPink,
                    onClick = { if (road != null) onOpenRoadOnMap(road) else onOpenApprovals() }
                )
            }
        }
    }
}

// ============================================================================
// 2. UTILITY COMPANY — BENTO OPERATIONS DASHBOARD
// ============================================================================

@Composable
fun UtilityOpsDashboard(
    data: DigSafeWorkspaceData,
    onOpenProposals: () -> Unit,
    onOpenPipeMap: () -> Unit,
    onOpenHandover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeWorks = remember(data.proposals) {
        data.proposals.filter { it.status in listOf("IN_EXECUTION", "RESTORATION", "APPROVED") }
    }
    val conflictWorks = remember(data.proposals) {
        data.proposals.filter { it.status == "CONFLICT_DETECTED" }
    }
    val pendingDocs = remember(data.proposals) {
        data.proposals.count { !it.technicalSpecs.contains("5/5") && it.status in listOf("SUBMITTED", "CONFLICT_DETECTED") }
    }
    val pendingInspections = remember(data.inspections) {
        data.inspections.count {
            it.statusEnum == RestorationStatus.PENDING_INSPECTION || it.statusEnum == RestorationStatus.REWORK_REQUIRED
        }
    }
    val avgProgress = if (activeWorks.isNotEmpty()) {
        activeWorks.map { it.verifiedProgressPct }.average().toInt().coerceIn(0, 100)
    } else 0

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("utility_ops_dashboard")
    ) {
        item {
            BentoRoleHeader(
                title = "Utility Ops",
                subtitle = data.profile.organisation.ifBlank { "Utility Operator" },
                progressPct = avgProgress
            )
        }

        item {
            BentoVoltHeroCard(
                title = "New Plan Flow",
                subtitle = if (pendingDocs > 0) "$pendingDocs need 5/5 docs" else "All docs ready",
                progressFraction = if (data.proposals.isNotEmpty()) {
                    ((data.proposals.size - pendingDocs).toFloat() / data.proposals.size).coerceIn(0.15f, 1f)
                } else 0.25f,
                icon = Icons.Default.AddTask,
                tag = "utility_quick_proposals",
                onClick = onOpenProposals
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                BentoBigTile(
                    title = "Proposals",
                    bigNumber = "${data.proposals.size}",
                    caption = "${activeWorks.size} approved",
                    bg = BentoSky,
                    icon = Icons.Default.Description,
                    tag = "utility_quick_plans",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onOpenProposals
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BentoCompactTile(
                        title = "Conflicts",
                        bigNumber = "${conflictWorks.size}",
                        caption = "Check dates",
                        bg = BentoPink,
                        icon = Icons.Default.WarningAmber,
                        tag = "utility_quick_conflicts",
                        onClick = onOpenProposals
                    )
                    BentoCompactTile(
                        title = "Pipe Map",
                        bigNumber = "${data.totalRoads}",
                        caption = "Corridors",
                        bg = BentoGreen,
                        icon = Icons.Default.Layers,
                        tag = "utility_quick_map",
                        onClick = onOpenPipeMap
                    )
                }
            }
        }

        item {
            BentoWhitePillRow(
                label = "Handover QC ($pendingInspections)",
                tag = "utility_quick_handover",
                onClick = onOpenHandover
            )
        }

        item {
            BentoSectionHeader("Active Sites", "${activeWorks.size}", onOpenHandover)
        }

        if (activeWorks.isEmpty()) {
            item { BentoEmptyRow("No active sites yet.") }
        } else {
            items(activeWorks.take(4), key = { it.id }) { prop ->
                val gap = prop.reportedProgressPct - prop.verifiedProgressPct
                val accent = if (gap >= 15) BentoPink else BentoGreen
                Surface(
                    onClick = onOpenHandover,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    prop.projectName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    prop.roadName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                "${prop.verifiedProgressPct}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (LocalIsDarkTheme.current) accent else BentoInk
                            )
                        }
                        BentoTrackBar(
                            fraction = (prop.verifiedProgressPct / 100f).coerceIn(0f, 1f),
                            fill = accent
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. AUDITOR — BENTO ASSURANCE DASHBOARD
// ============================================================================

@Composable
fun AuditorDashboard(
    data: DigSafeWorkspaceData,
    onOpenAlerts: () -> Unit,
    onOpenContracts: () -> Unit,
    onOpenLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val openAlerts = remember(data.financialAlerts) {
        data.financialAlerts.filter { it.reviewStatus != "RESOLVED" }
    }
    val highRiskCount = remember(openAlerts) {
        openAlerts.count { it.severity == "HIGH" }
    }
    val totalRevised = remember(data.contracts) { data.contracts.sumOf { it.revisedAmountInr } }
    val totalBilled = remember(data.contracts) { data.contracts.sumOf { it.billedAmountInr } }
    val billedPct = if (totalRevised > 0) ((totalBilled / totalRevised) * 100.0).toInt().coerceIn(0, 100) else 0

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("auditor_dashboard")
    ) {
        item {
            BentoRoleHeader(
                title = "Audit Hub",
                subtitle = "${data.contracts.size} contracts · ${data.auditLogs.size} logs",
                progressPct = billedPct
            )
        }

        item {
            BentoVoltHeroCard(
                title = "Billed vs Budget",
                subtitle = "${IndianFormatters.formatInrCompact(totalBilled)} of ${IndianFormatters.formatInrCompact(totalRevised)}",
                progressFraction = billedPct / 100f,
                icon = Icons.Default.AccountBalanceWallet,
                tag = "auditor_quick_contracts",
                onClick = onOpenContracts
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                BentoBigTile(
                    title = "Open Flags",
                    bigNumber = "${openAlerts.size}",
                    caption = "$highRiskCount high risk",
                    bg = BentoPink,
                    icon = Icons.Default.ReportProblem,
                    tag = "auditor_quick_alerts",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onOpenAlerts
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BentoCompactTile(
                        title = "Contracts",
                        bigNumber = "${data.contracts.size}",
                        caption = "Active",
                        bg = BentoSky,
                        icon = Icons.Default.ReceiptLong,
                        tag = "auditor_tile_contracts",
                        onClick = onOpenContracts
                    )
                    BentoCompactTile(
                        title = "Audit Logs",
                        bigNumber = "${data.auditLogs.size}",
                        caption = "Immutable",
                        bg = BentoGreen,
                        icon = Icons.Default.HistoryEdu,
                        tag = "auditor_quick_logs",
                        onClick = onOpenLogs
                    )
                }
            }
        }

        item {
            BentoWhitePillRow(
                label = "Review Flags (${openAlerts.size})",
                tag = "auditor_review_pill",
                onClick = onOpenAlerts
            )
        }

        item {
            BentoSectionHeader("Flagged Items", "${openAlerts.size}", onOpenAlerts)
        }

        if (openAlerts.isEmpty()) {
            item { BentoEmptyRow("All contracts look clean.") }
        } else {
            items(openAlerts.take(4), key = { it.id }) { alert ->
                BentoListCard(
                    title = alert.flaggedMetric,
                    subtitle = "${alert.contractorName} · ${alert.contractCode}",
                    badge = alert.severity,
                    accent = if (alert.severity == "HIGH") BentoPink else BentoVolt,
                    onClick = onOpenAlerts
                )
            }
        }
    }
}

// ============================================================================
// 4. TRAFFIC POLICE — BENTO COMMAND DASHBOARD
// ============================================================================

@Composable
fun TrafficCommandDashboard(
    data: DigSafeWorkspaceData,
    onOpenSimulator: () -> Unit,
    onOpenAdvisories: () -> Unit,
    onOpenMap: () -> Unit,
    onPublishAdvisory: (TrafficAdvisory) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeClosures = remember(data.roads) {
        data.roads.filter { it.status in listOf("ACTIVE_EXCAVATION", "PARTIAL_CLOSURE", "CLOSED") }
    }
    val draftAdvisories = remember(data.trafficAdvisories) {
        data.trafficAdvisories.filter { it.status == "DRAFT" }
    }
    val liveAdvisories = remember(data.trafficAdvisories) {
        data.trafficAdvisories.filter { it.status == "PUBLISHED" }
    }
    val coveredPct = if (activeClosures.isNotEmpty()) {
        ((liveAdvisories.size.toFloat() / activeClosures.size) * 100f).toInt().coerceIn(0, 100)
    } else 100

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("traffic_command_dashboard")
    ) {
        item {
            BentoRoleHeader(
                title = "Traffic Ops",
                subtitle = "${activeClosures.size} closures · ${liveAdvisories.size} live",
                progressPct = coveredPct
            )
        }

        item {
            BentoVoltHeroCard(
                title = "Impact Simulator",
                subtitle = "Compare Plan A · B · C routes",
                progressFraction = coveredPct / 100f,
                icon = Icons.Default.Traffic,
                tag = "traffic_quick_simulator",
                onClick = onOpenSimulator
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)
            ) {
                BentoBigTile(
                    title = "Closures",
                    bigNumber = "${activeClosures.size}",
                    caption = "Active roads",
                    bg = BentoPink,
                    icon = Icons.Default.Block,
                    tag = "traffic_quick_map",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onOpenMap
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BentoCompactTile(
                        title = "Drafts",
                        bigNumber = "${draftAdvisories.size}",
                        caption = "To publish",
                        bg = BentoSky,
                        icon = Icons.Default.AltRoute,
                        tag = "traffic_quick_drafts",
                        onClick = onOpenAdvisories
                    )
                    BentoCompactTile(
                        title = "Live Alerts",
                        bigNumber = "${liveAdvisories.size}",
                        caption = "Published",
                        bg = BentoGreen,
                        icon = Icons.Default.Campaign,
                        tag = "traffic_quick_live",
                        onClick = onOpenAdvisories
                    )
                }
            }
        }

        item {
            BentoWhitePillRow(
                label = "Advisories (${data.trafficAdvisories.size})",
                tag = "traffic_quick_advisories",
                onClick = onOpenAdvisories
            )
        }

        if (draftAdvisories.isNotEmpty()) {
            item {
                BentoSectionHeader("Ready to Publish", "${draftAdvisories.size}", onOpenAdvisories)
            }
            items(draftAdvisories, key = { it.id }) { adv ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BentoVolt.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(adv.roadName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            BentoPillTag(adv.trafficImpact, BentoPink)
                        }
                        Text(
                            "Alt: ${adv.alternativeRoute}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                        Button(
                            onClick = { onPublishAdvisory(adv) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BentoWhite,
                                contentColor = BentoInk
                            ),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Publish Live", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        } else {
            item {
                BentoSectionHeader("Active Closures", "${activeClosures.size}", onOpenSimulator)
            }
            items(activeClosures.take(4), key = { it.id }) { road ->
                val hasOverlap = data.conflicts.any { it.roadId == road.roadCode }
                BentoListCard(
                    title = road.name,
                    subtitle = "${road.ward} · ${road.roadCode}",
                    badge = if (hasOverlap) "OVERLAP" else "ACTIVE",
                    accent = if (hasOverlap) BentoPink else BentoGreen,
                    onClick = onOpenSimulator
                )
            }
        }
    }
}

// ============================================================================
// EDITORIAL NEON BENTO PRIMITIVES (Reference-inspired, ultra-scannable)
// ============================================================================

@Composable
private fun BentoRoleHeader(title: String, subtitle: String, progressPct: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$progressPct%",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        BentoTrackBar(
            fraction = progressPct / 100f,
            fill = if (LocalIsDarkTheme.current) BentoWhite else BentoInk,
            height = 7
        )
    }
}

@Composable
private fun BentoVoltHeroCard(
    title: String,
    subtitle: String,
    progressFraction: Float,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = BentoVolt,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = BentoInk
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = BentoInk.copy(alpha = 0.72f)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(BentoInk.copy(alpha = 0.10f))
                ) {
                    Icon(icon, contentDescription = null, tint = BentoInk, modifier = Modifier.size(20.dp))
                }
            }
            // Reference-style pill track with node dots inside
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(BentoWhite)
                    .padding(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0.18f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(BentoInk)
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                ) {
                    repeat(4) { idx ->
                        val active = (idx + 1) / 4f <= progressFraction.coerceIn(0.18f, 1f) + 0.05f
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (active) BentoVolt else BentoInk.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoBigTile(
    title: String,
    bigNumber: String,
    caption: String,
    bg: Color,
    icon: ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.heightIn(min = 176.dp).testTag(tag)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = BentoInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(icon, contentDescription = null, tint = BentoInk.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
            }
            Text(
                text = bigNumber,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 46.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold),
                color = BentoInk,
                maxLines = 1
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelMedium,
                    color = BentoInk.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BentoInk, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun BentoCompactTile(
    title: String,
    bigNumber: String,
    caption: String,
    bg: Color,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 82.dp).testTag(tag)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = BentoInk,
                    maxLines = 1
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = DmSansFamily),
                    color = BentoInk.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
            Text(
                text = bigNumber,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                color = BentoInk
            )
        }
    }
}

@Composable
private fun BentoWhitePillRow(label: String, tag: String, onClick: () -> Unit) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        onClick = onClick,
        color = if (isDark) BentoWhite else BentoInk,
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag(tag)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) BentoInk else BentoWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (isDark) BentoInk else BentoWhite,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun BentoSectionHeader(title: String, count: String, onSeeAll: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
    ) {
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "View all →",
            style = MaterialTheme.typography.labelMedium,
            color = if (LocalIsDarkTheme.current) BentoVolt else InfraBlue,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun BentoListCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BentoPillTag(badge, accent)
        }
    }
}

@Composable
private fun BentoPillTag(text: String, bg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = BentoInk,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun BentoTrackBar(fraction: Float, fill: Color, height: Int = 6) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(fill)
        )
    }
}

@Composable
private fun BentoEmptyRow(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
