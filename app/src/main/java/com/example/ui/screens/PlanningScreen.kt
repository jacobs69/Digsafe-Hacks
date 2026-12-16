package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
                    containerColor = InfraBlue,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.AddTask, contentDescription = "Propose Plan") },
                    text = { Text("Propose Plan") },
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
                            text = "Scheduled Western Line Works (${publicProposals.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeepNavy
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
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Sign in as Company or BMC to Submit / Approve Plans")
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
                                        title = "No Active Overlaps",
                                        subtitle = "All Western Line proposals are cleanly separated."
                                    )
                                }
                            } else {
                                items(data.conflicts, key = { it.conflictId }) { conflict ->
                                    val alreadyHasPlan = data.jointPlans.any { it.roadId == conflict.roadId }
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.2.dp, CriticalRed.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("conflict_card_${conflict.roadId}")
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = conflict.roadName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = DeepNavy,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                StatusBadge("${conflict.proposalIds.size} PLANS")
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${conflict.agencies.joinToString(" + ")} • ${conflict.dateWindow}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateMuted
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Button(
                                                onClick = {
                                                    viewModel?.createJointPlanFromConflict(conflict)
                                                    selectedTab = 2
                                                },
                                                enabled = !alreadyHasPlan,
                                                colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(46.dp)
                                                    .testTag("create_joint_plan_${conflict.roadId}")
                                            ) {
                                                Icon(Icons.Default.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (alreadyHasPlan) "Combined in Joint Tab" else "Combine into 1 Joint Plan")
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
                                        title = "No Joint Plans Yet",
                                        subtitle = "Go to Overlaps to merge competing company plans into one dig."
                                    )
                                }
                            } else {
                                items(data.jointPlans, key = { it.id }) { plan ->
                                    val linkedProposals = data.proposals.filter { it.id in plan.proposalIds || it.roadId == plan.roadId }
                                    val phases = remember(linkedProposals) { DigSafeEngines.buildGanttPhases(linkedProposals) }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, InfraBlue.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("joint_plan_card_${plan.planCode}")
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(plan.roadName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DeepNavy, modifier = Modifier.weight(1f))
                                                StatusBadge(plan.status)
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(color = SuccessGreenContainer, shape = RoundedCornerShape(6.dp)) {
                                                    Text(
                                                        text = "Saves ${plan.daysSaved} Days",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = SuccessGreen,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Surface(color = GovSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                                                    Text(
                                                        text = "${plan.coordinatedDays}d combined",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = SlateInk,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            if (phases.isNotEmpty()) {
                                                Spacer(Modifier.height(10.dp))
                                                JointGanttChart(phases = phases)
                                            }
                                            if (isBmc && plan.status != "APPROVED") {
                                                Spacer(Modifier.height(12.dp))
                                                Button(
                                                    onClick = { viewModel?.approveJointPlan(plan) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("approve_joint_plan_${plan.planCode}")
                                                ) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("BMC Approve & Post to Citizens")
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
            StepDot("1", "Company + Docs", activeStep >= 1, activeStep == 1)
            StepDivider(activeStep >= 2)
            StepDot("2", "BMC Review", activeStep >= 2, activeStep == 2)
            StepDivider(activeStep >= 3)
            StepDot("3", "Live to Citizens", activeStep >= 3, activeStep == 3)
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
            color = if (current) DeepNavy else SlateMuted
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (proposal.status == "CONFLICT_DETECTED") CriticalRed.copy(alpha = 0.45f) else SlateBorder
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("proposal_card_${proposal.proposalCode}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                color = DeepNavy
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
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("bmc_approve_proposal_${proposal.proposalCode}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("BMC Approve & Post to Citizens")
                }
            }
        }
    }
}

@Composable
private fun EmptyWorkflowCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TealAccent, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = DeepNavy)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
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
    var step by remember { mutableIntStateOf(1) }
    var projectName by remember { mutableStateOf("") }
    var agencyName by remember { mutableStateOf(defaultAgency.replace(" (Demo)", "")) }
    var selectedRoad by remember { mutableStateOf(roads.first()) }
    var roadExpanded by remember { mutableStateOf(false) }
    var selectedCat by remember { mutableStateOf(UtilityCategory.WATER) }
    var startDate by remember { mutableStateOf("2026-12-26") }
    var endDate by remember { mutableStateOf("2027-01-12") }
    var lengthStr by remember { mutableStateOf("400") }
    var depthStr by remember { mutableStateOf("1.6") }
    var costLakhsStr by remember { mutableStateOf("65") }

    // Mandatory Pre-Plan Documentation Checklist State
    val checkedDocs = remember { mutableStateListOf(false, false, false, false, false) }
    var permitRefId by remember { mutableStateOf("BMC-DOC-2026-") }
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
                    text = if (step == 1) "Step 1 of 2 • Pipeline Plan" else "Step 2 of 2 • Pre-Plan Docs",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = DeepNavy
                )
                StatusBadge(if (step == 1) "PLAN DETAILS" else "$docsCompleted/5 DOCS")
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
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = roadExpanded,
                    onExpandedChange = { roadExpanded = !roadExpanded }
                ) {
                    OutlinedTextField(
                        value = "${selectedRoad.ward} — ${selectedRoad.name}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Western Line Road") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roadExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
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

                // Utility Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    UtilityCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = {
                                selectedCat = cat
                                depthStr = cat.defaultDepthM.toString()
                            },
                            label = { Text(cat.name.take(5), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lengthStr,
                        onValueChange = { lengthStr = it },
                        label = { Text("Length (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = depthStr,
                        onValueChange = { depthStr = it },
                        label = { Text("Depth (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = costLakhsStr,
                        onValueChange = { costLakhsStr = it },
                        label = { Text("Est. (₹ L)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = { step = 2 },
                    enabled = projectName.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("proposal_next_docs_btn")
                ) {
                    Text("Next: Complete Pre-Plan Docs")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Surface(
                    color = InfraBlueLight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Default.FactCheck, contentDescription = null, tint = InfraBlue, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Confirm all 5 mandatory pre-plan documents before sending to BMC.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepNavy
                        )
                    }
                }

                PRE_PLAN_DOCUMENTS.forEachIndexed { idx, docLabel ->
                    Surface(
                        color = if (checkedDocs[idx]) SuccessGreenContainer.copy(alpha = 0.6f) else GovSurfaceVariant,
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
                                color = DeepNavy
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = permitRefId,
                        onValueChange = { permitRefId = it },
                        label = { Text("Document Ref / NOC No.") },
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
                            val docSummary = "DOCS [5/5] Ref: ${permitRefId.trim()} | Contact: ${supervisorPhone.ifBlank { "On File" }} | All 5 BMC pre-plan docs verified"
                            onSubmit(
                                projectName.trim(),
                                "${selectedCat.label} work on ${selectedRoad.name}",
                                selectedCat,
                                agencyName.trim(),
                                selectedRoad,
                                startDate.trim(),
                                endDate.trim(),
                                18,
                                lengthStr.toDoubleOrNull() ?: 350.0,
                                1.4,
                                depthStr.toDoubleOrNull() ?: selectedCat.defaultDepthM,
                                contractors.firstOrNull(),
                                (costLakhsStr.toDoubleOrNull() ?: 60.0) * 100_000.0,
                                docSummary
                            )
                        },
                        enabled = allDocsReady,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(50.dp)
                            .testTag("submit_proposal_confirm_btn")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Submit to BMC")
                    }
                }
            }
        }
    }
}
