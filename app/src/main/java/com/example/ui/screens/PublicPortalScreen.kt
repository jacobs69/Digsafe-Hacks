package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeWorkspaceData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicPortalScreen(
    data: DigSafeWorkspaceData,
    isGuestMode: Boolean = false,
    onRequestSignIn: () -> Unit = {},
    onSubmitCitizenReport: (RoadSegment, CitizenIssueCategory, String, String, String, String) -> Unit,
    onModerateCitizenReport: (CitizenReport, String, String) -> Unit,
    onPublishAdvisory: (TrafficAdvisory) -> Unit,
    onSaveDraftAdvisory: (TrafficImpactResult) -> Unit = {},
    includeSimulatorTab: Boolean = true,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val isCitizenOrGuest = isGuestMode || data.activeRole == UserRole.CITIZEN
    val isTrafficOrAdmin = !isGuestMode && data.activeRole in listOf(
        UserRole.TRAFFIC_AUTHORITY,
        UserRole.MUNICIPAL_AUTHORITY,
        UserRole.SUPER_ADMIN
    )
    val showSimulatorTab = includeSimulatorTab && isTrafficOrAdmin
    var selectedTab by remember(data.activeRole, includeSimulatorTab) {
        mutableIntStateOf(if (showSimulatorTab && data.activeRole == UserRole.TRAFFIC_AUTHORITY) 1 else 0)
    }
    var searchQuery by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var moderatingReport by remember { mutableStateOf<CitizenReport?>(null) }

    val canModerate = !isGuestMode && data.activeRole != UserRole.CITIZEN
    val isOnSimulatorTab = showSimulatorTab && selectedTab == 1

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
            if (isCitizenOrGuest && !isOnSimulatorTab) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (isGuestMode) onRequestSignIn() else showReportDialog = true
                    },
                    containerColor = InfraBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(6.dp),
                    icon = { Icon(Icons.Default.PhotoCamera, contentDescription = s.reportIssue) },
                    text = { Text(if (isGuestMode) s.signInToReport else s.reportIssue, maxLines = 1) },
                    modifier = Modifier.testTag("fab_report_citizen_issue")
                )
            }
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
            // High-visibility Search Bar (hidden on Simulator tab so map has maximum room)
            if (!isOnSimulatorTab) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(6.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = s.searchPlaceholder,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("public_portal_search")
                    )
                }
            }

            // Tabs (adds Simulator tab when showSimulatorTab is enabled)
            val safeSelectedTab = if (showSimulatorTab) selectedTab.coerceIn(0, 3) else selectedTab.coerceIn(0, 2)
            TabRow(
                selectedTabIndex = safeSelectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = safeSelectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (isTrafficOrAdmin) "Advisories" else "${s.tabAdvisories} (${filteredAdvisories.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("public_tab_advisories")
                )
                if (showSimulatorTab) {
                    Tab(
                        selected = safeSelectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Simulator", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("public_tab_simulator")
                    )
                    Tab(
                        selected = safeSelectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Roads", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("public_tab_roads")
                    )
                    Tab(
                        selected = safeSelectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Reports", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("public_tab_reports")
                    )
                } else {
                    Tab(
                        selected = safeSelectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(if (isTrafficOrAdmin) "Roads" else "${s.tabRoadStatus} (${filteredRoads.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("public_tab_roads")
                    )
                    Tab(
                        selected = safeSelectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(if (isTrafficOrAdmin) "Reports" else "${s.tabReports} (${filteredReports.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("public_tab_reports")
                    )
                }
            }

            val contentMode = when {
                safeSelectedTab == 0 -> "ADVISORIES"
                showSimulatorTab && safeSelectedTab == 1 -> "SIMULATOR"
                showSimulatorTab && safeSelectedTab == 2 -> "ROADS"
                showSimulatorTab && safeSelectedTab == 3 -> "REPORTS"
                safeSelectedTab == 1 -> "ROADS"
                else -> "REPORTS"
            }

            when (contentMode) {
                "ADVISORIES" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (filteredAdvisories.isEmpty()) {
                            item {
                                Text(
                                    text = s.noMatchingAdvisories,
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

                "SIMULATOR" -> {
                    TrafficSimulatorPanel(
                        data = data,
                        onSaveDraftAdvisory = { result ->
                            onSaveDraftAdvisory(result)
                            selectedTab = 0
                        }
                    )
                }

                "ROADS" -> {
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

                "REPORTS" -> {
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
            onSubmit = { road, cat, desc, name, photoTag, photoBase64 ->
                onSubmitCitizenReport(road, cat, desc, name, photoTag, photoBase64)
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
    val accent = when (advisory.trafficImpact.uppercase()) {
        "HIGH", "SEVERE" -> CriticalRed
        "MODERATE" -> WarningAmber
        else -> TealAccent
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("advisory_card_${advisory.advisoryCode}")
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(modifier = Modifier.padding(12.dp).weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${advisory.advisoryCode} · ${advisory.roadId}",
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusBadge(advisory.trafficImpact)
                        StatusBadge(advisory.status)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "${advisory.roadName} · ${advisory.ward}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Lane: ${advisory.laneClosure}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Alt: ${advisory.alternativeRoute}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = advisory.durationText,
                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (advisory.publishedDate.isNotBlank()) {
                        Text(
                            text = IndianFormatters.formatIsoToIndianDate(advisory.publishedDate),
                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canPublish) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onPublish,
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("publish_advisory_${advisory.advisoryCode}")
                    ) {
                        Text("Publish")
                    }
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
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${road.roadCode} • ${road.ward}",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Surface: ${road.condition.replace("_", " ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "${"%.1f".format(road.lengthKm)} km",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = if (activeWorkCount > 0) "$activeWorkCount work(s)" else "Clear",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (activeWorkCount > 0) WarningAmber else SuccessGreen,
                    maxLines = 1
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
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("citizen_report_card_${report.reportCode}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${report.reportCode} • ${report.roadId}",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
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
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            val photoMarkerRegex = remember { Regex("\\[Photo Evidence:\\s*([^\\]]+)\\]") }
            val photoMatch = remember(report.description) { photoMarkerRegex.find(report.description) }
            val cleanDesc = remember(report.description) { report.description.replace(photoMarkerRegex, "").trim() }
            val photoFileName = remember(report.photoTag, photoMatch) {
                report.photoTag.ifBlank { photoMatch?.groupValues?.getOrNull(1)?.trim().orEmpty() }
            }
            val ctx = LocalContext.current
            val attachedBitmap by produceState<Bitmap?>(
                initialValue = null,
                key1 = report.photoBase64,
                key2 = photoFileName
            ) {
                value = if (report.photoBase64.isNotBlank()) {
                    ImageEncodingHelper.decodeBase64ToBitmapAsync(report.photoBase64)
                } else if (photoFileName.isBlank()) {
                    null
                } else {
                    withContext(Dispatchers.IO) {
                        try {
                            val f = java.io.File(java.io.File(ctx.filesDir, "citizen_photos"), photoFileName)
                            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            }
            val hasCloudPhoto = report.photoBase64.isNotBlank()
            Text(
                text = cleanDesc.ifBlank { report.description },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (hasCloudPhoto || photoFileName.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            if (hasCloudPhoto) Icons.Default.CloudDone else Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (hasCloudPhoto) "FIREBASE PHOTO" else "PHOTO",
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                attachedBitmap?.let { bmp ->
                    Spacer(Modifier.height(6.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Citizen photo evidence",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${report.reporterName} · ${IndianFormatters.formatIsoToIndianDate(report.submittedDate)}",
                style = MonoCodeStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (report.authorityResponse.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text(
                            text = "BMC",
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = report.authorityResponse,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            if (canModerate) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onModerateClick,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("moderate_report_${report.reportCode}")
                ) {
                    Text("Review")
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
    onSubmit: (RoadSegment, CitizenIssueCategory, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedRoad by remember { mutableStateOf(roads.first()) }
    var roadMenuExpanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(CitizenIssueCategory.POOR_RESTORATION) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var reporterName by remember { mutableStateOf(defaultReporterName) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoTag by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var photoNotice by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
            photoTag = "${selectedRoad.roadCode}_${System.currentTimeMillis()}.jpg"
            scope.launch {
                val encoded = ImageEncodingHelper.encodeBitmapToBase64Async(bitmap)
                photoBase64 = encoded
                photoNotice = if (encoded.isNotBlank()) null else "Photo too large; try closer shot."
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else photoNotice = "Camera permission denied. Use Gallery."
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = ImageEncodingHelper.decodeSampledBitmapFromUriAsync(context, uri)
                if (bmp != null) {
                    capturedBitmap = bmp
                    photoTag = "${selectedRoad.roadCode}_${System.currentTimeMillis()}.jpg"
                    val encoded = ImageEncodingHelper.encodeBitmapToBase64Async(bmp)
                    photoBase64 = encoded
                    photoNotice = if (encoded.isNotBlank()) null else "Photo too large; try another."
                } else {
                    photoNotice = "Could not load selected photo."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report a Roadwork Issue") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) cameraLauncher.launch(null)
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("portal_report_camera_btn")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Camera", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("portal_report_gallery_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery", maxLines = 1)
                    }
                }

                photoNotice?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                capturedBitmap?.let { bmp ->
                    Box(modifier = Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(6.dp))) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Report photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                        ) {
                            Text(
                                text = "SYNC TO FIREBASE",
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                capturedBitmap = null
                                photoTag = ""
                                photoBase64 = ""
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove photo")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(selectedRoad, selectedCategory, description, reporterName, photoTag, photoBase64)
                },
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
