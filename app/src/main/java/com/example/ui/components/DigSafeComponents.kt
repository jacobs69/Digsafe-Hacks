package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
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

fun statusColors(status: String, isDark: Boolean = false): Pair<Color, Color> = when (status.uppercase()) {
    "CRITICAL", "CONFLICT_DETECTED", "HIGH", "REJECTED", "CLOSED", "ESCALATED", "OVERLAP", "DEFECTS_IDENTIFIED" ->
        if (isDark) BentoPink.copy(alpha = 0.22f) to BentoPink else CriticalRedContainer to CriticalRed
    "ACTIVE", "ACTIVE_EXCAVATION", "IN_EXECUTION", "IN_PROGRESS", "PARTIAL_CLOSURE",
    "UNDER_REVIEW", "IN_COORDINATION", "MEDIUM", "PENDING", "PENDING_INSPECTION",
    "RESTORATION_PENDING", "REWORK_REQUIRED", "CLARIFICATION_REQUESTED", "UNDER_INVESTIGATION", "DRAFT" ->
        if (isDark) BentoVolt.copy(alpha = 0.20f) to BentoVolt else WarningAmberContainer to WarningAmber
    "APPROVED", "PASSED", "COMPLETED", "OPEN", "GOOD", "RESTORED", "VERIFIED", "PUBLISHED", "RESOLVED", "LOW", "CLEAR" ->
        if (isDark) BentoGreen.copy(alpha = 0.20f) to BentoGreen else TealContainer to TealAccent
    "SUBMITTED", "PLANNED_EXCAVATION", "UPCOMING", "AMENDED", "PLAN DETAILS", "TRAFFIC", "REINSPECTION_COMPLETED" ->
        if (isDark) BentoSky.copy(alpha = 0.22f) to BentoSky else Color(0xFFE0F2FE) to Color(0xFF0369A1)
    "APPROVAL", "RESTORATION", "PROGRESS" ->
        if (isDark) BentoSky.copy(alpha = 0.22f) to BentoSky else InfraBlueLight to InfraBlue
    else -> if (isDark) DarkSurfaceVariant to DarkTextSecondary else GovSurfaceVariant to SlateInk
}

@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val (bg, fg) = statusColors(text, isDark)
    Surface(
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = if (isDark) 0.42f else 0.28f)),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text.replace("_", " ").uppercase(),
            style = MonoCodeStyle.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.3.sp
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
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = category.uppercase(),
                style = MonoCodeStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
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
        border = BorderStroke(1.dp, Color(0xFF233945)),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF38BDF8))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "DEMO  ·  ${activeRole.displayName}",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = onSwitchRoleClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("switch_role_button")
            ) {
                Text(
                    text = "ROLE",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, color = Color(0xFF7DD3FC))
                )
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
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp).weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.6.sp),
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
                Text(actionLabel.uppercase(), style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * Raw engineering bar chart for department proposal counts.
 */
@Composable
fun DepartmentStatsChart(
    countsByCategory: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val entries = listOf("WATER", "ELECTRICITY", "TELECOM", "GAS", "SEWERAGE")
        .map { it to (countsByCategory[it] ?: 0) }
    val maxVal = (entries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "BY UTILITY",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.6.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            entries.forEach { (cat, count) ->
                val color = utilityColor(cat)
                val fraction = count.toFloat() / maxVal.toFloat()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        text = cat.lowercase().replaceFirstChar { it.uppercase() },
                        style = MonoCodeStyle.copy(fontSize = 10.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(82.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                color = color,
                                size = Size(size.width * fraction.coerceIn(0.03f, 1f), size.height)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = count.toString().padStart(2, '0'),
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
 * Deterministic phased Gantt schedule chart for joint work plans.
 */
@Composable
fun JointGanttChart(
    phases: List<GanttPhase>,
    modifier: Modifier = Modifier
) {
    if (phases.isEmpty()) return
    val totalDays = (phases.maxOfOrNull { it.startDayOffset + it.durationDays } ?: 30).coerceAtLeast(1)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "SCHEDULE",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.6.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${totalDays}d",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                    color = TealAccent
                )
            }
            Spacer(Modifier.height(8.dp))
            phases.forEach { phase ->
                val barColor = utilityColor(phase.utilityCategory)
                val startFrac = phase.startDayOffset.toFloat() / totalDays.toFloat()
                val widthFrac = (phase.durationDays.toFloat() / totalDays.toFloat()).coerceAtLeast(0.08f)

                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "P${phase.phaseNumber} ${phase.utilityCategory} ${phase.depthMeters}m",
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "D${phase.startDayOffset + 1}–${phase.startDayOffset + phase.durationDays}",
                            style = MonoCodeStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val weeks = (totalDays / 7).coerceAtLeast(1)
                            for (w in 1..weeks) {
                                val gx = size.width * ((w * 7f) / totalDays.toFloat())
                                drawLine(
                                    color = SlateBorder.copy(alpha = 0.55f),
                                    start = Offset(gx, 0f),
                                    end = Offset(gx, size.height),
                                    strokeWidth = 1f
                                )
                            }
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(size.width * startFrac, 1.dp.toPx()),
                                size = Size(size.width * widthFrac, size.height - 2.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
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
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "SWITCH ROLE",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurface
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
                modifier = Modifier.heightIn(max = 360.dp)
            ) {
                items(primaryOrderedRoles) { role ->
                    val selected = role == activeRole
                    val cleanTitle = when (role) {
                        UserRole.CITIZEN -> "Citizen"
                        UserRole.UTILITY_COMPANY -> "Utility Company"
                        UserRole.MUNICIPAL_AUTHORITY -> "BMC Official"
                        UserRole.AUDITOR -> "Auditor"
                        UserRole.TRAFFIC_AUTHORITY -> "Traffic Police"
                        else -> role.displayName
                    }
                    val cleanSub = when (role) {
                        UserRole.CITIZEN -> "Map & reports"
                        UserRole.UTILITY_COMPANY -> "Docs & proposals"
                        UserRole.MUNICIPAL_AUTHORITY -> "Review & approve"
                        UserRole.AUDITOR -> "Billing & QC"
                        UserRole.TRAFFIC_AUTHORITY -> "Lane closures"
                        else -> role.summary
                    }
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else Color.Transparent,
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(28.dp)
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = when (role) {
                                    UserRole.MUNICIPAL_AUTHORITY -> Icons.Default.AccountBalance
                                    UserRole.UTILITY_COMPANY -> Icons.Default.ElectricalServices
                                    UserRole.TRAFFIC_AUTHORITY -> Icons.Default.Traffic
                                    UserRole.AUDITOR -> Icons.Default.FactCheck
                                    else -> Icons.Default.People
                                },
                                contentDescription = cleanTitle,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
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
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Active role",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Log Out")
            }
        }
    }
}
