package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicPortalScreen(
    data: DigSafeWorkspaceData,
    isGuestMode: Boolean = false,
    onRequestSignIn: () -> Unit = {},
    onSubmitCitizenReport: (RoadSegment, CitizenIssueCategory, String, String) -> Unit,
    onModerateCitizenReport: (CitizenReport, String, String) -> Unit,
    onPublishAdvisory: (TrafficAdvisory) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var moderatingReport by remember { mutableStateOf<CitizenReport?>(null) }

    val isTrafficOrAdmin = !isGuestMode && data.activeRole in listOf(
        UserRole.TRAFFIC_AUTHORITY,
        UserRole.MUNICIPAL_AUTHORITY,
        UserRole.SUPER_ADMIN
    )
    val canModerate = !isGuestMode && data.activeRole != UserRole.CITIZEN

    val filteredAdvisories = remember(data.trafficAdvisories, searchQuery, isTrafficOrAdmin) {
        data.trafficAdvisories.filter { adv ->
            val visible = isTrafficOrAdmin || adv.status == "PUBLISHED"
            val matches = searchQuery.isBlank() ||
                adv.roadName.contains(searchQuery, ignoreCase = true) ||
                adv.ward.contains(searchQuery, ignoreCase = true) ||
                adv.roadId.contains(searchQuery, ignoreCase = true) ||
                adv.alternativeRoute.contains(searchQuery, ignoreCase = true)
            visible && matches
        }
    }

    val filteredRoads = remember(data.roads, searchQuery) {
        data.roads.filter { road ->
            searchQuery.isBlank() ||
                road.name.contains(searchQuery, ignoreCase = true) ||
                road.ward.contains(searchQuery, ignoreCase = true) ||
                road.roadCode.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredReports = remember(data.citizenReports, searchQuery) {
        data.citizenReports.filter { rep ->
            searchQuery.isBlank() ||
                rep.roadName.contains(searchQuery, ignoreCase = true) ||
                rep.ward.contains(searchQuery, ignoreCase = true) ||
                rep.description.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (isGuestMode) onRequestSignIn() else showReportDialog = true
                },
                containerColor = TealAccent,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Campaign, contentDescription = "Report road issue") },
                text = { Text(if (isGuestMode) "Sign In to Report" else "Report Issue") },
                modifier = Modifier.testTag("fab_report_citizen_issue")
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("public_portal_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search Bandra, Khar, Andheri, Dadar...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Western Line updates") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("public_portal_search")
            )

            // 3 Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Advisories (${filteredAdvisories.size})") },
                    modifier = Modifier.testTag("public_tab_advisories")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Road Status (${filteredRoads.size})") },
                    modifier = Modifier.testTag("public_tab_roads")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Reports (${filteredReports.size})") },
                    modifier = Modifier.testTag("public_tab_reports")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (filteredAdvisories.isEmpty()) {
                            item {
                                Text(
                                    text = "No matching traffic advisories found.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            }
                        } else {
                            items(filteredAdvisories, key = { it.id }) { advisory ->
                                TrafficAdvisoryCard(
                                    advisory = advisory,
                                    canPublish = isTrafficOrAdmin && advisory.status != "PUBLISHED",
                                    onPublish = { onPublishAdvisory(advisory) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredRoads, key = { it.id }) { road ->
                            val activeWorks = data.proposals.filter {
                                it.roadId == road.roadCode && it.status !in listOf("COMPLETED", "REJECTED")
                            }
                            PublicRoadStatusCard(road = road, activeWorkCount = activeWorks.size)
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredReports, key = { it.id }) { report ->
                            CitizenReportCard(
                                report = report,
                                canModerate = canModerate,
                                onModerateClick = { moderatingReport = report }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog && data.roads.isNotEmpty()) {
        SubmitCitizenReportDialog(
            roads = data.roads,
            defaultReporterName = data.profile.displayName.ifBlank { "Mumbai Citizen" },
            onDismiss = { showReportDialog = false },
            onSubmit = { road, cat, desc, name ->
                onSubmitCitizenReport(road, cat, desc, name)
                showReportDialog = false
            }
        )
    }

    moderatingReport?.let { target ->
        ModerateCitizenReportDialog(
            report = target,
            onDismiss = { moderatingReport = null },
            onSave = { status, response ->
                onModerateCitizenReport(target, status, response)
                moderatingReport = null
            }
        )
    }
}

@Composable
private fun TrafficAdvisoryCard(
    advisory: TrafficAdvisory,
    canPublish: Boolean,
    onPublish: () -> Unit
) {
    val borderAccent = when (advisory.trafficImpact.uppercase()) {
        "HIGH", "SEVERE" -> CriticalRed.copy(alpha = 0.45f)
        "MODERATE" -> WarningAmber.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderAccent),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("advisory_card_${advisory.advisoryCode}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${advisory.advisoryCode} • ${advisory.roadId}",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = DeepNavy
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(advisory.trafficImpact)
                    StatusBadge(advisory.status)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${advisory.roadName} (${advisory.ward})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Traffic, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Closure: ${advisory.laneClosure}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.AltRoute, contentDescription = null, tint = TealAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Diversion: ${advisory.alternativeRoute}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${advisory.durationText} • ${advisory.responsibleAgency}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (advisory.publishedDate.isNotBlank()) {
                    Text(
                        text = IndianFormatters.formatIsoToIndianDate(advisory.publishedDate),
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (canPublish) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onPublish,
                    colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("publish_advisory_${advisory.advisoryCode}")
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Publish Official Advisory to Citizen Portal")
                }
            }
        }
    }
}

@Composable
private fun PublicRoadStatusCard(
    road: RoadSegment,
    activeWorkCount: Int
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${road.roadCode} • ${road.ward}",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = DeepNavy
                )
                StatusBadge(road.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = road.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Surface: ${road.condition}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Length: ${"%.1f".format(road.lengthKm)} km",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (activeWorkCount > 0) "$activeWorkCount active/planned work(s)" else "No active excavation",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (activeWorkCount > 0) WarningAmber else SuccessGreen
                )
            }
            if (road.lastRestoredDate.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Last restored: ${IndianFormatters.formatIsoToIndianDate(road.lastRestoredDate)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CitizenReportCard(
    report: CitizenReport,
    canModerate: Boolean,
    onModerateClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("citizen_report_card_${report.reportCode}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${report.reportCode} • ${report.roadId}",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = DeepNavy
                )
                StatusBadge(report.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${report.roadName} (${report.ward})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = CitizenIssueCategory.safeFrom(report.category).label,
                style = MaterialTheme.typography.labelMedium,
                color = InfraBlue
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = report.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Reported by ${report.reporterName} • ${IndianFormatters.formatIsoToIndianDate(report.submittedDate)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (report.authorityResponse.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = InfraBlueLight.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Official Municipal Response",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeepNavy
                        )
                        Text(
                            text = report.authorityResponse,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateInk
                        )
                    }
                }
            }
            if (canModerate) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onModerateClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("moderate_report_${report.reportCode}")
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verify / Respond to Citizen Report")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubmitCitizenReportDialog(
    roads: List<RoadSegment>,
    defaultReporterName: String,
    onDismiss: () -> Unit,
    onSubmit: (RoadSegment, CitizenIssueCategory, String, String) -> Unit
) {
    var selectedRoad by remember { mutableStateOf(roads.first()) }
    var roadMenuExpanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(CitizenIssueCategory.POOR_RESTORATION) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var reporterName by remember { mutableStateOf(defaultReporterName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report a Roadwork Issue") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = roadMenuExpanded,
                    onExpandedChange = { roadMenuExpanded = !roadMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = "${selectedRoad.roadCode} — ${selectedRoad.name}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Road Corridor") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roadMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = roadMenuExpanded,
                        onDismissRequest = { roadMenuExpanded = false }
                    ) {
                        roads.take(15).forEach { road ->
                            DropdownMenuItem(
                                text = { Text("${road.roadCode} • ${road.name} (${road.ward})") },
                                onClick = {
                                    selectedRoad = road
                                    roadMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = { categoryMenuExpanded = !categoryMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Issue Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        CitizenIssueCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.label) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe the issue") },
                    placeholder = { Text("e.g., Uneven asphalt patch and open barrier near bus stop") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("citizen_report_description_input")
                )

                OutlinedTextField(
                    value = reporterName,
                    onValueChange = { reporterName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedRoad, selectedCategory, description, reporterName) },
                modifier = Modifier.testTag("confirm_citizen_report_btn")
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ModerateCitizenReportDialog(
    report: CitizenReport,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val statuses = listOf("VERIFIED", "IN_PROGRESS", "RESOLVED", "DISMISSED")
    var selectedStatus by remember { mutableStateOf(if (report.status in statuses) report.status else "VERIFIED") }
    var responseText by remember {
        mutableStateOf(
            report.authorityResponse.ifBlank {
                "Field engineer dispatched to inspect ${report.roadId} and issue rectification notice."
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Moderate ${report.reportCode}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${report.roadName}: ${report.description}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    statuses.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.replace("_", " "), maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = responseText,
                    onValueChange = { responseText = it },
                    label = { Text("Official Public Response") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedStatus, responseText) }) {
                Text("Save Decision")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
