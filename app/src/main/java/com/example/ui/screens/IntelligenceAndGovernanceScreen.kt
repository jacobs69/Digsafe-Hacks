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
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.viewmodel.*

private val QUICK_INTELLIGENCE_PROMPTS = listOf(
    "Which Western Line roads have overlapping plans?",
    "Show upcoming work on Bandra S.V. Road (WL-ROAD-01)",
    "Any billing gaps or audit alerts?",
    "Which roads are ready for reopening?"
)

private val SAMPLE_TENDER_BOQ = """
TENDER REF: BMC/WL/2026/BANDRA-101 — Water Main & Fibre Duct on S.V. Road, Bandra West (WL-ROAD-01).
Sanctioned Value: Rs. 1,25,00,000 (INR 1.25 Cr). Window: 21 Days.
Quantities: 520m 450mm DI Water Main (2.1m depth); 520m Bituminous Concrete resurfacing.
Submitted Docs: GSTIN, Trench GIS Map, Restoration Bond.
Pending Docs: Mumbai Traffic Police Final NOC, Proctor Compaction Test Report.
""".trimIndent()

@Composable
fun IntelligenceAndGovernanceScreen(
    data: DigSafeWorkspaceData,
    chatHistory: List<ChatTurn>,
    aiChatState: AiStreamState,
    tenderAiState: TenderAiState,
    onAskIntelligence: (String) -> Unit,
    onAnalyzeTender: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("intelligence_governance_screen")
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("DigSafe AI") },
                modifier = Modifier.testTag("gov_tab_ai")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Alerts (${data.unreadNotifications})") },
                modifier = Modifier.testTag("gov_tab_notifications")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Audit Log (${data.auditLogs.size})") },
                modifier = Modifier.testTag("gov_tab_audit")
            )
        }

        when (selectedTab) {
            0 -> DigSafeIntelligenceTab(
                chatHistory = chatHistory,
                aiChatState = aiChatState,
                tenderAiState = tenderAiState,
                onAskIntelligence = onAskIntelligence,
                onAnalyzeTender = onAnalyzeTender
            )

            1 -> NotificationsTab(
                notifications = data.notifications,
                onMarkRead = onMarkNotificationRead
            )

            2 -> AuditLogsTab(
                auditLogs = data.auditLogs
            )
        }
    }
}

@Composable
private fun DigSafeIntelligenceTab(
    chatHistory: List<ChatTurn>,
    aiChatState: AiStreamState,
    tenderAiState: TenderAiState,
    onAskIntelligence: (String) -> Unit,
    onAnalyzeTender: (String) -> Unit
) {
    var queryInput by remember { mutableStateOf("") }
    var showTenderExtractor by remember { mutableStateOf(false) }
    var tenderText by remember { mutableStateOf(SAMPLE_TENDER_BOQ) }

    val isGenerating = aiChatState is AiStreamState.Loading || aiChatState is AiStreamState.Streaming

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // AI Governance Header Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepNavy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "DIGSAFE Intelligence",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            FilledTonalButton(
                                onClick = { showTenderExtractor = !showTenderExtractor },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color(0xFF1E3A5F),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("toggle_tender_extractor_btn")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (showTenderExtractor) "Hide Tender JSON" else "Tender Extractor")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Grounded exclusively in your live Mumbai Firestore records. AI assists governance analysis only — human authority approval is always required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            // Optional Structured Tender / Contract JSON Extractor
            if (showTenderExtractor) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, InfraBlue.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "Structured Tender / Contract JSON Analyzer",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepNavy
                            )
                            OutlinedTextField(
                                value = tenderText,
                                onValueChange = { tenderText = it },
                                label = { Text("Paste municipal tender / BOQ / work order text") },
                                minLines = 4,
                                maxLines = 7,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tender_text_input")
                            )
                            Button(
                                onClick = { onAnalyzeTender(tenderText) },
                                enabled = tenderAiState !is TenderAiState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = InfraBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("extract_tender_json_btn")
                            ) {
                                if (tenderAiState is TenderAiState.Loading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Extracting Structured JSON...")
                                } else {
                                    Icon(Icons.Default.DataObject, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Extract Structured Contract JSON")
                                }
                            }

                            when (tenderAiState) {
                                is TenderAiState.Error -> {
                                    Text(
                                        text = tenderAiState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CriticalRed
                                    )
                                }
                                is TenderAiState.Success -> {
                                    val r = tenderAiState.result
                                    Surface(
                                        color = GovSurfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Text(r.documentTitle, style = MaterialTheme.typography.titleSmall, color = DeepNavy)
                                            Text(
                                                text = "Estimated Value: ${r.estimatedValueInr}",
                                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                                color = SuccessGreen
                                            )
                                            if (r.workQuantities.isNotEmpty()) {
                                                Text("Work Quantities:", style = MaterialTheme.typography.labelMedium, color = DeepNavy)
                                                r.workQuantities.forEach { q ->
                                                    Text("• $q", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            if (r.missingDocuments.isNotEmpty()) {
                                                Text("Missing Compliance Documents:", style = MaterialTheme.typography.labelMedium, color = CriticalRed)
                                                r.missingDocuments.forEach { doc ->
                                                    Text("• $doc", style = MaterialTheme.typography.bodySmall, color = CriticalRed)
                                                }
                                            }
                                            if (r.inspectionChecklist.isNotEmpty()) {
                                                Text("Suggested Site Inspection Checklist:", style = MaterialTheme.typography.labelMedium, color = TealAccent)
                                                r.inspectionChecklist.forEach { item ->
                                                    Text("✓ $item", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            Text(
                                                text = "Observation: ${r.riskObservations}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateInk
                                            )
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }

            // Quick Governance Query Chips
            item {
                Text(
                    text = "Quick Governance Queries",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    QUICK_INTELLIGENCE_PROMPTS.forEachIndexed { idx, prompt ->
                        AssistChip(
                            onClick = { if (!isGenerating) onAskIntelligence(prompt) },
                            label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("ai_quick_prompt_$idx")
                        )
                    }
                }
            }

            // Empty Welcome Hint
            if (chatHistory.isEmpty() && aiChatState is AiStreamState.Idle) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Ask about live Mumbai roadwork data",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepNavy
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap any quick query above or type a question. DIGSAFE Intelligence reads all 30 corridors, active conflicts, financial alerts, contracts, and pending inspections directly from your Firestore workspace.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Chat History
            items(chatHistory) { turn ->
                ChatBubble(turn = turn)
            }

            // Live Streaming / Loading / Error Indicator
            when (aiChatState) {
                is AiStreamState.Loading -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = InfraBlueLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                    color = InfraBlue
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Analyzing verified Firestore platform records...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepNavy
                                )
                            }
                        }
                    }
                }
                is AiStreamState.Streaming -> {
                    item {
                        ChatBubble(
                            turn = ChatTurn(
                                isUser = false,
                                text = aiChatState.text,
                                timestamp = "Streaming live..."
                            )
                        )
                    }
                }
                is AiStreamState.Error -> {
                    item {
                        Surface(
                            color = CriticalRedContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CriticalRed)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = aiChatState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CriticalRed
                                )
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        // Bottom Query Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = queryInput,
                    onValueChange = { queryInput = it },
                    placeholder = { Text("Ask DIGSAFE Intelligence...") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (queryInput.isNotBlank() && !isGenerating) {
                            onAskIntelligence(queryInput)
                            queryInput = ""
                        }
                    },
                    enabled = queryInput.isNotBlank() && !isGenerating,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = InfraBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send query")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(turn: ChatTurn) {
    val bgColor = if (turn.isUser) DeepNavy else MaterialTheme.colorScheme.surface
    val textColor = if (turn.isUser) Color.White else MaterialTheme.colorScheme.onSurface
    val border = if (turn.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = border,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (turn.isUser) "Governance Officer" else "DIGSAFE Intelligence (Gemini)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (turn.isUser) Color(0xFF93C5FD) else InfraBlue
                )
                Text(
                    text = turn.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (turn.isUser) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = turn.text,
                style = MaterialTheme.typography.bodyMedium,
                color = textColor
            )
        }
    }
}

@Composable
private fun NotificationsTab(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (notifications.isEmpty()) {
            item {
                Text(
                    text = "No platform notifications yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (!notif.read) InfraBlueLight.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (!notif.read) InfraBlue.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!notif.read) onMarkRead(notif.id) }
                        .testTag("notification_item_${notif.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (!notif.read) InfraBlue else Color.Transparent)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = notif.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepNavy,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadge(notif.category)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = notif.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${notif.entityRef} • ${notif.timestampLabel}",
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogsTab(
    auditLogs: List<AuditLog>
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = GovSurfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Immutable Governance Audit Trail — Records cannot be edited or deleted once written to Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateInk
                    )
                }
            }
        }

        items(auditLogs, key = { it.id }) { log ->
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
                            text = log.action.replace("_", " "),
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy
                        )
                        StatusBadge(log.entityRef)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${log.actorRole.replace("_", " ")} • ${log.organisation}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InfraBlue
                    )
                    if (log.previousValue.isNotBlank() || log.newValue.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = GovSurfaceVariant,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${log.previousValue}  →  ${log.newValue}",
                                style = MonoCodeStyle,
                                color = SlateInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (log.reason.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = log.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = log.timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
