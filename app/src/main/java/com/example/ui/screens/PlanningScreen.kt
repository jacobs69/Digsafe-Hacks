package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeViewModel
import com.example.viewmodel.DigSafeWorkspaceData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private val PRE_PLAN_DOCUMENTS = listOf(
    "Trench GIS Layout & Depth Map",
    "Traffic Diversion & Barricade Safety Plan",
    "Underground Utility Clearance NOC",
    "Road Restoration Bond & GST Certificate",
    "Site Engineer & Emergency Contact Sheet"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanningScreen(
    data: DigSafeWorkspaceData,
    viewModel: DigSafeViewModel?,
    isGuestMode: Boolean = false,
    onRequestSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewProposalSheet by remember { mutableStateOf(false) }

    val isCitizenOrGuest = isGuestMode || data.activeRole == UserRole.CITIZEN
    val isBmc = !isGuestMode && data.activeRole in listOf(UserRole.MUNICIPAL_AUTHORITY, UserRole.SUPER_ADMIN)
    val canPropose = !isGuestMode && data.activeRole != UserRole.CITIZEN

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (canPropose && viewModel != null) {
                ExtendedFloatingActionButton(
                    onClick = { showNewProposalSheet = true },
                    containerColor = if (LocalIsDarkTheme.current) BentoVolt else BentoInk,
                    contentColor = if (LocalIsDarkTheme.current) BentoInk else BentoWhite,
                    shape = RoundedCornerShape(50),
                    icon = { Icon(Icons.Default.Add, contentDescription = "New Plan") },
                    text = { Text("New Plan", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("fab_new_proposal")
                )
            }
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("planning_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact Visual 3-Step Workflow Strip
            WorkflowStepperHeader(activeStep = when {
                isCitizenOrGuest -> 3
                isBmc -> 2
                else -> 1
            })

            if (isCitizenOrGuest) {
                // Clean Citizen/Guest Schedule View (no internal clutter)
                val publicProposals = data.proposals.filter { it.status != "REJECTED" }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "SCHEDULE (${publicProposals.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(publicProposals, key = { it.id }) { prop ->
                        CompactProposalCard(
                            proposal = prop,
                            showBmcApprove = false,
                            onApprove = {}
                        )
                    }
                    if (isGuestMode) {
                        item {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = onRequestSignIn,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Sign In · Company / BMC")
                            }
                        }
                    }
                }
            } else {
                // Clean 3-Tab Bifurcation for Companies & BMC
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Plans (${data.proposals.size})") },
                        modifier = Modifier.testTag("planning_tab_proposals")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Overlaps (${data.conflicts.size})") },
                        modifier = Modifier.testTag("planning_tab_conflicts")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Joint (${data.jointPlans.size})") },
                        modifier = Modifier.testTag("planning_tab_joint")
                    )
                }

                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(data.proposals, key = { it.id }) { prop ->
                                val canDirectApprove = isBmc && prop.status in listOf("SUBMITTED", "CONFLICT_DETECTED", "IN_COORDINATION")
                                CompactProposalCard(
                                    proposal = prop,
                                    showBmcApprove = canDirectApprove,
                                    onApprove = { viewModel?.approveProposal(prop) }
                                )
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (data.conflicts.isEmpty()) {
                                item {
                                    EmptyWorkflowCard(
                                        icon = Icons.Default.Verified,
                                        title = "No overlaps",
                                        subtitle = "All routes separated."
                                    )
                                }
                            } else {
                                items(data.conflicts, key = { it.conflictId }) { conflict ->
                                    val alreadyHasPlan = data.jointPlans.any { it.roadId == conflict.roadId }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (LocalIsDarkTheme.current) BentoPink.copy(alpha = 0.6f) else CriticalRed.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("conflict_card_${conflict.roadId}")
                                    ) {
                                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                            Box(
                                                modifier = Modifier
                                                    .width(5.dp)
                                                    .fillMaxHeight()
                                                    .background(if (LocalIsDarkTheme.current) BentoPink else CriticalRed)
                                            )
                                            Column(modifier = Modifier.padding(12.dp).weight(1f)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = conflict.roadName,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    StatusBadge("${conflict.proposalIds.size} PLANS")
                                                }
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = "${conflict.agencies.joinToString(" + ")} · ${conflict.dateWindow}",
                                                    style = MonoCodeStyle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Button(
                                                    onClick = {
                                                        viewModel?.createJointPlanFromConflict(conflict)
                                                        selectedTab = 2
                                                    },
                                                    enabled = !alreadyHasPlan,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (LocalIsDarkTheme.current) Color(0xFF0284C7) else InfraBlue,
                                                        contentColor = Color.White,
                                                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(44.dp)
                                                        .testTag("create_joint_plan_${conflict.roadId}")
                                                ) {
                                                    Text(if (alreadyHasPlan) "Combined" else "Combine Plans")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (data.jointPlans.isEmpty()) {
                                item {
                                    EmptyWorkflowCard(
                                        icon = Icons.Default.EventAvailable,
                                        title = "No joint plans",
                                        subtitle = "Combine overlaps first."
                                    )
                                }
                            } else {
                                items(data.jointPlans, key = { it.id }) { plan ->
                                    val linkedProposals = data.proposals.filter { it.id in plan.proposalIds || it.roadId == plan.roadId }
                                    val phases = remember(linkedProposals) { DigSafeEngines.buildGanttPhases(linkedProposals) }

                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("joint_plan_card_${plan.planCode}")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(plan.roadName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                                StatusBadge(plan.status)
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(color = SuccessGreenContainer, shape = RoundedCornerShape(3.dp)) {
                                                    Text(
                                                        text = "-${plan.daysSaved}d saved",
                                                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                                        color = SuccessGreen,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(3.dp)) {
                                                    Text(
                                                        text = "${plan.coordinatedDays}d total",
                                                        style = MonoCodeStyle,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            if (phases.isNotEmpty()) {
                                                Spacer(Modifier.height(10.dp))
                                                JointGanttChart(phases = phases)
                                            }
                                            if (isBmc && plan.status != "APPROVED") {
                                                Spacer(Modifier.height(10.dp))
                                                Button(
                                                    onClick = { viewModel?.approveJointPlan(plan) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = SuccessGreen,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(46.dp)
                                                        .testTag("approve_joint_plan_${plan.planCode}")
                                                ) {
                                                    Text("Approve & Post")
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
        }
    }

    if (showNewProposalSheet && viewModel != null && data.roads.isNotEmpty()) {
        ProposePlanWithDocsSheet(
            roads = data.roads,
            contractors = data.contractors,
            defaultAgency = data.activeRole.defaultOrganisation,
            onDismiss = { showNewProposalSheet = false },
            onSubmit = { name, desc, cat, agency, road, start, end, days, l, w, d, cont, cost, docSummary ->
                viewModel.submitProposal(
                    projectName = name,
                    description = desc,
                    utilityCategory = cat,
                    agencyName = agency,
                    road = road,
                    startDate = start,
                    endDate = end,
                    durationDays = days,
                    lengthM = l,
                    widthM = w,
                    depthM = d,
                    contractor = cont,
                    estimatedCostInr = cost,
                    technicalSpecs = docSummary
                )
                showNewProposalSheet = false
            }
        )
    }
}

@Composable
private fun WorkflowStepperHeader(activeStep: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            StepDot("1", "Docs", activeStep >= 1, activeStep == 1)
            StepDivider(activeStep >= 2)
            StepDot("2", "BMC", activeStep >= 2, activeStep == 2)
            StepDivider(activeStep >= 3)
            StepDot("3", "Live", activeStep >= 3, activeStep == 3)
        }
    }
}

@Composable
private fun StepDot(num: String, label: String, completed: Boolean, current: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    when {
                        current -> InfraBlue
                        completed -> SuccessGreen
                        else -> SlateBorder
                    }
                )
        ) {
            Text(
                text = num,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (completed || current) Color.White else SlateMuted
            )
        }
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (current) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RowScope.StepDivider(active: Boolean) {
    Box(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 6.dp)
            .height(2.dp)
            .background(if (active) SuccessGreen else SlateBorder)
    )
}

@Composable
private fun CompactProposalCard(
    proposal: WorkProposal,
    showBmcApprove: Boolean,
    onApprove: () -> Unit
) {
    val docsVerified = proposal.technicalSpecs.contains("DOCS", ignoreCase = true)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (proposal.status == "CONFLICT_DETECTED") {
                if (LocalIsDarkTheme.current) BentoPink.copy(alpha = 0.65f) else CriticalRed.copy(alpha = 0.55f)
            } else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("proposal_card_${proposal.proposalCode}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    UtilityPill(proposal.utilityCategory)
                    if (docsVerified) {
                        Surface(color = SuccessGreenContainer, shape = RoundedCornerShape(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Docs 5/5", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SuccessGreen)
                            }
                        }
                    }
                }
                StatusBadge(proposal.status)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = proposal.projectName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${proposal.roadName} • ${proposal.agencyName}",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${IndianFormatters.formatIsoToIndianDate(proposal.startDate)} → ${IndianFormatters.formatIsoToIndianDate(proposal.endDate)}",
                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                    color = SlateInk
                )
                Text(
                    text = "${proposal.lengthM.toInt()}m • ${proposal.depthM}m deep",
                    style = MonoCodeStyle.copy(fontSize = 11.sp),
                    color = SlateMuted
                )
            }
            if (showBmcApprove) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuccessGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("bmc_approve_proposal_${proposal.proposalCode}")
                ) {
                    Text("Approve & Post")
                }
            }
        }
    }
}

@Composable
private fun EmptyWorkflowCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TealAccent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Clean 2-Step Mobile Sheet:
 * Step 1: Fill Pipeline Plan (Road, Utility, Dates, Dimensions)
 * Step 2: Mandatory Pre-Plan Documentation Checklist (5 required docs + Ref ID) before sharing with BMC
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProposePlanWithDocsSheet(
    roads: List<RoadSegment>,
    contractors: List<ContractorProfile>,
    defaultAgency: String,
    onDismiss: () -> Unit,
    onSubmit: (
        String, String, UtilityCategory, String, RoadSegment,
        String, String, Int, Double, Double, Double,
        ContractorProfile?, Double, String
    ) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var step by remember { mutableIntStateOf(1) }
    var projectName by remember { mutableStateOf("") }
    var agencyName by remember { mutableStateOf("") }
    var selectedRoad by remember { mutableStateOf<RoadSegment?>(null) }
    var roadExpanded by remember { mutableStateOf(false) }
    var selectedCat by remember { mutableStateOf(UtilityCategory.WATER) }
    var startDateMillis by remember { mutableStateOf<Long?>(null) }
    var endDateMillis by remember { mutableStateOf<Long?>(null) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var lengthStr by remember { mutableStateOf("") }
    var depthStr by remember { mutableStateOf("") }
    var costLakhsStr by remember { mutableStateOf("") }

    val startDate = remember(startDateMillis) { startDateMillis?.let(::formatUtcMillisToIso).orEmpty() }
    val endDate = remember(endDateMillis) { endDateMillis?.let(::formatUtcMillisToIso).orEmpty() }
    val computedDays = remember(startDateMillis, endDateMillis) {
        val s = startDateMillis
        val e = endDateMillis
        if (s != null && e != null && e >= s) {
            (TimeUnit.MILLISECONDS.toDays(e - s) + 1L).toInt().coerceAtLeast(1)
        } else 0
    }

    val lengthVal = lengthStr.trim().toDoubleOrNull()
    val depthVal = depthStr.trim().toDoubleOrNull()
    val costVal = costLakhsStr.trim().toDoubleOrNull()
    val dateRangeValid = startDateMillis != null && endDateMillis != null && endDateMillis!! >= startDateMillis!!
    val isStep1Valid = projectName.trim().length >= 3 &&
        agencyName.trim().length >= 2 &&
        selectedRoad != null &&
        dateRangeValid &&
        lengthVal != null && lengthVal > 0.0 &&
        depthVal != null && depthVal > 0.0 &&
        costVal != null && costVal > 0.0

    val step1Hint = when {
        projectName.trim().length < 3 -> "Enter a work title (min 3 characters)"
        agencyName.trim().length < 2 -> "Enter company or agency name"
        selectedRoad == null -> "Select a road"
        startDateMillis == null -> "Pick a start date from calendar"
        endDateMillis == null -> "Pick an end date from calendar"
        endDateMillis!! < startDateMillis!! -> "End date must be on or after start date"
        lengthVal == null || lengthVal <= 0.0 -> "Enter trench length (m)"
        depthVal == null || depthVal <= 0.0 -> "Enter trench depth (m)"
        costVal == null || costVal <= 0.0 -> "Enter estimated cost (₹ L)"
        else -> null
    }

    // Mandatory Pre-Plan Documentation Checklist State
    val checkedDocs = remember { mutableStateListOf(false, false, false, false, false) }
    var permitRefId by remember { mutableStateOf("") }
    var supervisorPhone by remember { mutableStateOf("") }

    val docsCompleted = checkedDocs.count { it }
    val allDocsReady = docsCompleted == PRE_PLAN_DOCUMENTS.size && permitRefId.trim().length >= 5

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (step == 1) "1/2 · PLAN" else "2/2 · DOCS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusBadge(if (step == 1) "DETAILS" else "$docsCompleted/5")
            }

            if (step == 1) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Work Title") },
                    placeholder = { Text("e.g., 11kV Cable Ducting near Bandra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proposal_name_input")
                )

                OutlinedTextField(
                    value = agencyName,
                    onValueChange = { agencyName = it },
                    label = { Text("Company / Agency Name") },
                    placeholder = { Text(defaultAgency.replace(" (Demo)", "")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proposal_agency_input")
                )

                ExposedDropdownMenuBox(
                    expanded = roadExpanded,
                    onExpandedChange = { roadExpanded = !roadExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedRoad?.let { "${it.ward} — ${it.name}" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Road / Corridor") },
                        placeholder = { Text("Select road") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roadExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth().testTag("proposal_road_selector")
                    )
                    ExposedDropdownMenu(
                        expanded = roadExpanded,
                        onDismissRequest = { roadExpanded = false }
                    ) {
                        roads.forEach { r ->
                            DropdownMenuItem(
                                text = { Text("${r.ward} • ${r.name}") },
                                onClick = {
                                    selectedRoad = r
                                    roadExpanded = false
                                }
                            )
                        }
                    }
                }

                // Utility Chips (clean short labels, horizontally scrollable so text never clips)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    UtilityCategory.entries.forEach { cat ->
                        val chipLabel = when (cat) {
                            UtilityCategory.WATER -> "Water"
                            UtilityCategory.ELECTRICITY -> "Power"
                            UtilityCategory.TELECOM -> "Fibre"
                            UtilityCategory.GAS -> "Gas"
                            UtilityCategory.SEWERAGE -> "Sewer"
                        }
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                // Calendar Date Pickers (read-only clickable fields)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = if (startDate.isNotBlank()) IndianFormatters.formatIsoToIndianDate(startDate) else "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Start Date") },
                            placeholder = { Text("Pick date") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "Pick start date",
                                    tint = if (isDark) Color(0xFF38BDF8) else InfraBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("proposal_start_date_field")
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { showStartPicker = true }
                                .testTag("proposal_start_date_picker_btn")
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = if (endDate.isNotBlank()) IndianFormatters.formatIsoToIndianDate(endDate) else "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("End Date") },
                            placeholder = { Text("Pick date") },
                            isError = startDateMillis != null && endDateMillis != null && endDateMillis!! < startDateMillis!!,
                            trailingIcon = {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "Pick end date",
                                    tint = if (isDark) Color(0xFF38BDF8) else InfraBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("proposal_end_date_field")
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { showEndPicker = true }
                                .testTag("proposal_end_date_picker_btn")
                        )
                    }
                }

                if (computedDays > 0) {
                    Text(
                        text = "Duration: $computedDays ${if (computedDays == 1) "day" else "days"}",
                        style = MonoCodeStyle,
                        color = if (isDark) Color(0xFF2DD4BF) else TealAccent
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lengthStr,
                        onValueChange = { lengthStr = it },
                        label = { Text("Length (m)") },
                        placeholder = { Text("e.g., 400") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("proposal_length_input")
                    )
                    OutlinedTextField(
                        value = depthStr,
                        onValueChange = { depthStr = it },
                        label = { Text("Depth (m)") },
                        placeholder = { Text("${selectedCat.defaultDepthM}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("proposal_depth_input")
                    )
                    OutlinedTextField(
                        value = costLakhsStr,
                        onValueChange = { costLakhsStr = it },
                        label = { Text("Est. (₹ L)") },
                        placeholder = { Text("e.g., 65") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("proposal_cost_input")
                    )
                }

                if (step1Hint != null) {
                    Text(
                        text = step1Hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (startDateMillis != null && endDateMillis != null && endDateMillis!! < startDateMillis!!) {
                            CriticalRed
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Button(
                    onClick = { step = 2 },
                    enabled = isStep1Valid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF0284C7) else InfraBlue,
                        contentColor = Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("proposal_next_docs_btn")
                ) {
                    Text("Next: Docs", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Check all 5 docs to submit.",
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                PRE_PLAN_DOCUMENTS.forEachIndexed { idx, docLabel ->
                    Surface(
                        color = if (checkedDocs[idx]) SuccessGreenContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checkedDocs[idx] = !checkedDocs[idx] }
                            .testTag("preplan_doc_check_$idx")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Checkbox(
                                checked = checkedDocs[idx],
                                onCheckedChange = { checkedDocs[idx] = it }
                            )
                            Text(
                                text = docLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = permitRefId,
                        onValueChange = { permitRefId = it },
                        label = { Text("Document Ref / NOC No.") },
                        placeholder = { Text("e.g., BMC-DOC-2026-041") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f).testTag("preplan_ref_input")
                    )
                    OutlinedTextField(
                        value = supervisorPhone,
                        onValueChange = { supervisorPhone = it },
                        label = { Text("Site Contact") },
                        placeholder = { Text("98XXXXXXXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { step = 1 },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Back")
                    }
                    Button(
                        onClick = {
                            val road = selectedRoad ?: return@Button
                            val docSummary = "DOCS [5/5] Ref: ${permitRefId.trim()} | Contact: ${supervisorPhone.ifBlank { "On File" }} | All 5 BMC pre-plan docs verified"
                            onSubmit(
                                projectName.trim(),
                                "${selectedCat.label} work on ${road.name}",
                                selectedCat,
                                agencyName.trim(),
                                road,
                                startDate.trim(),
                                endDate.trim(),
                                computedDays.coerceAtLeast(1),
                                lengthVal ?: 0.0,
                                1.4,
                                depthVal ?: selectedCat.defaultDepthM,
                                contractors.firstOrNull(),
                                (costVal ?: 0.0) * 100_000.0,
                                docSummary
                            )
                        },
                        enabled = allDocsReady && selectedRoad != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(50.dp)
                            .testTag("submit_proposal_confirm_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send to BMC", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showStartPicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = startDateMillis)
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            startDateMillis = picked
                            if (endDateMillis != null && endDateMillis!! < picked) {
                                endDateMillis = picked
                            }
                        }
                        showStartPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDateMillis ?: startDateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            endDateMillis = picked
                        }
                        showEndPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun formatUtcMillisToIso(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return formatter.format(Date(millis))
}
