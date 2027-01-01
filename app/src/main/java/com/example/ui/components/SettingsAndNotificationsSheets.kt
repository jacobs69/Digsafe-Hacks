package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.DigSafeWorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    themeMode: ThemeMode,
    currentLanguage: AppLanguage,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
    activeRoleLabel: String? = null,
    activeRoleBadgeId: String? = null,
    onSignOut: (() -> Unit)? = null,
    onSignIn: (() -> Unit)? = null
) {
    val s = LocalAppStrings.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.settingsTitle.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) {
                    Text(s.close.uppercase(), style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold))
                }
            }

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = s.appearanceSection.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ThemeOptionCard(
                        label = s.themeLight,
                        icon = Icons.Default.LightMode,
                        selected = themeMode == ThemeMode.LIGHT,
                        tag = "theme_light",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTheme(ThemeMode.LIGHT) }
                    )
                    ThemeOptionCard(
                        label = s.themeDark,
                        icon = Icons.Default.DarkMode,
                        selected = themeMode == ThemeMode.DARK,
                        tag = "theme_dark",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTheme(ThemeMode.DARK) }
                    )
                    ThemeOptionCard(
                        label = s.themeSystem,
                        icon = Icons.Default.BrightnessAuto,
                        selected = themeMode == ThemeMode.SYSTEM,
                        tag = "theme_system",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTheme(ThemeMode.SYSTEM) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Language selector (flat ledger rows)
            Column {
                Text(
                    text = s.languageSection.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                AppLanguage.entries.forEachIndexed { idx, lang ->
                    val isSelected = lang == currentLanguage
                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLanguage(lang) }
                            .testTag("settings_lang_${lang.code}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp)
                        ) {
                            Text(
                                text = lang.shortBadge,
                                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(34.dp)
                            )
                            Text(
                                text = lang.nativeName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (idx < AppLanguage.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            if (activeRoleLabel != null || onSignOut != null || onSignIn != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.accountSection.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (activeRoleLabel != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_active_role_info")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = activeRoleLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (onSignIn != null) "Offline Demo Account" else "Assigned Account Role",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = activeRoleLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (!activeRoleBadgeId.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = activeRoleBadgeId,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (onSignIn != null) {
                        Button(
                            onClick = {
                                onDismiss()
                                onSignIn()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_sign_in_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.signInBtn)
                        }
                    }

                    if (onSignOut != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onSignOut()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = s.signOut,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(s.signOut, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
            .heightIn(min = 56.dp)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive Notifications & BMC Plan Updates sheet (flat ledger style).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBottomSheet(
    data: DigSafeWorkspaceData,
    isCitizenOrGuest: Boolean,
    onMarkRead: (String) -> Unit,
    onOpenRoadOnMap: (RoadSegment) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    var expandedId by remember { mutableStateOf<String?>(null) }
    var filterTab by remember { mutableIntStateOf(0) }

    val visibleNotifications = remember(data.notifications, filterTab, isCitizenOrGuest) {
        val roleFiltered = if (isCitizenOrGuest) {
            data.notifications.filter { it.category != "ANOMALY" }
        } else {
            data.notifications
        }
        if (filterTab == 1) {
            roleFiltered.filter { it.category in listOf("APPROVAL", "RESTORATION", "TRAFFIC", "PROGRESS") }
        } else {
            roleFiltered
        }
    }

    val bmcUpdatedPlans = remember(data.proposals) {
        data.proposals.filter {
            it.status in listOf("APPROVED", "IN_EXECUTION", "RESTORATION", "COMPLETED")
        }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.notificationsTitle.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                val unreadIds = visibleNotifications.filter { !it.read }.map { it.id }
                if (unreadIds.isNotEmpty() && !isCitizenOrGuest) {
                    TextButton(onClick = { unreadIds.forEach(onMarkRead) }) {
                        Text(s.markAllRead.uppercase(), style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                FilterChip(
                    selected = filterTab == 0,
                    onClick = { filterTab = 0 },
                    shape = RoundedCornerShape(4.dp),
                    label = { Text("${s.filterAll} ${visibleNotifications.size}", style = MonoCodeStyle) }
                )
                FilterChip(
                    selected = filterTab == 1,
                    onClick = { filterTab = 1 },
                    shape = RoundedCornerShape(4.dp),
                    label = { Text("BMC ${bmcUpdatedPlans.size}", style = MonoCodeStyle) }
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (visibleNotifications.isEmpty() && bmcUpdatedPlans.isEmpty()) {
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                        ) {
                            Text(
                                text = s.noNotificationsYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(visibleNotifications, key = { it.id }) { notif ->
                    val isExpanded = expandedId == notif.id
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
                        isExpanded = isExpanded,
                        onTap = {
                            if (!notif.read) onMarkRead(notif.id)
                            expandedId = if (isExpanded) null else notif.id
                        },
                        onViewOnMap = { road ->
                            onDismiss()
                            onOpenRoadOnMap(road)
                        }
                    )
                }

                if (bmcUpdatedPlans.isNotEmpty() && (filterTab == 1 || visibleNotifications.isEmpty())) {
                    item {
                        Text(
                            text = "BMC PLANS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(bmcUpdatedPlans.take(6), key = { "bmc_${it.id}" }) { prop ->
                        val road = data.roads.firstOrNull { it.roadCode == prop.roadId }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (road != null) {
                                        onDismiss()
                                        onOpenRoadOnMap(road)
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    UtilityPill(prop.utilityCategory)
                                    StatusBadge(prop.status)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = prop.projectName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${prop.roadName} · ${prop.agencyName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${IndianFormatters.formatIsoToIndianDate(prop.startDate)} → ${IndianFormatters.formatIsoToIndianDate(prop.endDate)}",
                                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (road != null) {
                                        Text(
                                            text = "${s.viewOnMap.uppercase()} →",
                                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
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
}

@Composable
fun NotificationPlanCard(
    notif: AppNotification,
    matchedProposal: WorkProposal?,
    matchedRoad: RoadSegment?,
    isExpanded: Boolean,
    onTap: () -> Unit,
    onViewOnMap: (RoadSegment) -> Unit
) {
    val s = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val (_, catFg) = statusColors(notif.category, isDark)
    Surface(
        color = if (!notif.read) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded || !notif.read) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTap)
            .testTag("notification_item_${notif.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(if (!notif.read) catFg else Color.Transparent)
            )
            Column(modifier = Modifier.padding(12.dp).weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = notif.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    StatusBadge(notif.category)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = notif.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (isExpanded) 10 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${notif.entityRef} · ${notif.timestampLabel}",
                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = s.tapToViewPlan,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (matchedProposal != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = matchedProposal.projectName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                                    )
                                    StatusBadge(matchedProposal.status)
                                }
                                Text(
                                    text = "${matchedProposal.roadName} · ${matchedProposal.agencyName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${IndianFormatters.formatIsoToIndianDate(matchedProposal.startDate)} → ${IndianFormatters.formatIsoToIndianDate(matchedProposal.endDate)} (${matchedProposal.durationDays}d)",
                                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (matchedProposal.verifiedProgressPct > 0) {
                                    Spacer(Modifier.height(2.dp))
                                    LinearProgressIndicator(
                                        progress = { (matchedProposal.verifiedProgressPct / 100f).coerceIn(0f, 1f) },
                                        color = WarningAmber,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.fillMaxWidth().height(4.dp)
                                    )
                                    Text(
                                        text = "${matchedProposal.verifiedProgressPct}% verified",
                                        style = MonoCodeStyle.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (matchedRoad != null) {
                            Button(
                                onClick = { onViewOnMap(matchedRoad) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.viewOnMap)
                            }
                        }
                    }
                }
            }
        }
    }
}
