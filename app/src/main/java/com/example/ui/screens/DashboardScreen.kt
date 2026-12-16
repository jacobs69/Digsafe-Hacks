package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.viewmodel.DigSafeWorkspaceData
import com.example.data.IndianFormatters
import com.example.data.UserRole
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    data: DigSafeWorkspaceData,
    onNavigateTab: (String) -> Unit,
    onOpenRoleSwitcher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deptCounts = data.proposals.groupingBy { it.utilityCategory }.eachCount()
    val isCitizen = data.activeRole == UserRole.CITIZEN

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen")
    ) {
        // 1. Demo Mode + Role Switcher Banner
        item {
            DemoDataNoticeBar(
                activeRole = data.activeRole,
                onSwitchRoleClick = onOpenRoleSwitcher
            )
        }

        // 2. Command Centre Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_city_command_hero_1797336895772),
                    contentDescription = "City Infrastructure Command Centre",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(DeepNavy.copy(alpha = 0.92f), DeepNavy.copy(alpha = 0.45f))
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "CITY INFRASTRUCTURE COMMAND CENTRE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF93C5FD)
                        )
                        StatusBadge("MUMBAI • LIVE DEMO")
                    }
                    Column {
                        Text(
                            text = "One Road. One Plan. One Excavation.",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (isCitizen) {
                                "Public transparency view active — confidential contract & underground utility layers hidden."
                            } else {
                                "Coordinating ${data.totalRoads} road corridors • ${data.conflicts.size} overlaps detected • ${IndianFormatters.formatInrCompact(data.totalSanctionedInr)} monitored"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // 3. Citizen role notice or Hackathon Live Demo Scenarios
        if (isCitizen) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TealContainer),
                    border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Citizen Public Portal Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavy
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "View active road closures, official traffic diversions, and submit road restoration issues.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateInk
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onNavigateTab("public") },
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            modifier = Modifier.testTag("citizen_open_portal_btn")
                        ) {
                            Text("Open Public Roadwork Portal")
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, InfraBlue.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = InfraBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Live Hackathon Demonstration Scenarios",
                                style = MaterialTheme.typography.titleSmall,
                                color = InfraBlue
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = { onNavigateTab("planning") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_scenario_conflict_btn")
                            ) {
                                Text("1. ROAD-MH-001\n4-Agency Plan", style = MaterialTheme.typography.labelMedium)
                            }
                            FilledTonalButton(
                                onClick = { onNavigateTab("contracts") },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = WarningAmberContainer,
                                    contentColor = Color(0xFF78350F)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_scenario_anomaly_btn")
                            ) {
                                Text("2. ANOM-001\n80% vs 52% Gap", style = MaterialTheme.typography.labelMedium)
                            }
                            FilledTonalButton(
                                onClick = { onNavigateTab("execution") },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = TealContainer,
                                    contentColor = Color(0xFF064E3B)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("demo_scenario_restore_btn")
                            ) {
                                Text("3. Restoration\n& AI Vision", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 4. All 10 Municipal KPI Cards (2-column grid, every KPI navigates to filtered module!)
        item {
            SectionHeader(
                title = "City-Wide Infrastructure KPIs",
                subtitle = "Tap any indicator to drill into the live module"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        label = "Registered Roads",
                        value = data.totalRoads.toString(),
                        icon = Icons.Default.Map,
                        accentColor = InfraBlue,
                        tag = "kpi_roads",
                        onClick = { onNavigateTab("map") },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Active Excavations",
                        value = data.activeExcavations.toString(),
                        icon = Icons.Default.Construction,
                        accentColor = WarningAmber,
                        tag = "kpi_active",
                        onClick = { onNavigateTab("execution") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        label = "Upcoming Projects",
                        value = data.upcomingExcavations.toString(),
                        icon = Icons.Default.EventNote,
                        accentColor = InfraBlue,
                        tag = "kpi_upcoming",
                        onClick = { onNavigateTab("planning") },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Conflicts Needing Sync",
                        value = data.needingCoordination.toString(),
                        icon = Icons.Default.WarningAmber,
                        accentColor = CriticalRed,
                        tag = "kpi_conflicts",
                        onClick = { onNavigateTab("planning") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        label = "Awaiting Approval",
                        value = data.awaitingApproval.toString(),
                        icon = Icons.Default.PendingActions,
                        accentColor = WarningAmber,
                        tag = "kpi_approval",
                        onClick = { onNavigateTab("planning") },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Ongoing Restoration",
                        value = data.ongoingRestoration.toString(),
                        icon = Icons.Default.Engineering,
                        accentColor = TealAccent,
                        tag = "kpi_restoration",
                        onClick = { onNavigateTab("execution") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiMetricCard(
                        label = "Delayed / Flagged",
                        value = data.delayedProjects.toString(),
                        icon = Icons.Default.ReportProblem,
                        accentColor = CriticalRed,
                        tag = "kpi_delayed",
                        onClick = { onNavigateTab("contracts") },
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        label = "Repeat Dig Hotspots",
                        value = data.repeatHotspots.toString(),
                        icon = Icons.Default.Layers,
                        accentColor = UtilitySewerageColor,
                        tag = "kpi_hotspots",
                        onClick = { onNavigateTab("execution") },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!isCitizen) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiMetricCard(
                            label = "Sanctioned Expenditure",
                            value = IndianFormatters.formatInrCompact(data.totalSanctionedInr),
                            icon = Icons.Default.CurrencyRupee,
                            accentColor = SuccessGreen,
                            tag = "kpi_budget",
                            onClick = { onNavigateTab("contracts") },
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            label = "Completed Projects",
                            value = data.completedProjects.toString(),
                            icon = Icons.Default.TaskAlt,
                            accentColor = SuccessGreen,
                            tag = "kpi_completed",
                            onClick = { onNavigateTab("execution") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. High-Priority Coordination Alerts
        if (!isCitizen && data.conflicts.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "High-Priority Coordination Alerts",
                    subtitle = "Deterministic spatial & temporal overlap detection",
                    actionLabel = "Resolve",
                    onActionClick = { onNavigateTab("planning") }
                )
            }
            items(data.conflicts.take(3)) { conflict ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CriticalRed.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateTab("planning") }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${conflict.roadId} • ${conflict.ward}",
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                color = DeepNavy
                            )
                            StatusBadge(conflict.severity)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = conflict.roadName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = conflict.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 6. Department Statistics Chart
        item {
            DepartmentStatsChart(countsByCategory = deptCounts)
        }

        // 7. Quick Access Hub to Secondary Modules
        item {
            SectionHeader(title = "Governance Modules")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedCard(
                    onClick = { onNavigateTab("public") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_public_portal")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = TealAccent)
                        Spacer(Modifier.height(6.dp))
                        Text("Public Portal", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${data.trafficAdvisories.count { it.status == "PUBLISHED" }} Advisories • ${data.citizenReports.size} Reports",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedCard(
                    onClick = { onNavigateTab("intelligence") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_ai_intelligence")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = InfraBlue)
                        Spacer(Modifier.height(6.dp))
                        Text("DigSafe AI & Logs", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Gemini Analyst • ${data.unreadNotifications} Unread • ${data.auditLogs.size} Audits",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 8. Recent Governance Activity Feed
        if (data.auditLogs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Governance Activity",
                    actionLabel = "All Logs",
                    onActionClick = { onNavigateTab("intelligence") }
                )
            }
            items(data.auditLogs.take(4)) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = InfraBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${log.action.replace("_", " ")} • ${log.entityRef}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${log.organisation} • ${log.timestampLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
