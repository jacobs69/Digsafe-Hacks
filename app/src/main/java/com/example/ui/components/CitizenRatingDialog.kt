package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorkProposal
import com.example.ui.theme.*

@Composable
fun CitizenRatingDialog(
    proposal: WorkProposal,
    tenderMaker: String,
    companyName: String,
    onDismiss: () -> Unit,
    onSubmit: (projectScore: Int, tenderMakerScore: Int, companyScore: Int, comment: String) -> Unit
) {
    var projectScore by remember(proposal.id) { mutableIntStateOf(4) }
    var tenderMakerScore by remember(proposal.id) { mutableIntStateOf(4) }
    var companyScore by remember(proposal.id) { mutableIntStateOf(4) }
    var comment by remember(proposal.id) { mutableStateOf("") }

    val resolvedTenderMaker = tenderMaker.ifBlank { proposal.agencyName }
    val resolvedCompany = companyName.ifBlank { proposal.contractorName.ifBlank { proposal.agencyName } }
    val avgScore = (projectScore + tenderMakerScore + companyScore) / 3.0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "RATE PROJECT",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "AVG ${"%.1f".format(avgScore)}/5",
                            style = MonoCodeStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = proposal.projectName,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${proposal.roadId} · ${proposal.roadName}",
                    style = MonoCodeStyle.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Your score is recorded under Citizen Ratings and stays separate from official inspector verification.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                StarRatingSection(
                    label = "PROJECT QUALITY",
                    entityName = "Roadwork execution & finish",
                    selectedScore = projectScore,
                    tagPrefix = "rate_project",
                    onSelect = { projectScore = it }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                StarRatingSection(
                    label = "TENDER MAKER",
                    entityName = resolvedTenderMaker,
                    selectedScore = tenderMakerScore,
                    tagPrefix = "rate_tender_maker",
                    onSelect = { tenderMakerScore = it }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                StarRatingSection(
                    label = "COMPANY / CONTRACTOR",
                    entityName = resolvedCompany,
                    selectedScore = companyScore,
                    tagPrefix = "rate_company",
                    onSelect = { companyScore = it }
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 500) comment = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Surface finish, barricades, timeline...") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("citizen_rating_comment_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(projectScore, tenderMakerScore, companyScore, comment.trim()) },
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("citizen_rating_submit_btn")
            ) {
                Text("Submit Rating")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("citizen_rating_cancel_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun StarRatingSection(
    label: String,
    entityName: String,
    selectedScore: Int,
    tagPrefix: String,
    onSelect: (Int) -> Unit
) {
    val activeColor = ratingToneColor(selectedScore)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MonoCodeStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$selectedScore / 5",
                style = MonoCodeStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = activeColor
            )
        }
        Text(
            text = entityName,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            (1..5).forEach { value ->
                val filled = value <= selectedScore
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelect(value) }
                        .testTag("${tagPrefix}_star_$value")
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "$label $value out of 5",
                        tint = if (filled) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

fun ratingToneColor(scoreOutOfFive: Double): Color = when {
    scoreOutOfFive >= 4.0 -> SuccessGreen
    scoreOutOfFive >= 2.8 -> WarningAmber
    scoreOutOfFive > 0.0 -> CriticalRed
    else -> SlateMuted
}

private fun ratingToneColor(score: Int): Color = ratingToneColor(score.toDouble())
