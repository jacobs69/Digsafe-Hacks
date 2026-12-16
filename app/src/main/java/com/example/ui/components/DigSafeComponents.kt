package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GanttPhase
import com.example.data.UserRole
import com.example.ui.theme.*

fun utilityColor(category: String): Color = when (category.uppercase()) {
    "WATER" -> UtilityWaterColor
    "ELECTRICITY" -> UtilityElectricityColor
    "TELECOM" -> UtilityTelecomColor
    "GAS" -> UtilityGasColor
    "SEWERAGE" -> UtilitySewerageColor
    "RESTORATION" -> SuccessGreen
    else -> InfraBlue
}

fun statusColors(status: String): Pair<Color, Color> = when (status.uppercase()) {
    "CRITICAL", "CONFLICT_DETECTED", "HIGH", "REJECTED", "CLOSED", "ESCALATED", "OVERLAP" ->
        CriticalRedContainer to CriticalRed
    "ACTIVE", "ACTIVE_EXCAVATION", "IN_EXECUTION", "IN_PROGRESS", "PARTIAL_CLOSURE",
    "UNDER_REVIEW", "IN_COORDINATION", "MEDIUM", "PENDING",
    "RESTORATION_PENDING", "REWORK_REQUIRED", "CLARIFICATION_REQUESTED", "UNDER_INVESTIGATION", "DRAFT" ->
        Color(0xFFFFEDD5) to Color(0xFFEA580C)
    "APPROVED", "COMPLETED", "OPEN", "GOOD", "RESTORED", "VERIFIED", "PUBLISHED", "RESOLVED", "LOW", "CLEAR" ->
        TealContainer to TealAccent
    "SUBMITTED", "PLANNED_EXCAVATION", "UPCOMING", "AMENDED", "PLAN DETAILS" ->
        InfraBlueLight to InfraBlue
    else -> GovSurfaceVariant to SlateInk
}

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = statusColors(text)
    Surface(
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text.replace("_", " "),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun UtilityPill(
    category: String,
    modifier: Modifier = Modifier
) {
    val accent = utilityColor(category)
    Surface(
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = category,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DemoDataNoticeBar(
    activeRole: UserRole,
    onSwitchRoleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepNavy,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Simulated Demo Mode",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "DEMO MODE • Mumbai Simulated Dataset",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeRole.displayName} • ${activeRole.defaultOrganisation}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onSwitchRoleClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF1E3A5F),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("switch_role_button")
            ) {
                Text("Switch Role", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * Custom Canvas Bar Chart for Department-wise Excavation Statistics.
 */
@Composable
fun DepartmentStatsChart(
    countsByCategory: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val entries = listOf("WATER", "ELECTRICITY", "TELECOM", "GAS", "SEWERAGE")
        .map { it to (countsByCategory[it] ?: 0) }
    val maxVal = (entries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Department-Wise Proposals (Simulated Demo)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
            entries.forEach { (cat, count) ->
                val color = utilityColor(cat)
                val fraction = count.toFloat() / maxVal.toFloat()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = cat.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(86.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRoundRect(
                                color = color,
                                size = Size(size.width * fraction.coerceIn(0.05f, 1f), size.height),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = count.toString(),
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Interactive Deterministic Gantt Schedule Visualization for Joint Work Plans.
 */
@Composable
fun JointGanttChart(
    phases: List<GanttPhase>,
    modifier: Modifier = Modifier
) {
    if (phases.isEmpty()) return
    val totalDays = (phases.maxOfOrNull { it.startDayOffset + it.durationDays } ?: 30).coerceAtLeast(1)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Coordinated Phased Gantt Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Total: $totalDays days",
                    style = MonoCodeStyle,
                    color = TealAccent
                )
            }
            Spacer(Modifier.height(10.dp))
            phases.forEach { phase ->
                val barColor = utilityColor(phase.utilityCategory)
                val startFrac = phase.startDayOffset.toFloat() / totalDays.toFloat()
                val widthFrac = (phase.durationDays.toFloat() / totalDays.toFloat()).coerceAtLeast(0.08f)

                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "P${phase.phaseNumber}: ${phase.utilityCategory} (${phase.depthMeters}m)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "D${phase.startDayOffset + 1}–D${phase.startDayOffset + phase.durationDays} • ${phase.executionMode}",
                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Subtle vertical week gridlines
                            val weeks = (totalDays / 7).coerceAtLeast(1)
                            for (w in 1..weeks) {
                                val gx = size.width * ((w * 7f) / totalDays.toFloat())
                                drawLine(
                                    color = SlateBorder.copy(alpha = 0.5f),
                                    start = Offset(gx, 0f),
                                    end = Offset(gx, size.height),
                                    strokeWidth = 1f
                                )
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(size.width * startFrac, 2.dp.toPx()),
                                size = Size(size.width * widthFrac, size.height - 4.dp.toPx()),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSwitcherBottomSheet(
    activeRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Switch Workspace Role",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Switch instantly between Citizen, Utility Company, and BMC views.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            val primaryOrderedRoles = listOf(
                UserRole.CITIZEN,
                UserRole.UTILITY_COMPANY,
                UserRole.MUNICIPAL_AUTHORITY,
                UserRole.AUDITOR,
                UserRole.TRAFFIC_AUTHORITY
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 380.dp)
            ) {
                items(primaryOrderedRoles) { role ->
                    val selected = role == activeRole
                    val cleanTitle = when (role) {
                        UserRole.CITIZEN -> "Citizen"
                        UserRole.UTILITY_COMPANY -> "Utility Company"
                        UserRole.MUNICIPAL_AUTHORITY -> "BMC Official"
                        UserRole.AUDITOR -> "Auditor / QC Inspector"
                        UserRole.TRAFFIC_AUTHORITY -> "Traffic Police"
                        else -> role.displayName
                    }
                    val cleanSub = when (role) {
                        UserRole.CITIZEN -> "Pipeline map, advisories & issue reporting"
                        UserRole.UTILITY_COMPANY -> "Fill pre-plan docs & propose pipeline work"
                        UserRole.MUNICIPAL_AUTHORITY -> "Review docs, sync overlaps & post to citizens"
                        UserRole.AUDITOR -> "Audit billing gaps & inspect road restoration"
                        UserRole.TRAFFIC_AUTHORITY -> "Publish lane closures & diversion advisories"
                        else -> role.summary
                    }
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) InfraBlueLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) InfraBlue else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectRole(role)
                                onDismiss()
                            }
                            .testTag("role_option_${role.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = when (role) {
                                    UserRole.MUNICIPAL_AUTHORITY -> Icons.Default.AccountBalance
                                    UserRole.UTILITY_COMPANY -> Icons.Default.ElectricalServices
                                    UserRole.TRAFFIC_AUTHORITY -> Icons.Default.Traffic
                                    UserRole.AUDITOR -> Icons.Default.FactCheck
                                    else -> Icons.Default.People
                                },
                                contentDescription = cleanTitle,
                                tint = if (selected) InfraBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = cleanSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Active role",
                                    tint = InfraBlue
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}
