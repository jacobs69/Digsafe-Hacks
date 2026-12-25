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
import com.example.ui.components.NotificationPlanCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.viewmodel.*

private val QUICK_INTELLIGENCE_PROMPTS = listOf(
    "Overlaps?",
    "Bandra S.V. Rd?",
    "Central / Harbour?",
    "Ready to reopen?"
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
    onOpenRoadOnMap: (RoadSegment) -> Unit = {},
    isCitizen: Boolean = data.activeRole == UserRole.CITIZEN,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val maxTabIndex = if (isCitizen) 1 else 2
    var selectedTab by remember(initialTab, isCitizen) { mutableIntStateOf(initialTab.coerceIn(0, maxTabIndex)) }
    val visibleNotifs = remember(data.notifications, isCitizen) {
        if (isCitizen) data.notifications.filter { it.category != "ANOMALY" } else data.notifications
    }
    val visibleUnread = visibleNotifs.count { !it.read }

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
                text = { Text("Assistant", maxLines = 1) },
                modifier = Modifier.testTag("gov_tab_ai")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(if (isCitizen) "Updates ($visibleUnread)" else "Alerts ($visibleUnread)", maxLines = 1) },
                modifier = Modifier.testTag("gov_tab_notifications")
            )
            if (!isCitizen) {
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Audit (${data.auditLogs.size})", maxLines = 1) },
                    modifier = Modifier.testTag("gov_tab_audit")
                )
            }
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
                data = data,
                notifications = visibleNotifs,
                onMarkRead = onMarkNotificationRead,
                onOpenRoadOnMap = onOpenRoadOnMap
            )

            2 -> if (!isCitizen) {
                AuditLogsTab(auditLogs = data.auditLogs)
            }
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
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // AI Governance Header Card
            item {
                val isDark = LocalIsDarkTheme.current
                Surface(
                    color = if (isDark) BentoVolt else DeepNavy,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isDark) BentoInk else BentoVolt,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Assistant",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) BentoInk else Color.White
                                )
                            }
                            Text(
                                text = "Live project data",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDark) BentoInk.copy(alpha = 0.72f) else Color(0xFFD0D4DC)
                            )
                        }
                        FilledTonalButton(
                            onClick = { showTenderExtractor = !showTenderExtractor },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isDark) BentoInk else BentoWhite,
                                contentColor = if (isDark) BentoWhite else BentoInk
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("toggle_tender_extractor_btn")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (showTenderExtractor) "Hide" else "Tender", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Optional Structured Tender / Contract JSON Extractor
            if (showTenderExtractor) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                                Text(
                                    text = "Tender Parser",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = { tenderText = "" },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 32.dp)
                                    ) {
                                        Text("Clear", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(
                                        onClick = { tenderText = SAMPLE_TENDER_BOQ },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 32.dp)
                                    ) {
                                        Text("Sample", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = tenderText,
                                onValueChange = { tenderText = it },
                                label = { Text("Paste tender / BOQ") },
                                placeholder = { Text("Paste tender reference, value, quantities & compliance docs...") },
                                minLines = 4,
                                maxLines = 7,
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tender_text_input")
                            )
                            val canExtract = tenderText.trim().length >= 15 && tenderAiState !is TenderAiState.Loading
                            val isDark = LocalIsDarkTheme.current
                            Button(
                                onClick = { onAnalyzeTender(tenderText) },
                                enabled = canExtract,
                                shape = RoundedCornerShape(4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF0284C7) else InfraBlue,
                                    contentColor = Color.White,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("extract_tender_json_btn")
                            ) {
                                if (tenderAiState is TenderAiState.Loading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Parsing...", color = Color.White)
                                } else {
                                    Icon(Icons.Default.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Extract JSON", fontWeight = FontWeight.SemiBold)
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
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(10.dp)
                                        ) {
                                            Text(r.documentTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                text = r.estimatedValueInr,
                                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                                color = SuccessGreen
                                            )
                                            if (r.workQuantities.isNotEmpty()) {
                                                Text("Quantities", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                                r.workQuantities.forEach { q ->
                                                    Text("• $q", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            if (r.missingDocuments.isNotEmpty()) {
                                                Text("Missing", style = MaterialTheme.typography.labelMedium, color = CriticalRed)
                                                r.missingDocuments.forEach { doc ->
                                                    Text("• $doc", style = MaterialTheme.typography.bodySmall, color = CriticalRed)
                                                }
                                            }
                                            if (r.inspectionChecklist.isNotEmpty()) {
                                                Text("Checks", style = MaterialTheme.typography.labelMedium, color = TealAccent)
                                                r.inspectionChecklist.forEach { item ->
                                                    Text("✓ $item", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            Text(
                                                text = r.riskObservations,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    QUICK_INTELLIGENCE_PROMPTS.forEachIndexed { idx, prompt ->
                        AssistChip(
                            onClick = { if (!isGenerating) onAskIntelligence(prompt) },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = {
                                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            modifier = Modifier.testTag("ai_quick_prompt_$idx")
                        )
                    }
                }
            }

            // Empty Welcome Hint
            if (chatHistory.isEmpty() && aiChatState is AiStreamState.Idle) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ask anything in your own words — e.g. \"show me details about Bandra road\". DigSafe detects key words automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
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
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Reading live records...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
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
                                timestamp = "Live"
                            )
                        )
                    }
                }
                is AiStreamState.Error -> {
                    item {
                        Surface(
                            color = CriticalRedContainer,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, CriticalRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CriticalRed, modifier = Modifier.size(18.dp))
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
                    placeholder = { Text("Ask DigSafe...") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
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
                    shape = RoundedCornerShape(4.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = InfraBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(turn: ChatTurn) {
    val isDark = LocalIsDarkTheme.current
    val bgColor = if (turn.isUser) {
        if (isDark) Color(0xFF1A1F2B) else DeepNavy
    } else MaterialTheme.colorScheme.surface
    val textColor = if (turn.isUser) Color.White else MaterialTheme.colorScheme.onSurface
    val border = if (turn.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        border = border,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (turn.isUser) "You" else "DigSafe AI",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (turn.isUser) Color(0xFF93C5FD) else if (isDark) BentoVolt else InfraBlue
                    )
                    if (!turn.isUser && turn.sourceLabel.isNotBlank()) {
                        Surface(
                            color = if (isDark) BentoVolt.copy(alpha = 0.16f) else InfraBlue.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = turn.sourceLabel,
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDark) BentoVolt else InfraBlue,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = turn.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (turn.isUser) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!turn.isUser && turn.matchedKeywords.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    turn.matchedKeywords.forEach { kw ->
                        Surface(
                            color = if (isDark) BentoVolt else DeepNavy,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = if (isDark) BentoInk else BentoVolt,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = kw,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) BentoInk else Color.White
                                )
                            }
                        }
                    }
                }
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
    data: DigSafeWorkspaceData,
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onOpenRoadOnMap: (RoadSegment) -> Unit
) {
    var expandedId by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (notifications.isEmpty()) {
            item {
                Text(
                    text = "No BMC plan notifications yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val matchedProposal = data.proposals.firstOrNull {
                    it.proposalCode.equals(notif.entityRef, ignoreCase = true) ||
                        it.roadId.equals(notif.entityRef, ignoreCase = true) ||
                        it.id.equals(notif.entityRef, ignoreCase = true)
                }
                val matchedRoad = matchedProposal?.let { p ->
                    data.roads.firstOrNull { it.roadCode == p.roadId }
                } ?: data.roads.firstOrNull { it.roadCode.equals(notif.entityRef, ignoreCase = true) }

                NotificationPlanCard(
                    notif = notif,
                    matchedProposal = matchedProposal,
                    matchedRoad = matchedRoad,
                    isExpanded = expandedId == notif.id,
                    onTap = {
                        if (!notif.read) onMarkRead(notif.id)
                        expandedId = if (expandedId == notif.id) null else notif.id
                    },
                    onViewOnMap = onOpenRoadOnMap
                )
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
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Immutable audit log",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(auditLogs, key = { it.id }) { log ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = log.action.replace("_", " "),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        StatusBadge(log.entityRef)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${log.actorRole.replace("_", " ")} · ${log.organisation}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (log.previousValue.isNotBlank() || log.newValue.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${log.previousValue}  →  ${log.newValue}",
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (log.reason.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = log.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(3.dp))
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
