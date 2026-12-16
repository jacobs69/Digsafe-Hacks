package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeViewModel
import com.example.viewmodel.DigSafeWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractsScreen(
    data: DigSafeWorkspaceData,
    viewModel: DigSafeViewModel,
    modifier: Modifier = Modifier
) {
    if (data.activeRole == UserRole.CITIZEN) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize().padding(24.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Restricted Governance Module", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Confidential municipal contract pricing, amendments, and audit leads are restricted from Citizen view. Switch to Auditor or Municipal Authority via Demo Role Switcher to inspect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var amendmentTarget by remember { mutableStateOf<ContractRecord?>(null) }
    var alertToReview by remember { mutableStateOf<FinancialAlert?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("contracts_screen")
    ) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Anomalies (${data.financialAlerts.size})") },
                modifier = Modifier.testTag("contracts_tab_anomalies")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Contracts (${data.contracts.size})") },
                modifier = Modifier.testTag("contracts_tab_registry")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Contractors (${data.contractors.size})") },
                modifier = Modifier.testTag("contracts_tab_contractors")
            )
        }

        when (selectedTab) {
            0 -> FinancialAnomaliesTab(
                data = data,
                onReviewAlert = { alertToReview = it }
            )
            1 -> ContractRegistryTab(
                data = data,
                onAddAmendment = { amendmentTarget = it }
            )
            2 -> ContractorPerformanceTab(data = data)
        }
    }

    // Amendment Dialog
    amendmentTarget?.let { contract ->
        var amountInput by remember(contract.id) {
            mutableStateOf((contract.revisedAmountInr + 1_200_000.0).toLong().toString())
        }
        var reasonInput by remember(contract.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { amendmentTarget = null },
            title = { Text("Record Amendment • ${contract.contractCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Current Revised Value: ${IndianFormatters.formatInrCompact(contract.revisedAmountInr)} (Original: ${IndianFormatters.formatInrCompact(contract.originalAmountInr)}). History is immutable.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("New Revised Amount (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text("Amendment Justification *") },
                        placeholder = { Text("e.g., Additional trench shoring & dewatering") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newAmt = amountInput.toDoubleOrNull() ?: contract.revisedAmountInr
                        viewModel.addContractAmendment(contract, newAmt, reasonInput)
                        amendmentTarget = null
                    },
                    enabled = reasonInput.trim().length >= 3
                ) { Text("Save Amendment") }
            },
            dismissButton = {
                TextButton(onClick = { amendmentTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Auditor Review Dialog for Financial Anomalies
    alertToReview?.let { alert ->
        var auditorNotes by remember(alert.id) { mutableStateOf(alert.auditorNotes) }
        var chosenStatus by remember(alert.id) { mutableStateOf("ESCALATED") }

        AlertDialog(
            onDismissRequest = { alertToReview = null },
            title = { Text("Audit Review • ${alert.alertCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${alert.contractCode} • ${alert.contractorName}",
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = InfraBlue
                    )
                    Text(alert.reason, style = MaterialTheme.typography.bodySmall)
                    Text("Select Governance Action:", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            "UNDER_INVESTIGATION" to "Mark for Investigation",
                            "CLARIFICATION_REQUESTED" to "Request Contractor Clarification",
                            "ESCALATED" to "Escalate Discrepancy for Authorised Review",
                            "RESOLVED" to "Resolve Anomaly After Verification"
                        ).forEach { (statusKey, label) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = chosenStatus == statusKey,
                                    onClick = { chosenStatus = statusKey }
                                )
                                Text(label, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = auditorNotes,
                        onValueChange = { auditorNotes = it },
                        label = { Text("Inspection & Audit Observations") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateAnomalyStatus(alert, chosenStatus, auditorNotes)
                        alertToReview = null
                    },
                    modifier = Modifier.testTag("confirm_audit_review_btn")
                ) { Text("Record Audit Decision") }
            },
            dismissButton = {
                TextButton(onClick = { alertToReview = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FinancialAnomaliesTab(
    data: DigSafeWorkspaceData,
    onReviewAlert: (FinancialAlert) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(Icons.Default.Policy, contentDescription = null, tint = WarningAmber)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Governance Policy: Rules-based anomalies are investigation leads only — never automatic findings of wrongdoing. Authorised human audit verification is mandatory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF78350F)
                    )
                }
            }
        }

        items(data.financialAlerts, key = { it.id }) { alert ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = if (alert.severity == "HIGH") 1.5.dp else 1.dp,
                    color = if (alert.severity == "HIGH") CriticalRed.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("anomaly_card_${alert.alertCode}")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(alert.alertCode, style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = CriticalRed)
                            Text("• ${alert.contractCode}", style = MonoCodeStyle, color = InfraBlue)
                        }
                        StatusBadge(alert.reviewStatus)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = alert.flaggedMetric,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${alert.contractorName} • ${alert.roadId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(alert.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Evidence: ${alert.evidenceSummary}", style = MaterialTheme.typography.bodySmall)
                            Text("Auditor Notes: ${alert.auditorNotes}", style = MaterialTheme.typography.bodySmall, color = InfraBlue)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onReviewAlert(alert) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("review_anomaly_${alert.alertCode}")
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Inspect / Escalate / Update Review Status")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractRegistryTab(
    data: DigSafeWorkspaceData,
    onAddAmendment: (ContractRecord) -> Unit
) {
    val totalOriginal = data.contracts.sumOf { it.originalAmountInr }
    val totalRevised = data.contracts.sumOf { it.revisedAmountInr }
    val totalPaid = data.contracts.sumOf { it.paidAmountInr }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepNavy),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                ) {
                    FinSummaryMetric("Original", IndianFormatters.formatInrCompact(totalOriginal), Color(0xFF93C5FD))
                    FinSummaryMetric("Revised", IndianFormatters.formatInrCompact(totalRevised), Color(0xFFFBBF24))
                    FinSummaryMetric("Paid", IndianFormatters.formatInrCompact(totalPaid), Color(0xFF4ADE80))
                }
            }
        }

        items(data.contracts, key = { it.id }) { con ->
            val conAmendments = data.amendments.filter { it.contractId == con.id }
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
                        Text("${con.contractCode} • ${con.roadId}", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = InfraBlue)
                        StatusBadge(con.status)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(con.projectName, style = MaterialTheme.typography.titleSmall)
                    Text("${con.contractorName} • Tender ${con.tenderRef}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Orig: ${IndianFormatters.formatInrCompact(con.originalAmountInr)}", style = MonoCodeStyle)
                        Text("Rev: ${IndianFormatters.formatInrCompact(con.revisedAmountInr)}", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = if (con.variancePct > 10) CriticalRed else DeepNavy)
                        Text(
                            text = if (con.variancePct > 0) "+${"%.1f".format(con.variancePct)}%" else "0.0%",
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                            color = if (con.variancePct >= 15) CriticalRed else TealAccent
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Billed: ${IndianFormatters.formatInrCompact(con.billedAmountInr)}", style = MaterialTheme.typography.bodySmall)
                        Text("Paid: ${IndianFormatters.formatInrCompact(con.paidAmountInr)}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                        Text("Remaining: ${IndianFormatters.formatInrCompact(con.remainingBudgetInr)}", style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (con.milestoneCompletionPct / 100f).coerceIn(0f, 1f) },
                        color = InfraBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                    Text(
                        "Milestone Verified: ${con.milestoneCompletionPct}% • Amendments: ${con.amendmentCount} • Retention: ${IndianFormatters.formatInrCompact(con.retentionAmountInr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )

                    if (conAmendments.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Immutable Revision History:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                conAmendments.forEach { amd ->
                                    Text(
                                        "v${amd.versionNumber} (${amd.approvalDate}): ${IndianFormatters.formatInrCompact(amd.previousAmountInr)} → ${IndianFormatters.formatInrCompact(amd.revisedAmountInr)} — ${amd.reason}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onAddAmendment(con) },
                        modifier = Modifier.fillMaxWidth().testTag("amend_contract_${con.contractCode}")
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Log Contract Amendment")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractorPerformanceTab(data: DigSafeWorkspaceData) {
    var compareA by remember(data.contractors) { mutableStateOf(data.contractors.firstOrNull()) }
    var compareB by remember(data.contractors) { mutableStateOf(data.contractors.lastOrNull()) }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (compareA != null && compareB != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, InfraBlue.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Side-by-Side Verified Contractor Comparison", style = MaterialTheme.typography.titleSmall, color = InfraBlue)
                        Text(
                            "Computed strictly from verified project records (unverified citizen complaints never reduce official scores).",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Metric", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.2f))
                            Text(compareA!!.companyName.take(16), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(compareB!!.companyName.take(16), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        CompareRow("On-Time Rate", "${compareA!!.onTimeRatePct}%", "${compareB!!.onTimeRatePct}%")
                        CompareRow("Restoration QC", "${compareA!!.restorationAcceptancePct}%", "${compareB!!.restorationAcceptancePct}%")
                        CompareRow("Avg Delay", "${compareA!!.avgDelayDays}d", "${compareB!!.avgDelayDays}d")
                        CompareRow("Insp. Failures", "${compareA!!.inspectionFailures}", "${compareB!!.inspectionFailures}")
                        CompareRow("Docs Score", "${compareA!!.documentationScorePct}%", "${compareB!!.documentationScorePct}%")
                    }
                }
            }
        }

        items(data.contractors, key = { it.id }) { c ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.companyName, style = MaterialTheme.typography.titleSmall)
                            Text("GSTIN: ${c.gstin} • Reg: ${c.registrationNumber}", style = MonoCodeStyle.copy(fontSize = 10.sp), color = SlateMuted)
                        }
                        StatusBadge(c.verificationStatus)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("On-Time: ${c.onTimeRatePct}%", style = MonoCodeStyle, color = if (c.onTimeRatePct >= 85) SuccessGreen else WarningAmber)
                        Text("Restore QC: ${c.restorationAcceptancePct}%", style = MonoCodeStyle, color = InfraBlue)
                        Text("Fails: ${c.inspectionFailures} • Rework: ${c.reworkCount}", style = MonoCodeStyle, color = if (c.inspectionFailures >= 3) CriticalRed else SlateInk)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { compareA = c }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Compare A", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { compareB = c }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Compare B", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinSummaryMetric(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFFCBD5E1))
        Text(value, style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun CompareRow(label: String, valA: String, valB: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SlateMuted, modifier = Modifier.weight(1.2f))
        Text(valA, style = MonoCodeStyle, modifier = Modifier.weight(1f))
        Text(valB, style = MonoCodeStyle, modifier = Modifier.weight(1f))
    }
}
