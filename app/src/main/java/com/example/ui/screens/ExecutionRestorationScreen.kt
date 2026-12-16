package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AiStreamState
import com.example.viewmodel.DigSafeViewModel
import com.example.viewmodel.DigSafeWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionRestorationScreen(
    data: DigSafeWorkspaceData,
    visionAiState: AiStreamState,
    viewModel: DigSafeViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var progressTarget by remember { mutableStateOf<WorkProposal?>(null) }
    var inspectionTarget by remember { mutableStateOf<RestorationInspection?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("execution_restoration_screen")
    ) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Restoration (${data.inspections.size})") },
                modifier = Modifier.testTag("exec_tab_restoration")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Site Progress (${data.progressReports.size})") },
                modifier = Modifier.testTag("exec_tab_progress")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("REI Hotspots") },
                modifier = Modifier.testTag("exec_tab_rei")
            )
        }

        when (selectedTab) {
            0 -> RestorationAndAiVisionTab(
                data = data,
                visionAiState = visionAiState,
                viewModel = viewModel,
                onInspectClick = { inspectionTarget = it }
            )
            1 -> ExecutionProgressTab(
                data = data,
                onLogProgressClick = { progressTarget = it }
            )
            2 -> ReiAnalyticsTab(data = data)
        }
    }

    // Daily Progress Reporting Bottom Sheet (with zero-permission Android Photo Picker!)
    progressTarget?.let { proposal ->
        DailyProgressSheet(
            proposal = proposal,
            onDismiss = { progressTarget = null },
            onSubmit = { stage, rep, ver, summary, qty, labour, issues, evidence ->
                viewModel.submitDailyProgress(
                    proposal = proposal,
                    stageIndex = stage,
                    reportedPct = rep,
                    verifiedPct = ver,
                    summary = summary,
                    quantity = qty,
                    labour = labour,
                    issues = issues,
                    evidenceTag = evidence
                )
                progressTarget = null
            }
        )
    }

    // Restoration Inspection Decision Dialog
    inspectionTarget?.let { insp ->
        var checklistChecks by remember(insp.id) {
            mutableStateOf(List(7) { idx -> idx < insp.checklistCompleted })
        }
        var notes by remember(insp.id) { mutableStateOf(insp.defectsNotes) }
        val checkedCount = checklistChecks.count { it }
        val aiObs = (visionAiState as? AiStreamState.Success)?.text

        AlertDialog(
            onDismissRequest = { inspectionTarget = null },
            title = { Text("QC Restoration Inspection • ${insp.inspectionCode}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text("${insp.roadId} — ${insp.roadName}", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = InfraBlue)
                    Text("Mandatory 7-Point Restoration Checklist ($checkedCount/7):", style = MaterialTheme.typography.labelLarge)
                    RESTORATION_CHECKLIST_ITEMS.forEachIndexed { idx, label ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checklistChecks[idx],
                                onCheckedChange = { checked ->
                                    checklistChecks = checklistChecks.toMutableList().also { it[idx] = checked }
                                }
                            )
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Inspector Comments / Defect Log") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.decideRestoration(insp, "APPROVED", checkedCount, notes, aiObs)
                        inspectionTarget = null
                    },
                    enabled = checkedCount >= 6,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    modifier = Modifier.testTag("approve_restoration_confirm_btn")
                ) { Text("Approve & Reopen Road") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        viewModel.decideRestoration(insp, "REWORK_REQUIRED", checkedCount, notes, aiObs)
                        inspectionTarget = null
                    }) { Text("Rework", color = WarningAmber) }
                    TextButton(onClick = {
                        viewModel.decideRestoration(insp, "REJECTED", checkedCount, notes, aiObs)
                        inspectionTarget = null
                    }) { Text("Reject", color = CriticalRed) }
                }
            }
        )
    }
}

@Composable
private fun RestorationAndAiVisionTab(
    data: DigSafeWorkspaceData,
    visionAiState: AiStreamState,
    viewModel: DigSafeViewModel,
    onInspectClick: (RestorationInspection) -> Unit
) {
    val context = LocalContext.current
    var pickedAfterUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedAfterUri = uri
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // AI-Assisted Before vs After Restoration Evidence Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, TealAccent.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TealAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI-Assisted Site Photo Comparison", style = MaterialTheme.typography.titleSmall, color = TealAccent)
                        }
                        StatusBadge("GEMINI VISION")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Compare geo-tagged excavation vs resurfaced road evidence. AI highlights visible surface cues; human engineers retain final certification authority.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("During Excavation", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Image(
                                painter = painterResource(id = R.drawable.img_site_excavation_before_1797336896393),
                                contentDescription = "Excavation trench site evidence",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Post-Restoration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            if (pickedAfterUri != null) {
                                AsyncImage(
                                    model = pickedAfterUri,
                                    contentDescription = "Selected post-restoration photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_site_restoration_after_1797336894919),
                                    contentDescription = "Resurfaced road site evidence",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("pick_restoration_photo_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Photo")
                        }
                        Button(
                            onClick = {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                                val beforeBmp = BitmapFactory.decodeResource(
                                    context.resources,
                                    R.drawable.img_site_excavation_before_1797336896393,
                                    opts
                                )
                                val afterBmp = if (pickedAfterUri != null) {
                                    context.contentResolver.openInputStream(pickedAfterUri!!)?.use {
                                        BitmapFactory.decodeStream(it, null, opts)
                                    }
                                } else {
                                    BitmapFactory.decodeResource(
                                        context.resources,
                                        R.drawable.img_site_restoration_after_1797336894919,
                                        opts
                                    )
                                }
                                if (beforeBmp != null && afterBmp != null) {
                                    viewModel.compareRestorationPhotos(
                                        roadCode = "ROAD-MH-003",
                                        roadName = "S.V. Road, Bandra West",
                                        beforeBitmap = beforeBmp,
                                        afterBitmap = afterBmp
                                    )
                                }
                            },
                            enabled = visionAiState !is AiStreamState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                            modifier = Modifier.weight(1.3f).testTag("compare_vision_ai_btn")
                        ) {
                            Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Compare with AI")
                        }
                    }

                    when (visionAiState) {
                        is AiStreamState.Loading -> {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("Analyzing before/after road restoration surfaces...", style = MaterialTheme.typography.bodySmall, color = TealAccent)
                        }
                        is AiStreamState.Streaming -> {
                            Spacer(Modifier.height(10.dp))
                            Surface(color = TealContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(visionAiState.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                            }
                        }
                        is AiStreamState.Success -> {
                            Spacer(Modifier.height(10.dp))
                            Surface(color = TealContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(visionAiState.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                            }
                        }
                        is AiStreamState.Error -> {
                            Spacer(Modifier.height(8.dp))
                            Text("AI Vision Error: ${visionAiState.message}", style = MaterialTheme.typography.bodySmall, color = CriticalRed)
                        }
                        is AiStreamState.Idle -> Unit
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Restoration QC Inspections",
                subtitle = "Approve restoration to update road history & reopen corridor on Public Portal"
            )
        }

        items(data.inspections, key = { it.id }) { insp ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspection_card_${insp.inspectionCode}")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${insp.inspectionCode} • ${insp.roadId}", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = InfraBlue)
                        StatusBadge(insp.status)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(insp.projectName, style = MaterialTheme.typography.titleSmall)
                    Text("${insp.roadName} • ${insp.contractorName}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { insp.checklistCompleted / 7f },
                        color = if (insp.status == "APPROVED") SuccessGreen else TealAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                    Text("Checklist: ${insp.checklistCompleted}/7 verified • Inspector: ${insp.inspectorName}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(insp.defectsNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (insp.status != "APPROVED" && data.activeRole != UserRole.CITIZEN) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onInspectClick(insp) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().testTag("inspect_action_${insp.inspectionCode}")
                        ) {
                            Text("Verify 7-Point Checklist & Decide")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExecutionProgressTab(
    data: DigSafeWorkspaceData,
    onLogProgressClick: (WorkProposal) -> Unit
) {
    val activeProjects = remember(data.proposals) {
        data.proposals.filter { it.status in listOf("APPROVED", "IN_EXECUTION", "RESTORATION", "CONFLICT_DETECTED") }
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Active Site Execution (${activeProjects.size})",
                subtitle = "12-stage lifecycle tracking • Tap a project to submit Daily Progress Report"
            )
        }

        items(activeProjects.take(6), key = { it.id }) { prop ->
            val gap = prop.reportedProgressPct - prop.verifiedProgressPct
            val stageName = EXECUTION_STAGES.getOrElse(prop.executionStage - 1) { EXECUTION_STAGES.first() }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (gap >= 15) CriticalRed else MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${prop.proposalCode} • ${prop.roadId}", style = MonoCodeStyle, color = InfraBlue)
                        StatusBadge(prop.status)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(prop.projectName, style = MaterialTheme.typography.titleSmall)
                    Text("Stage ${prop.executionStage}/12: $stageName", style = MaterialTheme.typography.bodySmall, color = TealAccent, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Reported: ${prop.reportedProgressPct}%", style = MonoCodeStyle)
                        Text("Verified: ${prop.verifiedProgressPct}%", style = MonoCodeStyle, color = SuccessGreen)
                        if (gap >= 15) {
                            Text("GAP +$gap%!", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = CriticalRed)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (data.activeRole != UserRole.CITIZEN) {
                        OutlinedButton(
                            onClick = { onLogProgressClick(prop) },
                            modifier = Modifier.fillMaxWidth().testTag("log_progress_${prop.proposalCode}")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Submit Daily Progress & Geo-Tagged Evidence")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Recent Daily Site Logs (${data.progressReports.size})")
        }
        items(data.progressReports, key = { it.id }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${log.roadId} • ${log.reportDate}", style = MonoCodeStyle, color = InfraBlue)
                        Text("Rep ${log.reportedPct}% / Ver ${log.verifiedPct}%", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = if (log.reportedPct - log.verifiedPct >= 15) CriticalRed else SuccessGreen)
                    }
                    Text(log.projectName, style = MaterialTheme.typography.titleSmall)
                    Text(log.workSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("GPS: ${log.gpsTag} • Evidence: ${log.evidenceTag}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            }
        }
    }
}

@Composable
private fun ReiAnalyticsTab(data: DigSafeWorkspaceData) {
    val topRoads = remember(data.roads) { data.roads.sortedByDescending { it.reiScore }.take(10) }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepNavy),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Road Re-Excavation Index (REI)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text("REI = Excavation Events ÷ Road Length (km)", style = MonoCodeStyle, color = Color(0xFF38BDF8))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Identifies chronic repeat-digging wards and arterial corridors requiring strict multi-utility coordination.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }

        item { SectionHeader(title = "Ward-Wise REI Leaderboard") }
        items(data.wardReiMetrics) { ward ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ward.ward, style = MaterialTheme.typography.titleSmall)
                        Text("${ward.totalExcavations} digs across ${ward.roadCount} roads (${"%.1f".format(ward.totalKm)} km)", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                    StatusBadge("REI ${"%.2f".format(ward.rei)}")
                }
            }
        }

        item { SectionHeader(title = "Top Repeat-Excavation Road Corridors") }
        items(topRoads, key = { it.roadCode }) { road ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (road.reiScore >= 2.2) CriticalRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${road.roadCode} • ${road.ward}", style = MonoCodeStyle, color = InfraBlue)
                        Text(road.name, style = MaterialTheme.typography.titleSmall)
                        Text("${road.excavationCount} excavations / ${road.lengthKm} km", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                    Text(
                        text = "${"%.2f".format(road.reiScore)}",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = if (road.reiScore >= 2.2) CriticalRed else WarningAmber
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyProgressSheet(
    proposal: WorkProposal,
    onDismiss: () -> Unit,
    onSubmit: (Int, Int, Int, String, String, String, String, String) -> Unit
) {
    var stageSlider by remember { mutableFloatStateOf(proposal.executionStage.toFloat()) }
    var reportedSlider by remember { mutableFloatStateOf(proposal.reportedProgressPct.coerceAtLeast(10).toFloat()) }
    var verifiedSlider by remember { mutableFloatStateOf(proposal.verifiedProgressPct.toFloat()) }
    var summary by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("120m completed") }
    var labour by remember { mutableStateOf("16 crew, 1 excavator, 1 compactor") }
    var issues by remember { mutableStateOf("None") }
    var pickedPhotoTag by remember { mutableStateOf("Site Photo (Geo-tagged Mumbai)") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedPhotoTag = "Photo Attached (${uri.lastPathSegment ?: "evidence"})"
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Daily Progress Report • ${proposal.proposalCode}", style = MaterialTheme.typography.headlineSmall)
            Text(proposal.projectName, style = MaterialTheme.typography.bodySmall, color = SlateMuted)

            val stageInt = stageSlider.toInt().coerceIn(1, 12)
            Text("Execution Stage: ${EXECUTION_STAGES[stageInt - 1]}", style = MaterialTheme.typography.labelLarge, color = InfraBlue)
            Slider(value = stageSlider, onValueChange = { stageSlider = it }, valueRange = 1f..12f, steps = 10)

            Text("Contractor Reported Completion: ${reportedSlider.toInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(value = reportedSlider, onValueChange = { reportedSlider = it }, valueRange = 0f..100f)

            Text("Site Verified Measurement: ${verifiedSlider.toInt()}%", style = MaterialTheme.typography.labelLarge, color = TealAccent)
            Slider(value = verifiedSlider, onValueChange = { verifiedSlider = it }, valueRange = 0f..100f)

            if (reportedSlider.toInt() - verifiedSlider.toInt() >= 15) {
                Surface(color = CriticalRedContainer, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Notice: Gap of +${reportedSlider.toInt() - verifiedSlider.toInt()}% will automatically trigger a Financial/Progress Anomaly Alert for Auditor review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CriticalRed,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Work Completed Today *") },
                placeholder = { Text("Describe trenching, pipe laying, or resurfacing progress") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity & Material Record") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = labour, onValueChange = { labour = it }, label = { Text("Labour & Equipment Deployed") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = issues, onValueChange = { issues = it }, label = { Text("Site Issues Encountered") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(pickedPhotoTag)
            }

            Button(
                onClick = {
                    onSubmit(
                        stageInt,
                        reportedSlider.toInt(),
                        verifiedSlider.toInt(),
                        summary,
                        qty,
                        labour,
                        issues,
                        pickedPhotoTag
                    )
                },
                enabled = summary.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_progress_confirm_btn")
            ) {
                Text("Submit Daily Site Progress")
            }
        }
    }
}
