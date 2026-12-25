package com.example.data

import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Deterministic geospatial, temporal, scheduling, and financial governance engines for DigSafe.
 * Engineered to operate independently of LLMs so spatial/financial calculations are 100% reproducible
 * and compatible with future OR-Tools / PostGIS backend migration.
 */
object DigSafeEngines {

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)

    private fun parseDateMillis(iso: String): Long {
        return try {
            isoDateFormat.parse(iso.take(10))?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun datesOverlap(startA: String, endA: String, startB: String, endB: String, bufferDays: Int = 14): Boolean {
        val sA = parseDateMillis(startA)
        val eA = parseDateMillis(endA)
        val sB = parseDateMillis(startB)
        val eB = parseDateMillis(endB)
        if (sA == 0L || eA == 0L || sB == 0L || eB == 0L) return true
        val bufferMs = bufferDays * 86_400_000L
        return sA <= (eB + bufferMs) && sB <= (eA + bufferMs)
    }

    private fun roadCorridorDistance(a: RoadSegment, b: RoadSegment): Double {
        val midAx = (a.startX + a.endX) / 2.0
        val midAy = (a.startY + a.endY) / 2.0
        val midBx = (b.startX + b.endX) / 2.0
        val midBy = (b.startY + b.endY) / 2.0
        return hypot(midAx - midBx, midAy - midBy)
    }

    /**
     * Deterministic Spatial + Temporal Conflict Detection Engine.
     * Detects:
     * 1. Same road segment multi-agency overlaps
     * 2. Active excavation conflict on same road
     * 3. Recently restored road moratorium (< 180 days since last restoration)
     * 4. Nearby corridor overlap within configurable normalized GIS threshold
     */
    fun detectConflicts(
        roads: List<RoadSegment>,
        proposals: List<WorkProposal>
    ): List<ConflictAlert> {
        val roadMap = roads.associateBy { it.roadCode.ifBlank { it.id } }
        val activeProposals = proposals.filter {
            it.status !in listOf("COMPLETED", "REJECTED")
        }
        val alerts = mutableListOf<ConflictAlert>()

        // 1. Group active proposals by Road ID for direct corridor overlaps
        val byRoad = activeProposals.groupBy { it.roadId }
        byRoad.forEach { (roadId, roadProposals) ->
            val road = roadMap[roadId]
            val roadName = road?.name ?: roadProposals.firstOrNull()?.roadName ?: roadId
            val ward = road?.ward ?: roadProposals.firstOrNull()?.ward ?: "Ward G-South"

            if (roadProposals.size >= 2) {
                // Verify temporal overlap or proximity within 14-day window
                val overlapping = mutableListOf<WorkProposal>()
                for (i in roadProposals.indices) {
                    var overlapsAny = false
                    for (j in roadProposals.indices) {
                        if (i != j && datesOverlap(
                                roadProposals[i].startDate,
                                roadProposals[i].endDate,
                                roadProposals[j].startDate,
                                roadProposals[j].endDate,
                                bufferDays = 21
                            )
                        ) {
                            overlapsAny = true
                            break
                        }
                    }
                    if (overlapsAny) overlapping.add(roadProposals[i])
                }

                if (overlapping.size >= 2) {
                    val agencies = overlapping.map { it.agencyName }.distinct()
                    val categories = overlapping.map { it.utilityCategory }.distinct()
                    val minStart = overlapping.minOf { it.startDate }
                    val maxEnd = overlapping.maxOf { it.endDate }
                    val hasIncompatibleDepth = categories.contains("GAS") && categories.contains("ELECTRICITY")
                    val severity = if (overlapping.size >= 3) "CRITICAL" else "HIGH"
                    val depthNote = if (hasIncompatibleDepth) {
                        " Note: Gas & high-voltage electricity require separate safety clearance trenches (min 1.2m separation)."
                    } else {
                        " Compatible for phased sequential deep-to-shallow corridor coordination."
                    }

                    alerts.add(
                        ConflictAlert(
                            conflictId = "CONF-$roadId",
                            roadId = roadId,
                            roadName = roadName,
                            ward = ward,
                            overlapType = if (overlapping.size >= 3) {
                                "MULTI_AGENCY_CORRIDOR_OVERLAP (${overlapping.size} agencies)"
                            } else {
                                "SAME_ROAD_DATE_OVERLAP"
                            },
                            severity = severity,
                            proposalIds = overlapping.map { it.id },
                            proposalCodes = overlapping.map { it.proposalCode },
                            agencies = agencies,
                            dateWindow = "${IndianFormatters.formatIsoToIndianDate(minStart)} – ${IndianFormatters.formatIsoToIndianDate(maxEnd)}",
                            explanation = "${overlapping.size} utility proposals (${categories.joinToString(", ")}) target $roadId within overlapping schedule windows.$depthNote",
                            suggestedAction = "Convene Joint Coordination Group & approve phased Joint Work Plan before permitting excavation."
                        )
                    )
                }
            }

            // 2. Check recently restored road moratorium (< 180 days)
            if (road != null && road.lastRestoredDate.length >= 10 && roadProposals.isNotEmpty()) {
                val restoredMs = parseDateMillis(road.lastRestoredDate)
                val earliestProposalMs = roadProposals.minOf { parseDateMillis(it.startDate) }
                if (restoredMs > 0L && earliestProposalMs > restoredMs) {
                    val daysSinceRestore = ((earliestProposalMs - restoredMs) / 86_400_000L).toInt()
                    if (daysSinceRestore in 0..180) {
                        alerts.add(
                            ConflictAlert(
                                conflictId = "MORAT-$roadId",
                                roadId = roadId,
                                roadName = roadName,
                                ward = ward,
                                overlapType = "RECENT_RESTORATION_MORATORIUM",
                                severity = "MEDIUM",
                                proposalIds = roadProposals.map { it.id },
                                proposalCodes = roadProposals.map { it.proposalCode },
                                agencies = roadProposals.map { it.agencyName }.distinct(),
                                dateWindow = "Restored ${IndianFormatters.formatIsoToIndianDate(road.lastRestoredDate)}",
                                explanation = "$roadId was resurfaced only $daysSinceRestore days prior to proposed excavation. Digging violates the 180-day municipal road protection moratorium.",
                                suggestedAction = "Require trenchless HDD method or Commissioner exemption."
                            )
                        )
                    }
                }
            }
        }

        // 3. Check nearby corridor intersections for different roads in same ward
        val singleRoadEntries = byRoad.entries.toList()
        for (i in singleRoadEntries.indices) {
            val roadA = roadMap[singleRoadEntries[i].key] ?: continue
            val propA = singleRoadEntries[i].value.firstOrNull() ?: continue
            for (j in i + 1 until singleRoadEntries.size) {
                val roadB = roadMap[singleRoadEntries[j].key] ?: continue
                if (roadA.ward != roadB.ward) continue
                val propB = singleRoadEntries[j].value.firstOrNull() ?: continue
                val dist = roadCorridorDistance(roadA, roadB)
                if (dist <= 0.14 && datesOverlap(propA.startDate, propA.endDate, propB.startDate, propB.endDate, 7)) {
                    val existsId = "CORR-${roadA.roadCode}-${roadB.roadCode}"
                    if (alerts.none { it.conflictId == existsId }) {
                        alerts.add(
                            ConflictAlert(
                                conflictId = existsId,
                                roadId = roadA.roadCode,
                                roadName = "${roadA.name} & ${roadB.name}",
                                ward = roadA.ward,
                                overlapType = "NEARBY_CORRIDOR_TRAFFIC_CONFLICT",
                                severity = "MEDIUM",
                                proposalIds = listOf(propA.id, propB.id),
                                proposalCodes = listOf(propA.proposalCode, propB.proposalCode),
                                agencies = listOf(propA.agencyName, propB.agencyName).distinct(),
                                dateWindow = "${IndianFormatters.formatIsoToIndianDate(propA.startDate)} – ${IndianFormatters.formatIsoToIndianDate(propB.endDate)}",
                                explanation = "Adjacent corridors in ${roadA.ward} have concurrent excavation windows, risking arterial traffic gridlock without diversion phasing.",
                                suggestedAction = "Coordinate staggered lane closures with Traffic Authority."
                            )
                        )
                    }
                }
            }
        }

        return alerts.sortedByDescending {
            when (it.severity) {
                "CRITICAL" -> 3
                "HIGH" -> 2
                else -> 1
            }
        }
    }

    /**
     * Deterministic Joint Work Plan Scheduling Engine.
     * Orders utilities from deepest trench to shallowest (Sewerage 2.6m -> Water 2.1m -> Gas 1.6m -> Electricity 1.4m -> Telecom 1.0m)
     * and enforces engineering safety separation (never merges incompatible Gas + HV Electricity simultaneously).
     */
    fun buildGanttPhases(proposals: List<WorkProposal>): List<GanttPhase> {
        if (proposals.isEmpty()) return emptyList()
        val sortedByDepth = proposals.sortedByDescending { it.depthM }
        val phases = mutableListOf<GanttPhase>()
        var currentDay = 0

        sortedByDepth.forEachIndexed { idx, prop ->
            val category = prop.utilityCategory
            val prev = sortedByDepth.getOrNull(idx - 1)
            val canOverlapPartially = prev != null &&
                // Never run Gas and Electricity in parallel inside same corridor
                !(category == "GAS" && prev.utilityCategory == "ELECTRICITY") &&
                !(category == "ELECTRICITY" && prev.utilityCategory == "GAS") &&
                // Telecom shallow ducting can run in parallel with Electricity finishing on opposite shoulder
                ((category == "TELECOM" && prev.utilityCategory == "ELECTRICITY") ||
                    (category == "ELECTRICITY" && prev.utilityCategory == "WATER"))

            val startOffset = if (canOverlapPartially && phases.isNotEmpty()) {
                val prevPhase = phases.last()
                prevPhase.startDayOffset + max(4, prevPhase.durationDays / 2)
            } else {
                currentDay
            }
            val duration = prop.durationDays.coerceIn(5, 45)
            phases.add(
                GanttPhase(
                    phaseNumber = idx + 1,
                    agencyName = prop.agencyName,
                    utilityCategory = prop.utilityCategory,
                    taskLabel = prop.projectName,
                    startDayOffset = startOffset,
                    durationDays = duration,
                    depthMeters = prop.depthM,
                    executionMode = if (canOverlapPartially) "PARALLEL" else "SEQUENTIAL"
                )
            )
            currentDay = max(currentDay, startOffset + duration)
        }

        // Final unified restoration phase so the road is dug & resurfaced ONCE
        phases.add(
            GanttPhase(
                phaseNumber = phases.size + 1,
                agencyName = "Municipal Roads & QC",
                utilityCategory = "RESTORATION",
                taskLabel = "Unified Backfill, Compaction & Asphalt Resurfacing",
                startDayOffset = currentDay,
                durationDays = 6,
                depthMeters = 0.3,
                executionMode = "SEQUENTIAL"
            )
        )
        return phases
    }

    fun calculateCoordinatedScheduleMetrics(proposals: List<WorkProposal>): Triple<Int, Int, Int> {
        if (proposals.isEmpty()) return Triple(0, 0, 0)
        // Independent execution includes 6 days of separate trench backfill/resurfacing per agency
        val independentDays = proposals.sumOf { it.durationDays + 6 }
        val phases = buildGanttPhases(proposals)
        val coordinatedDays = phases.maxOfOrNull { it.startDayOffset + it.durationDays } ?: independentDays
        val daysSaved = (independentDays - coordinatedDays).coerceAtLeast(0)
        return Triple(independentDays, coordinatedDays, daysSaved)
    }

    /**
     * Rules-based Financial Anomaly Checker (never labels fraud/corruption; produces neutral review alerts).
     */
    fun checkProgressDiscrepancy(
        reportedPct: Int,
        verifiedPct: Int,
        contract: ContractRecord?
    ): String? {
        val gap = reportedPct - verifiedPct
        if (gap >= 15) {
            val contractLabel = contract?.contractCode ?: "Active Contract"
            return "Anomaly detected on $contractLabel: Reported completion ($reportedPct%) exceeds verified measurement ($verifiedPct%) by $gap percentage points. Requires site inspection and documentation review."
        }
        return null
    }

    fun checkBudgetEscalation(originalAmount: Double, revisedAmount: Double, amendmentCount: Int): String? {
        if (originalAmount <= 0.0) return null
        val pctIncrease = ((revisedAmount - originalAmount) / originalAmount) * 100.0
        return when {
            pctIncrease >= 15.0 -> "Budget variance requires review: Revised contract value is +${"%.1f".format(pctIncrease)}% above original sanctioned amount (${IndianFormatters.formatInrCompact(originalAmount)} → ${IndianFormatters.formatInrCompact(revisedAmount)})."
            amendmentCount >= 2 -> "Repeated contract amendments ($amendmentCount revisions) detected; requires senior audit review."
            else -> null
        }
    }

    /**
     * Road Re-excavation Index (REI) by Ward: Total Excavations / Total Road Kilometres
     */
    fun computeWardReiMetrics(roads: List<RoadSegment>): List<WardReiMetric> {
        return roads.groupBy { it.ward }
            .map { (ward, list) ->
                val totalKm = list.sumOf { it.lengthKm }.coerceAtLeast(0.1)
                val totalExc = list.sumOf { it.excavationCount }
                WardReiMetric(
                    ward = ward,
                    roadCount = list.size,
                    totalExcavations = totalExc,
                    totalKm = totalKm,
                    rei = totalExc.toDouble() / totalKm
                )
            }
            .sortedByDescending { it.rei }
    }

    /**
     * Computes contractor restoration performance history strictly from human-verified
     * inspections. Unverified pending inspections and raw AI estimates are excluded.
     */
    fun computeContractorRestorationHistory(
        inspections: List<RestorationInspection>
    ): List<ContractorRestorationHistory> {
        val verifiedOnly = inspections.filter { it.isVerified && it.contractorName.isNotBlank() }
        return verifiedOnly.groupBy { it.contractorName }
            .map { (name, list) ->
                val passed = list.count {
                    it.statusEnum == RestorationStatus.PASSED ||
                        it.statusEnum == RestorationStatus.REINSPECTION_COMPLETED
                }
                val defects = list.count { it.statusEnum == RestorationStatus.DEFECTS_IDENTIFIED }
                val rework = list.count { it.statusEnum == RestorationStatus.REWORK_REQUIRED }
                val reinspected = list.count { it.statusEnum == RestorationStatus.REINSPECTION_COMPLETED }
                val scored = list.filter { it.qualityScore > 0 }
                val avgScore = if (scored.isNotEmpty()) scored.map { it.qualityScore }.average().toInt() else 0
                val passRate = if (list.isNotEmpty()) (passed * 100) / list.size else 0
                ContractorRestorationHistory(
                    contractorName = name,
                    verifiedCount = list.size,
                    passedCount = passed,
                    defectsCount = defects,
                    reworkCount = rework,
                    reinspectedCount = reinspected,
                    avgQualityScore = avgScore,
                    passRatePct = passRate
                )
            }
            .sortedByDescending { it.avgQualityScore }
    }

    /**
     * Aggregates citizen-submitted scores separately for Companies (contractors)
     * and Tender Makers (awarding authorities). Kept separate from inspector-verified records.
     */
    fun computeCitizenEntityScores(
        ratings: List<CitizenQualityRating>
    ): Pair<List<CitizenEntityScoreSummary>, List<CitizenEntityScoreSummary>> {
        val byCompany = ratings.filter { it.companyName.isNotBlank() && it.companyScore in 1..5 }
            .groupBy { it.companyName }
            .map { (name, list) ->
                CitizenEntityScoreSummary(
                    entityName = name,
                    entityType = "COMPANY",
                    ratingCount = list.size,
                    avgScoreOutOfFive = list.map { it.companyScore }.average()
                )
            }
            .sortedByDescending { it.avgScoreOutOfFive }

        val byTenderMaker = ratings.filter { it.tenderMaker.isNotBlank() && it.tenderMakerScore in 1..5 }
            .groupBy { it.tenderMaker }
            .map { (name, list) ->
                CitizenEntityScoreSummary(
                    entityName = name,
                    entityType = "TENDER_MAKER",
                    ratingCount = list.size,
                    avgScoreOutOfFive = list.map { it.tenderMakerScore }.average()
                )
            }
            .sortedByDescending { it.avgScoreOutOfFive }

        return byCompany to byTenderMaker
    }
}
