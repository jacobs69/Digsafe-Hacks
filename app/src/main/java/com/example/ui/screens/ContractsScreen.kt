package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
    viewModel: DigSafeViewModel? = null,
    initialTab: Int = 0,
    isOfflineDemo: Boolean = false,
    onRequestSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (data.activeRole == UserRole.CITIZEN) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize().padding(24.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Restricted", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Official roles only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var amendmentTarget by remember { mutableStateOf<ContractRecord?>(null) }
    var alertToReview by remember { mutableStateOf<FinancialAlert?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("contracts_screen")
    ) {
        if (isOfflineDemo || viewModel == null) {
            OfflineDemoNoticeBar(
                message = "Offline Demo (${data.activeRole.badgeId}) — Read-only sample contracts & alerts.",
                actionLabel = if (onRequestSignIn != null) "SIGN IN" else null,
                onAction = onRequestSignIn
            )
        }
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
                readOnly = viewModel == null,
                onReviewAlert = { alertToReview = it }
            )
            1 -> ContractRegistryTab(
                data = data,
                readOnly = viewModel == null,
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
            shape = RoundedCornerShape(6.dp),
            title = { Text("Amend · ${contract.contractCode}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Rev: ${IndianFormatters.formatInrCompact(contract.revisedAmountInr)} (Orig: ${IndianFormatters.formatInrCompact(contract.originalAmountInr)})",
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Revised Amount (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text("Reason *") },
                        placeholder = { Text("e.g., Trench shoring") },
                        minLines = 2,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newAmt = amountInput.toDoubleOrNull() ?: contract.revisedAmountInr
                        viewModel?.addContractAmendment(contract, newAmt, reasonInput)
                        amendmentTarget = null
                    },
                    enabled = viewModel != null && reasonInput.trim().length >= 3,
                    shape = RoundedCornerShape(4.dp)
                ) { Text("Save") }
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
            shape = RoundedCornerShape(6.dp),
            title = { Text("Review · ${alert.alertCode}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${alert.contractCode} · ${alert.contractorName}",
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = InfraBlue
                    )
                    Text(alert.reason, style = MaterialTheme.typography.bodySmall)
                    Text("Action:", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        listOf(
                            "UNDER_INVESTIGATION" to "Investigate",
                            "CLARIFICATION_REQUESTED" to "Request Clarification",
                            "ESCALATED" to "Escalate",
                            "RESOLVED" to "Resolve"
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
                        label = { Text("Notes") },
                        minLines = 2,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel?.updateAnomalyStatus(alert, chosenStatus, auditorNotes)
                        alertToReview = null
                    },
                    enabled = viewModel != null,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.testTag("confirm_audit_review_btn")
                ) { Text("Decide") }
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
    readOnly: Boolean = false,
    onReviewAlert: (FinancialAlert) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = WarningAmberContainer,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Policy, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Leads only · Human verification required.",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF78350F)
                    )
                }
            }
        }

        items(data.financialAlerts, key = { it.id }) { alert ->
            val isHigh = alert.severity == "HIGH"
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isHigh) CriticalRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("anomaly_card_${alert.alertCode}")
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(if (isHigh) CriticalRed else WarningAmber)
                    )
                    Column(modifier = Modifier.weight(1f).padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(alert.alertCode, style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = CriticalRed)
                                Text("· ${alert.contractCode}", style = MonoCodeStyle, color = InfraBlue)
                            }
                            StatusBadge(alert.reviewStatus)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = alert.flaggedMetric,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${alert.contractorName} · ${alert.roadId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(alert.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(alert.evidenceSummary, style = MaterialTheme.typography.bodySmall)
                                if (alert.auditorNotes.isNotBlank()) {
                                    Text(alert.auditorNotes, style = MaterialTheme.typography.bodySmall, color = InfraBlue)
                                }
                            }
                        }
                        if (!readOnly) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { onReviewAlert(alert) },
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("review_anomaly_${alert.alertCode}")
                            ) {
                                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Review")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractRegistryTab(
    data: DigSafeWorkspaceData,
    readOnly: Boolean = false,
    onAddAmendment: (ContractRecord) -> Unit
) {
    val totalOriginal = data.contracts.sumOf { it.originalAmountInr }
    val totalRevised = data.contracts.sumOf { it.revisedAmountInr }
    val totalPaid = data.contracts.sumOf { it.paidAmountInr }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${con.contractCode} · ${con.roadId}", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = InfraBlue)
                        StatusBadge(con.status)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(con.projectName, style = MaterialTheme.typography.titleSmall)
                    Text("${con.contractorName} · ${con.tenderRef}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Orig: ${IndianFormatters.formatInrCompact(con.originalAmountInr)}", style = MonoCodeStyle)
                        Text("Rev: ${IndianFormatters.formatInrCompact(con.revisedAmountInr)}", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = if (con.variancePct > 10) CriticalRed else MaterialTheme.colorScheme.onSurface)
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
                        Text("Left: ${IndianFormatters.formatInrCompact(con.remainingBudgetInr)}", style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (con.milestoneCompletionPct / 100f).coerceIn(0f, 1f) },
                        color = InfraBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(5.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${con.milestoneCompletionPct}% verified · ${con.amendmentCount} rev · Ret ${IndianFormatters.formatInrCompact(con.retentionAmountInr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )

                    if (conAmendments.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Revisions:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                conAmendments.forEach { amd ->
                                    Text(
                                        "v${amd.versionNumber} (${amd.approvalDate}): ${IndianFormatters.formatInrCompact(amd.previousAmountInr)} → ${IndianFormatters.formatInrCompact(amd.revisedAmountInr)} — ${amd.reason}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    if (!readOnly) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onAddAmendment(con) },
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("amend_contract_${con.contractCode}")
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Amend")
                        }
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (compareA != null && compareB != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, InfraBlue.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Compare", style = MaterialTheme.typography.titleSmall, color = InfraBlue)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Metric", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1.2f))
                            Text(compareA!!.companyName.take(16), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(compareB!!.companyName.take(16), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        CompareRow("On-Time", "${compareA!!.onTimeRatePct}%", "${compareB!!.onTimeRatePct}%")
                        CompareRow("Restore QC", "${compareA!!.restorationAcceptancePct}%", "${compareB!!.restorationAcceptancePct}%")
                        CompareRow("Avg Delay", "${compareA!!.avgDelayDays}d", "${compareB!!.avgDelayDays}d")
                        CompareRow("Failures", "${compareA!!.inspectionFailures}", "${compareB!!.inspectionFailures}")
                        CompareRow("Docs", "${compareA!!.documentationScorePct}%", "${compareB!!.documentationScorePct}%")
                    }
                }
            }
        }

        items(data.contractors, key = { it.id }) { c ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                            Text("${c.gstin} · ${c.registrationNumber}", style = MonoCodeStyle.copy(fontSize = 10.sp), color = SlateMuted)
                        }
                        StatusBadge(c.verificationStatus)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("On-Time ${c.onTimeRatePct}%", style = MonoCodeStyle, color = if (c.onTimeRatePct >= 85) SuccessGreen else WarningAmber)
                        Text("QC ${c.restorationAcceptancePct}%", style = MonoCodeStyle, color = InfraBlue)
                        Text("Fails ${c.inspectionFailures} · Rwk ${c.reworkCount}", style = MonoCodeStyle, color = if (c.inspectionFailures >= 3) CriticalRed else MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { compareA = c }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Set A", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { compareB = c }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Set B", style = MaterialTheme.typography.labelMedium)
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
