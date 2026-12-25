package com.example.ui.screens

import android.content.Context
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeViewModel
import com.example.viewmodel.DigSafeWorkspaceData
import com.example.viewmodel.RestorationVisionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionRestorationScreen(
    data: DigSafeWorkspaceData,
    restorationVisionState: RestorationVisionState = RestorationVisionState.Idle,
    viewModel: DigSafeViewModel? = null,
    readOnlyCitizen: Boolean = false,
    isGuestMode: Boolean = false,
    onRequestSignIn: (() -> Unit)? = null,
    onSubmitCitizenRating: ((WorkProposal, String, String, Int, Int, Int, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isCitizenView = readOnlyCitizen || viewModel == null || data.activeRole == UserRole.CITIZEN
    var selectedTab by remember { mutableIntStateOf(0) }
    var progressTarget by remember { mutableStateOf<WorkProposal?>(null) }
    var inspectionTarget by remember { mutableStateOf<RestorationInspection?>(null) }
    var prefillFromAi by remember { mutableStateOf<RestorationAiAssessment?>(null) }
    var ratingTarget by remember { mutableStateOf<Triple<WorkProposal, String, String>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("execution_restoration_screen")
    ) {
        if (!isCitizenView) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Quality (${data.inspections.size})") },
                    modifier = Modifier.testTag("exec_tab_restoration")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Progress (${data.progressReports.size})") },
                    modifier = Modifier.testTag("exec_tab_progress")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("REI") },
                    modifier = Modifier.testTag("exec_tab_rei")
                )
            }
        }

        if (isCitizenView || selectedTab == 0) {
            RestorationQualityTab(
                data = data,
                restorationVisionState = restorationVisionState,
                viewModel = viewModel,
                isReadOnly = isCitizenView,
                isGuestMode = isGuestMode,
                onRequestSignIn = onRequestSignIn,
                onRateProjectClick = { prop, tenderMaker, company ->
                    ratingTarget = Triple(prop, tenderMaker, company)
                },
                onInspectClick = { insp, aiPrefill ->
                    prefillFromAi = aiPrefill
                    inspectionTarget = insp
                }
            )
        } else if (selectedTab == 1) {
            ExecutionProgressTab(
                data = data,
                onLogProgressClick = { progressTarget = it }
            )
        } else {
            ReiAnalyticsTab(data = data)
        }
    }

    if (!isCitizenView && viewModel != null) {
        progressTarget?.let { proposal ->
            DailyProgressSheet(
                proposal = proposal,
                onDismiss = { progressTarget = null },
                onSubmit = { stage, rep, ver, summary, qty, labour, issues, evidence, photoTag, photoBase64 ->
                    viewModel.submitDailyProgress(
                        proposal = proposal,
                        stageIndex = stage,
                        reportedPct = rep,
                        verifiedPct = ver,
                        summary = summary,
                        quantity = qty,
                        labour = labour,
                        issues = issues,
                        evidenceTag = evidence,
                        photoTag = photoTag,
                        photoBase64 = photoBase64
                    )
                    progressTarget = null
                }
            )
        }

        inspectionTarget?.let { insp ->
            InspectionDecisionDialog(
                inspection = insp,
                aiPrefill = prefillFromAi,
                onDismiss = {
                    inspectionTarget = null
                    prefillFromAi = null
                },
                onSave = { newStatus, checkedCount, score, notes, aiObs, cracks, patches, debris, finishing, diff ->
                    viewModel.decideRestoration(
                        inspection = insp,
                        newStatus = newStatus,
                        checklistCount = checkedCount,
                        qualityScore = score,
                        notes = notes,
                        aiObservation = aiObs,
                        surfaceCracks = cracks,
                        unevenPatches = patches,
                        exposedDebris = debris,
                        missingFinishing = finishing,
                        beforeAfterDiff = diff
                    )
                    inspectionTarget = null
                    prefillFromAi = null
                }
            )
        }
    }

    ratingTarget?.let { (prop, tenderMaker, company) ->
        CitizenRatingDialog(
            proposal = prop,
            tenderMaker = tenderMaker,
            companyName = company,
            onDismiss = { ratingTarget = null },
            onSubmit = { projectScore, tenderScore, companyScore, comment ->
                ratingTarget = null
                onSubmitCitizenRating?.invoke(prop, tenderMaker, company, projectScore, tenderScore, companyScore, comment)
            }
        )
    }
}

@Composable
private fun InspectionDecisionDialog(
    inspection: RestorationInspection,
    aiPrefill: RestorationAiAssessment?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String, String?, String?, String?, String?, String?, String?) -> Unit
) {
    var selectedStatus by remember(inspection.id, aiPrefill) {
        mutableStateOf(
            if (aiPrefill != null) RestorationStatus.safeFrom(aiPrefill.suggestedStatus)
            else inspection.statusEnum
        )
    }
    var scoreSlider by remember(inspection.id, aiPrefill) {
        val initial = when {
            aiPrefill != null -> aiPrefill.aiAdvisoryScore
            inspection.qualityScore > 0 -> inspection.qualityScore
            else -> 75
        }
        mutableFloatStateOf(initial.toFloat())
    }
    var checklistChecks by remember(inspection.id) {
        mutableStateOf(List(7) { idx -> idx < inspection.checklistCompleted })
    }
    var notes by remember(inspection.id) { mutableStateOf(inspection.defectsNotes) }
    val checkedCount = checklistChecks.count { it }
    val scoreInt = scoreSlider.toInt().coerceIn(0, 100)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        title = {
            Text(
                "Verify · ${inspection.inspectionCode}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    "${inspection.roadId} · ${inspection.roadName}",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                if (aiPrefill != null) {
                    Surface(
                        color = TealContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "AI prefill loaded (unverified). Confirm score & status below to record human verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                Text("Restoration Status", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    RestorationStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = {
                                Text(
                                    shortStatusLabel(st),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("insp_status_chip_${st.name}")
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Quality Score", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "$scoreInt / 100",
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = scoreColor(scoreInt)
                    )
                }
                Slider(
                    value = scoreSlider,
                    onValueChange = { scoreSlider = it },
                    valueRange = 0f..100f
                )

                Text("Checklist ($checkedCount/7)", style = MaterialTheme.typography.labelLarge)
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
                    label = { Text("Inspector Notes") },
                    minLines = 2,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedStatus.name,
                        checkedCount,
                        scoreInt,
                        notes,
                        aiPrefill?.toPlainSummary() ?: inspection.aiObservationSummary.ifBlank { null },
                        aiPrefill?.surfaceCracks ?: inspection.surfaceCracks.ifBlank { null },
                        aiPrefill?.unevenPatches ?: inspection.unevenPatches.ifBlank { null },
                        aiPrefill?.exposedDebris ?: inspection.exposedDebris.ifBlank { null },
                        aiPrefill?.missingFinishing ?: inspection.missingFinishing.ifBlank { null },
                        aiPrefill?.beforeAfterDiff ?: inspection.beforeAfterDiff.ifBlank { null }
                    )
                },
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_restoration_decision_btn")
            ) {
                Text(if (selectedStatus.isVerifiedOutcome) "Verify & Save" else "Save Pending")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

@Composable
private fun RestorationQualityTab(
    data: DigSafeWorkspaceData,
    restorationVisionState: RestorationVisionState,
    viewModel: DigSafeViewModel?,
    isReadOnly: Boolean,
    isGuestMode: Boolean,
    onRequestSignIn: (() -> Unit)?,
    onRateProjectClick: (WorkProposal, String, String) -> Unit,
    onInspectClick: (RestorationInspection, RestorationAiAssessment?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    var statusFilter by remember { mutableStateOf("ALL") }
    var activeInspId by remember(data.inspections) {
        mutableStateOf(
            data.inspections.firstOrNull { !it.isVerified }?.id
                ?: data.inspections.firstOrNull()?.id
                ?: ""
        )
    }
    var pickedBeforeUri by remember { mutableStateOf<Uri?>(null) }
    var pickedDuringUri by remember { mutableStateOf<Uri?>(null) }
    var pickedAfterUri by remember { mutableStateOf<Uri?>(null) }

    val beforePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedBeforeUri = uri
    }
    val duringPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedDuringUri = uri
    }
    val afterPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAfterUri = uri
    }

    val verifiedList = remember(data.inspections) { data.inspections.filter { it.isVerified } }
    val avgQuality = remember(verifiedList) {
        val scored = verifiedList.filter { it.qualityScore > 0 }
        if (scored.isNotEmpty()) scored.map { it.qualityScore }.average().toInt() else 0
    }
    val defectReworkCount = remember(verifiedList) {
        verifiedList.count {
            it.statusEnum == RestorationStatus.DEFECTS_IDENTIFIED ||
                it.statusEnum == RestorationStatus.REWORK_REQUIRED
        }
    }
    val pendingCount = remember(data.inspections) {
        data.inspections.count { it.statusEnum == RestorationStatus.PENDING_INSPECTION }
    }

    val filteredInspections = remember(data.inspections, statusFilter) {
        when (statusFilter) {
            "PASSED" -> data.inspections.filter { it.statusEnum == RestorationStatus.PASSED }
            "REINSPECTED" -> data.inspections.filter { it.statusEnum == RestorationStatus.REINSPECTION_COMPLETED }
            "DEFECTS" -> data.inspections.filter { it.statusEnum == RestorationStatus.DEFECTS_IDENTIFIED }
            "REWORK" -> data.inspections.filter { it.statusEnum == RestorationStatus.REWORK_REQUIRED }
            "PENDING" -> data.inspections.filter { it.statusEnum == RestorationStatus.PENDING_INSPECTION }
            else -> data.inspections
        }
    }

    val selectedInsp = data.inspections.firstOrNull { it.id == activeInspId } ?: data.inspections.firstOrNull()

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("restoration_quality_list")
    ) {
        // 1. Header + KPI Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "RESTORATION QUALITY",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = if (isDark) Color(0xFF0E2A38) else TealContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "VERIFIED RECORD",
                            style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = TealAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QualityKpiCell("Avg Score", if (avgQuality > 0) "$avgQuality" else "--", scoreColor(avgQuality), Modifier.weight(1f))
                    QualityKpiCell("Verified", "${verifiedList.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    QualityKpiCell("Defects", "$defectReworkCount", if (defectReworkCount > 0) CriticalRed else SuccessGreen, Modifier.weight(1f))
                    QualityKpiCell("Pending", "$pendingCount", WarningAmber, Modifier.weight(1f))
                }
            }
        }

        // 2. Contractor 3-Photo Evidence & AI Assist Panel (Officials & Contractors only)
        if (!isReadOnly && viewModel != null && selectedInsp != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TealAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("3-PHOTO CHECK", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TealAccent)
                            }
                            Text(
                                "AI ASSIST · UNVERIFIED",
                                style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = WarningAmber
                            )
                        }

                        // Target road selector chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            data.inspections.forEach { insp ->
                                FilterChip(
                                    selected = insp.id == selectedInsp.id,
                                    onClick = { activeInspId = insp.id },
                                    label = { Text(insp.inspectionCode, style = MonoCodeStyle.copy(fontSize = 10.sp), maxLines = 1) }
                                )
                            }
                        }

                        Text(
                            "${selectedInsp.roadId} · ${selectedInsp.roadName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // 3 Evidence Photo Tiles: Before, During, Final
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PhotoEvidenceTile(
                                label = "Before",
                                uri = pickedBeforeUri,
                                fallbackRes = R.drawable.img_site_excavation_before_1797336896393,
                                hasSavedTag = selectedInsp.beforePhotoTag.isNotBlank(),
                                testTag = "pick_before_photo_btn",
                                modifier = Modifier.weight(1f),
                                onPick = {
                                    beforePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                            PhotoEvidenceTile(
                                label = "During",
                                uri = pickedDuringUri,
                                fallbackRes = R.drawable.img_site_excavation_before_1797336896393,
                                hasSavedTag = selectedInsp.duringPhotoTag.isNotBlank(),
                                testTag = "pick_during_photo_btn",
                                modifier = Modifier.weight(1f),
                                onPick = {
                                    duringPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                            PhotoEvidenceTile(
                                label = "Final",
                                uri = pickedAfterUri,
                                fallbackRes = R.drawable.img_site_restoration_after_1797336894919,
                                hasSavedTag = selectedInsp.afterPhotoTag.isNotBlank(),
                                testTag = "pick_after_photo_btn",
                                modifier = Modifier.weight(1f),
                                onPick = {
                                    afterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val beforeTag = pickedBeforeUri?.lastPathSegment ?: selectedInsp.beforePhotoTag.ifBlank { "before_${selectedInsp.roadId}.jpg" }
                                    val duringTag = pickedDuringUri?.lastPathSegment ?: selectedInsp.duringPhotoTag.ifBlank { "during_${selectedInsp.roadId}.jpg" }
                                    val afterTag = pickedAfterUri?.lastPathSegment ?: selectedInsp.afterPhotoTag.ifBlank { "final_${selectedInsp.roadId}.jpg" }
                                    viewModel.uploadRestorationPhotos(selectedInsp, beforeTag, duringTag, afterTag)
                                },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("save_restoration_photos_btn")
                            ) {
                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Save 3 Photos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val (beforeBmp, duringBmp, afterBmp) = withContext(Dispatchers.IO) {
                                            Triple(
                                                decodeBitmapOrFallback(context, pickedBeforeUri, R.drawable.img_site_excavation_before_1797336896393),
                                                decodeBitmapOrFallback(context, pickedDuringUri, R.drawable.img_site_excavation_before_1797336896393),
                                                decodeBitmapOrFallback(context, pickedAfterUri, R.drawable.img_site_restoration_after_1797336894919)
                                            )
                                        }
                                        if (beforeBmp != null && duringBmp != null && afterBmp != null) {
                                            viewModel.analyzeRestoration3Photos(
                                                roadCode = selectedInsp.roadId,
                                                roadName = selectedInsp.roadName,
                                                beforeBitmap = beforeBmp,
                                                duringBitmap = duringBmp,
                                                afterBitmap = afterBmp
                                            )
                                        }
                                    }
                                },
                                enabled = restorationVisionState !is RestorationVisionState.Loading,
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF0D9488) else TealAccent,
                                    contentColor = Color.White,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("analyze_3photos_ai_btn")
                            ) {
                                Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Analyze", maxLines = 1, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Structured AI Defect Highlights Output
                        when (restorationVisionState) {
                            is RestorationVisionState.Loading -> {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text("Scanning cracks, patches, debris & finishing...", style = MaterialTheme.typography.bodySmall, color = TealAccent)
                            }
                            is RestorationVisionState.Error -> {
                                Text(restorationVisionState.message, style = MaterialTheme.typography.bodySmall, color = CriticalRed)
                            }
                            is RestorationVisionState.Success -> {
                                val a = restorationVisionState.assessment
                                Surface(
                                    color = TealContainer.copy(alpha = if (isDark) 0.22f else 0.45f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ai_restoration_assessment_card")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                "AI ESTIMATE · UNVERIFIED",
                                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                                color = WarningAmber
                                            )
                                            Text(
                                                "Score ${a.aiAdvisoryScore}/100",
                                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                                color = scoreColor(a.aiAdvisoryScore)
                                            )
                                        }
                                        AiFindingRow("Cracks", a.surfaceCracks)
                                        AiFindingRow("Uneven Patches", a.unevenPatches)
                                        AiFindingRow("Exposed Debris", a.exposedDebris)
                                        AiFindingRow("Finishing", a.missingFinishing)
                                        AiFindingRow("Before vs After", a.beforeAfterDiff)
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            "Suggested: ${RestorationStatus.safeFrom(a.suggestedStatus).label} · Excluded from contractor history until human verification.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = { onInspectClick(selectedInsp, a) },
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("apply_ai_to_inspection_btn")
                                        ) {
                                            Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Inspector Sign-off")
                                        }
                                    }
                                }
                            }
                            is RestorationVisionState.Idle -> Unit
                        }
                    }
                }
            }
        }

        // 3. Verified Contractor Restoration Performance History (visible to Citizens, Guests & Officials)
        if (data.restorationHistory.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contractor_restoration_history_card")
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
                                "CONTRACTOR HISTORY",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = SuccessGreen.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(3.dp),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    "VERIFIED ONLY",
                                    style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = SuccessGreen,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "Human-verified inspections only. Unverified AI predictions excluded.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        data.restorationHistory.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        row.contractorName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Pass ${row.passRatePct}% · ${row.verifiedCount} verified · ${row.defectsCount} defect · ${row.reworkCount} rework · ${row.reinspectedCount} reinsp",
                                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = scoreColor(row.avgQualityScore).copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, scoreColor(row.avgQualityScore).copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "${row.avgQualityScore}/100",
                                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                        color = scoreColor(row.avgQualityScore),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3b. Citizen Ratings Leaderboard — Citizen / Guest domain only
        if (isReadOnly) {
            item {
            val (companyScores, tenderMakerScores) = remember(data.citizenRatings) {
                DigSafeEngines.computeCitizenEntityScores(data.citizenRatings)
            }
            var leaderboardMode by remember { mutableIntStateOf(0) } // 0 = Companies, 1 = Tender Makers
            val overallCitizenAvg = remember(data.citizenRatings) {
                if (data.citizenRatings.isNotEmpty()) {
                    data.citizenRatings.map { it.averageOutOfFive }.average()
                } else 0.0
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("citizen_ratings_leaderboard_card")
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "CITIZEN RATINGS",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            color = WarningAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
                        ) {
                            Text(
                                "CITIZEN INPUT",
                                style = MonoCodeStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = WarningAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (data.citizenRatings.isEmpty()) {
                                "Tap Rate on any project below to score it."
                            } else {
                                "${data.citizenRatings.size} citizen ratings · Avg ${"%.1f".format(overallCitizenAvg)}/5"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = leaderboardMode == 0,
                            onClick = { leaderboardMode = 0 },
                            label = { Text("Companies (${companyScores.size})", maxLines = 1) },
                            modifier = Modifier.testTag("citizen_lb_companies_chip")
                        )
                        FilterChip(
                            selected = leaderboardMode == 1,
                            onClick = { leaderboardMode = 1 },
                            label = { Text("Tender Makers (${tenderMakerScores.size})", maxLines = 1) },
                            modifier = Modifier.testTag("citizen_lb_tenders_chip")
                        )
                    }

                    val activeList = if (leaderboardMode == 0) companyScores else tenderMakerScores
                    if (activeList.isEmpty()) {
                        Text(
                            text = "No ratings recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        activeList.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = row.entityName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${row.ratingCount} ${if (row.ratingCount == 1) "rating" else "ratings"} · ${if (row.entityType == "COMPANY") "Contractor" else "Awarding Authority"}",
                                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = ratingToneColor(row.avgScoreOutOfFive).copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, ratingToneColor(row.avgScoreOutOfFive).copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "${"%.1f".format(row.avgScoreOutOfFive)}/5",
                                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                                            color = ratingToneColor(row.avgScoreOutOfFive)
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

        // 4. Status Filter Row (all 5 Restoration Statuses)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "ALL" to "All (${data.inspections.size})",
                    "PASSED" to "Passed",
                    "REINSPECTED" to "Reinspected",
                    "DEFECTS" to "Defects",
                    "REWORK" to "Rework",
                    "PENDING" to "Pending"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = statusFilter == code,
                        onClick = { statusFilter = code },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("quality_filter_$code")
                    )
                }
            }
        }

        // 5. Inspection Quality Score Cards
        items(filteredInspections, key = { it.id }) { insp ->
            val st = insp.statusEnum
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = when (st) {
                        RestorationStatus.DEFECTS_IDENTIFIED, RestorationStatus.REWORK_REQUIRED -> CriticalRed.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspection_card_${insp.inspectionCode}")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Quality Score Badge Box
                        Surface(
                            color = if (insp.qualityScore > 0) scoreColor(insp.qualityScore).copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (insp.qualityScore > 0) scoreColor(insp.qualityScore).copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.width(56.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (insp.qualityScore > 0) "${insp.qualityScore}" else "--",
                                    style = MonoCodeStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                                    color = if (insp.qualityScore > 0) scoreColor(insp.qualityScore)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "QS",
                                    style = MonoCodeStyle.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "${insp.inspectionCode} · ${insp.roadId}",
                                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                StatusBadge(st.name)
                            }
                            Text(
                                insp.projectName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${insp.roadName} · ${insp.contractorName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (insp.isVerified) "VERIFIED" else "PENDING",
                            style = MonoCodeStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = if (insp.isVerified) SuccessGreen else WarningAmber
                        )
                        Text(
                            text = "${insp.photoCount}/3 photos",
                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${insp.checklistCompleted}/7 checks",
                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = insp.inspectionDate,
                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                            color = SlateMuted
                        )
                    }

                    LinearProgressIndicator(
                        progress = { (insp.checklistCompleted / 7f).coerceIn(0f, 1f) },
                        color = when (st) {
                            RestorationStatus.PASSED, RestorationStatus.REINSPECTION_COMPLETED -> SuccessGreen
                            RestorationStatus.DEFECTS_IDENTIFIED, RestorationStatus.REWORK_REQUIRED -> CriticalRed
                            else -> TealAccent
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )

                    if (insp.surfaceCracks.isNotBlank() || insp.unevenPatches.isNotBlank() ||
                        insp.exposedDebris.isNotBlank() || insp.missingFinishing.isNotBlank() ||
                        insp.beforeAfterDiff.isNotBlank()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                if (insp.surfaceCracks.isNotBlank()) AiFindingRow("Cracks", insp.surfaceCracks)
                                if (insp.unevenPatches.isNotBlank()) AiFindingRow("Patches", insp.unevenPatches)
                                if (insp.exposedDebris.isNotBlank()) AiFindingRow("Debris", insp.exposedDebris)
                                if (insp.missingFinishing.isNotBlank()) AiFindingRow("Finishing", insp.missingFinishing)
                                if (insp.beforeAfterDiff.isNotBlank()) AiFindingRow("Diff", insp.beforeAfterDiff)
                            }
                        }
                    }

                    if (insp.defectsNotes.isNotBlank()) {
                        Text(
                            "${insp.inspectorName}: ${insp.defectsNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Citizen Rating action is strictly for Citizen / Guest view (hidden for BMC, Utility, Auditor & Traffic Police)
                    if (isReadOnly) {
                        val linkedProposal = remember(data.proposals, insp) {
                            data.proposals.firstOrNull { it.id == insp.proposalId || it.proposalCode == insp.proposalId }
                                ?: data.proposals.firstOrNull { it.roadId == insp.roadId }
                                ?: WorkProposal(
                                    id = insp.proposalId.ifBlank { insp.inspectionCode },
                                    proposalCode = insp.inspectionCode,
                                    projectName = insp.projectName,
                                    agencyName = "BMC Roads & Utilities",
                                    roadId = insp.roadId,
                                    roadName = insp.roadName,
                                    contractorName = insp.contractorName
                                )
                        }
                        val linkedContract = remember(data.contracts, linkedProposal, insp) {
                            data.contracts.firstOrNull {
                                it.projectId == linkedProposal.id || it.roadId == insp.roadId
                            }
                        }
                        val tenderMakerName = linkedContract?.awardingOrg?.ifBlank { linkedProposal.agencyName }
                            ?: linkedProposal.agencyName
                        val companyName = linkedContract?.contractorName?.ifBlank { insp.contractorName }
                            ?: insp.contractorName.ifBlank { linkedProposal.contractorName }
                        val cardRatings = remember(data.citizenRatings, linkedProposal, insp) {
                            data.citizenRatings.filter {
                                it.proposalId == linkedProposal.id ||
                                    it.proposalCode == linkedProposal.proposalCode ||
                                    it.roadId == insp.roadId
                            }
                        }
                        val cardCitizenAvg = remember(cardRatings) {
                            if (cardRatings.isNotEmpty()) cardRatings.map { it.averageOutOfFive }.average() else 0.0
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (cardRatings.isNotEmpty()) {
                                Surface(
                                    color = ratingToneColor(cardCitizenAvg).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, ratingToneColor(cardCitizenAvg).copy(alpha = 0.45f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Citizen ${"%.1f".format(cardCitizenAvg)}/5 (${cardRatings.size})",
                                            style = MonoCodeStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Not yet rated by citizens",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = {
                                    if (isGuestMode) {
                                        onRequestSignIn?.invoke()
                                    } else {
                                        onRateProjectClick(linkedProposal, tenderMakerName, companyName)
                                    }
                                },
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("rate_project_btn_${insp.inspectionCode}")
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (isGuestMode) "Sign In to Rate" else "Rate", maxLines = 1)
                            }
                        }
                    }

                    if (!isReadOnly && viewModel != null) {
                        OutlinedButton(
                            onClick = { onInspectClick(insp, null) },
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("inspect_action_${insp.inspectionCode}")
                        ) {
                            Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (insp.isVerified) "Update Verification / Reinspect" else "Inspect & Score")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoEvidenceTile(
    label: String,
    uri: Uri?,
    fallbackRes: Int,
    hasSavedTag: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onPick: () -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            if (uri != null || hasSavedTag) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "$label uploaded",
                    tint = SuccessGreen,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Surface(
            onClick = onPick,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(1.dp, if (uri != null) TealAccent else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                if (uri != null) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "$label photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = "$label photo placeholder",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        if (uri != null) "Change" else "Upload",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AiFindingRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QualityKpiCell(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                value,
                style = MonoCodeStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = tint
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

private fun scoreColor(score: Int): Color = when {
    score >= 80 -> SuccessGreen
    score >= 60 -> WarningAmber
    score > 0 -> CriticalRed
    else -> SlateMuted
}

private fun shortStatusLabel(status: RestorationStatus): String = when (status) {
    RestorationStatus.PENDING_INSPECTION -> "Pending"
    RestorationStatus.PASSED -> "Passed"
    RestorationStatus.DEFECTS_IDENTIFIED -> "Defects"
    RestorationStatus.REWORK_REQUIRED -> "Rework"
    RestorationStatus.REINSPECTION_COMPLETED -> "Reinspected"
}

private fun decodeBitmapOrFallback(context: Context, uri: Uri?, fallbackRes: Int): Bitmap? {
    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
    return try {
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } else {
            BitmapFactory.decodeResource(context.resources, fallbackRes, opts)
        }
    } catch (_: Exception) {
        BitmapFactory.decodeResource(context.resources, fallbackRes, opts)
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(title = "Active (${activeProjects.size})")
        }

        items(activeProjects.take(6), key = { it.id }) { prop ->
            val gap = prop.reportedProgressPct - prop.verifiedProgressPct
            val hasGap = gap >= 15
            val stageName = EXECUTION_STAGES.getOrElse(prop.executionStage - 1) { EXECUTION_STAGES.first() }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, if (hasGap) CriticalRed else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    if (hasGap) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(CriticalRed)
                        )
                    }
                    Column(modifier = Modifier.weight(1f).padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("${prop.proposalCode} · ${prop.roadId}", style = MonoCodeStyle, color = InfraBlue)
                            StatusBadge(prop.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(prop.projectName, style = MaterialTheme.typography.titleSmall)
                        Text("${prop.executionStage}/12 · $stageName", style = MaterialTheme.typography.bodySmall, color = TealAccent, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Rep ${prop.reportedProgressPct}%", style = MonoCodeStyle)
                            Text("Ver ${prop.verifiedProgressPct}%", style = MonoCodeStyle, color = SuccessGreen)
                            if (hasGap) {
                                Text("GAP +$gap%", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = CriticalRed)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (data.activeRole != UserRole.CITIZEN) {
                            OutlinedButton(
                                onClick = { onLogProgressClick(prop) },
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("log_progress_${prop.proposalCode}")
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Log Progress")
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Logs (${data.progressReports.size})")
        }
        items(data.progressReports, key = { it.id }) { log ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${log.roadId} · ${log.reportDate}", style = MonoCodeStyle, color = InfraBlue)
                        Text("${log.reportedPct}% / ${log.verifiedPct}%", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = if (log.reportedPct - log.verifiedPct >= 15) CriticalRed else SuccessGreen)
                    }
                    Text(log.projectName, style = MaterialTheme.typography.titleSmall)
                    Text(log.workSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${log.gpsTag} · ${log.evidenceTag}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    val logPhoto by produceState<Bitmap?>(initialValue = null, key1 = log.photoBase64) {
                        value = ImageEncodingHelper.decodeBase64ToBitmapAsync(log.photoBase64)
                    }
                    logPhoto?.let { bmp ->
                        Spacer(Modifier.height(6.dp))
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Site progress photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = DeepNavy,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    Text("REI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("REI = Digs ÷ km", style = MonoCodeStyle, color = Color(0xFF38BDF8))
                }
            }
        }

        item { SectionHeader(title = "By Ward") }
        items(data.wardReiMetrics) { ward ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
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
                        Text("${ward.totalExcavations} digs · ${ward.roadCount} roads · ${"%.1f".format(ward.totalKm)} km", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                    StatusBadge("REI ${"%.2f".format(ward.rei)}")
                }
            }
        }

        item { SectionHeader(title = "Top Roads") }
        items(topRoads, key = { it.roadCode }) { road ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, if (road.reiScore >= 2.2) CriticalRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${road.roadCode} · ${road.ward}", style = MonoCodeStyle, color = InfraBlue)
                        Text(road.name, style = MaterialTheme.typography.titleSmall)
                        Text("${road.excavationCount} digs / ${road.lengthKm} km", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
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
    onSubmit: (Int, Int, Int, String, String, String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stageSlider by remember { mutableFloatStateOf(proposal.executionStage.toFloat()) }
    var reportedSlider by remember { mutableFloatStateOf(proposal.reportedProgressPct.coerceAtLeast(10).toFloat()) }
    var verifiedSlider by remember { mutableFloatStateOf(proposal.verifiedProgressPct.toFloat()) }
    var summary by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("120m completed") }
    var labour by remember { mutableStateOf("16 crew, 1 excavator, 1 compactor") }
    var issues by remember { mutableStateOf("None") }
    var pickedPhotoTag by remember { mutableStateOf("Attach Photo") }
    var pickedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pickedPhotoBase64 by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = ImageEncodingHelper.decodeSampledBitmapFromUriAsync(context, uri)
                if (bmp != null) {
                    pickedBitmap = bmp
                    pickedPhotoTag = uri.lastPathSegment?.take(80) ?: "progress_${System.currentTimeMillis()}.jpg"
                    pickedPhotoBase64 = ImageEncodingHelper.encodeBitmapToBase64Async(bmp)
                } else {
                    pickedPhotoTag = "Photo (${uri.lastPathSegment ?: "attached"})"
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("Log Progress · ${proposal.proposalCode}", style = MaterialTheme.typography.titleLarge)
            Text(proposal.projectName, style = MaterialTheme.typography.bodySmall, color = SlateMuted)

            val stageInt = stageSlider.toInt().coerceIn(1, 12)
            Text("Stage $stageInt: ${EXECUTION_STAGES[stageInt - 1]}", style = MaterialTheme.typography.labelLarge, color = InfraBlue)
            Slider(value = stageSlider, onValueChange = { stageSlider = it }, valueRange = 1f..12f, steps = 10)

            Text("Reported: ${reportedSlider.toInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(value = reportedSlider, onValueChange = { reportedSlider = it }, valueRange = 0f..100f)

            Text("Verified: ${verifiedSlider.toInt()}%", style = MaterialTheme.typography.labelLarge, color = TealAccent)
            Slider(value = verifiedSlider, onValueChange = { verifiedSlider = it }, valueRange = 0f..100f)

            if (reportedSlider.toInt() - verifiedSlider.toInt() >= 15) {
                Surface(
                    color = CriticalRedContainer,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, CriticalRed.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "GAP +${reportedSlider.toInt() - verifiedSlider.toInt()}% · Triggers audit alert",
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = CriticalRed,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Work Done *") },
                minLines = 2,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity") }, singleLine = true, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = labour, onValueChange = { labour = it }, label = { Text("Crew / Equipment") }, singleLine = true, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = issues, onValueChange = { issues = it }, label = { Text("Issues") }, singleLine = true, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth())

            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (pickedPhotoBase64.isNotBlank()) "Photo Ready (Firebase)" else pickedPhotoTag)
            }

            pickedBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Selected progress photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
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
                        if (pickedPhotoBase64.isNotBlank()) "Firebase Photo" else pickedPhotoTag,
                        if (pickedPhotoBase64.isNotBlank()) pickedPhotoTag else "",
                        pickedPhotoBase64
                    )
                },
                enabled = summary.trim().length >= 3,
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (LocalIsDarkTheme.current) Color(0xFF0284C7) else InfraBlue,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_progress_confirm_btn")
            ) {
                Text("Submit", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
