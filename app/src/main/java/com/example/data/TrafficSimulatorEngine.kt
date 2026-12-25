package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class TrafficScenarioType(val shortCode: String, val title: String, val subtitle: String) {
    PLAN_A("Plan A", "Original Dates", "Proposed schedule"),
    PLAN_B("Plan B", "Shifted Window", "Rescheduled dates"),
    PLAN_C("Plan C", "Joint Agency", "Coordinated dig")
}

enum class TrafficClosureMode(val label: String, val severityWeight: Int, val laneText: String) {
    PARTIAL_1_LANE("1 Lane", 16, "Single lane closure"),
    HALF_ROAD("Half Road", 30, "50% carriageway closure"),
    FULL_CLOSURE("Full Closure", 48, "Full road closure")
}

data class NearbyDivertedRoad(
    val road: RoadSegment,
    val distanceKm: Double,
    val spilloverLevel: String, // "HIGH", "MODERATE", "LOW"
    val hasActiveWork: Boolean,
    val isRecommendedAlt: Boolean
)

data class TrafficImpactResult(
    val scenario: TrafficScenarioType,
    val targetRoad: RoadSegment,
    val primaryProposal: WorkProposal?,
    val startDateIso: String,
    val endDateIso: String,
    val durationDays: Int,
    val closureMode: TrafficClosureMode,
    val disruptionScore: Int, // 0..100 estimated indicator
    val impactLevel: String, // "LOW", "MODERATE", "HIGH"
    val affectedNearbyRoads: List<NearbyDivertedRoad>,
    val recommendedAltRoute: RoadSegment?,
    val recommendedAltNote: String,
    val overlappingWorks: List<WorkProposal>,
    val emergencyAccessStatus: String, // "CLEAR", "RESTRICTED", "BLOCKED"
    val emergencyAccessNote: String,
    val agenciesInvolved: List<String>,
    val daysSavedVsPlanA: Int,
    val summaryNote: String
)

object TrafficSimulatorEngine {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun simulateAllScenarios(
        targetRoad: RoadSegment,
        primaryProposal: WorkProposal?,
        allRoads: List<RoadSegment>,
        allProposals: List<WorkProposal>,
        durationDays: Int,
        closureMode: TrafficClosureMode,
        shiftDaysPlanB: Int
    ): Map<TrafficScenarioType, TrafficImpactResult> {
        val safeDays = durationDays.coerceIn(1, 45)
        val baseStart = primaryProposal?.startDate?.takeIf { it.length >= 10 } ?: IndianFormatters.todayIso()
        val baseEnd = addDays(baseStart, safeDays)

        val planA = evaluateScenario(
            scenario = TrafficScenarioType.PLAN_A,
            targetRoad = targetRoad,
            primaryProposal = primaryProposal,
            allRoads = allRoads,
            allProposals = allProposals,
            startDateIso = baseStart,
            endDateIso = baseEnd,
            durationDays = safeDays,
            closureMode = closureMode,
            planADurationDays = safeDays
        )

        val shiftedStart = addDays(baseStart, shiftDaysPlanB.coerceIn(7, 45))
        val shiftedEnd = addDays(shiftedStart, safeDays)
        val planB = evaluateScenario(
            scenario = TrafficScenarioType.PLAN_B,
            targetRoad = targetRoad,
            primaryProposal = primaryProposal,
            allRoads = allRoads,
            allProposals = allProposals,
            startDateIso = shiftedStart,
            endDateIso = shiftedEnd,
            durationDays = safeDays,
            closureMode = closureMode,
            planADurationDays = safeDays
        )

        // Plan C coordinates overlapping works on the same road (or closest corridor) into one shared window
        val coAgencies = planA.overlappingWorks
            .filter { it.roadId == targetRoad.roadCode }
            .ifEmpty { planA.overlappingWorks.take(2) }
        val combinedSeparateDays = safeDays + coAgencies.sumOf { it.durationDays.coerceAtLeast(3) }
        val coordinatedDays = if (coAgencies.isNotEmpty()) {
            (safeDays + (coAgencies.maxOf { it.durationDays } * 0.35).roundToInt()).coerceAtMost(combinedSeparateDays - 2).coerceAtLeast(safeDays)
        } else {
            (safeDays - (safeDays * 0.2).roundToInt()).coerceAtLeast(1)
        }
        val coordEnd = addDays(baseStart, coordinatedDays)
        val planCClosure = when {
            closureMode == TrafficClosureMode.FULL_CLOSURE -> TrafficClosureMode.HALF_ROAD
            else -> closureMode
        }
        val planC = evaluateScenario(
            scenario = TrafficScenarioType.PLAN_C,
            targetRoad = targetRoad,
            primaryProposal = primaryProposal,
            allRoads = allRoads,
            allProposals = allProposals,
            startDateIso = baseStart,
            endDateIso = coordEnd,
            durationDays = coordinatedDays,
            closureMode = planCClosure,
            planADurationDays = combinedSeparateDays
        )

        return mapOf(
            TrafficScenarioType.PLAN_A to planA,
            TrafficScenarioType.PLAN_B to planB,
            TrafficScenarioType.PLAN_C to planC
        )
    }

    private fun evaluateScenario(
        scenario: TrafficScenarioType,
        targetRoad: RoadSegment,
        primaryProposal: WorkProposal?,
        allRoads: List<RoadSegment>,
        allProposals: List<WorkProposal>,
        startDateIso: String,
        endDateIso: String,
        durationDays: Int,
        closureMode: TrafficClosureMode,
        planADurationDays: Int
    ): TrafficImpactResult {
        val targetMid = roadMidpoint(targetRoad)
        val nearbyCandidates = allRoads
            .filter { it.roadCode != targetRoad.roadCode }
            .map { road ->
                val dist = haversineKm(targetMid.first, targetMid.second, roadMidpoint(road).first, roadMidpoint(road).second)
                road to dist
            }
            .sortedBy { it.second }
            .take(4)

        val nearbyCodes = nearbyCandidates.map { it.first.roadCode }.toSet()

        // Find real proposals overlapping in date window on target or nearby corridors
        val rawOverlaps = allProposals.filter { prop ->
            if (prop.status in listOf("COMPLETED", "REJECTED")) return@filter false
            if (primaryProposal != null && prop.id == primaryProposal.id) return@filter false
            val onSameOrNearby = prop.roadId == targetRoad.roadCode || prop.roadId in nearbyCodes
            onSameOrNearby && windowsOverlap(startDateIso, endDateIso, prop.startDate, prop.endDate)
        }

        // For Plan C, works on the SAME road are merged into the single joint trench instead of remaining separate conflicts
        val remainingOverlaps = if (scenario == TrafficScenarioType.PLAN_C) {
            rawOverlaps.filter { it.roadId != targetRoad.roadCode }
        } else {
            rawOverlaps
        }

        val overlapRoadCodes = remainingOverlaps.map { it.roadId }.toSet()

        // Pick the cleanest alternative route (not overlapping, prefers arterial/sub-arterial/collector, closest reasonable)
        val recommendedAlt = nearbyCandidates
            .sortedWith(
                compareBy<Pair<RoadSegment, Double>>(
                    { if (it.first.roadCode in overlapRoadCodes) 1 else 0 },
                    { if (it.first.status in listOf("ACTIVE_EXCAVATION", "CLOSED", "PARTIAL_CLOSURE")) 1 else 0 },
                    { it.second }
                )
            )
            .firstOrNull()?.first

        val divertedList = nearbyCandidates.map { (road, distKm) ->
            val hasWork = road.roadCode in overlapRoadCodes || road.status in listOf("ACTIVE_EXCAVATION", "PARTIAL_CLOSURE")
            val isAlt = recommendedAlt?.roadCode == road.roadCode
            val spillover = when {
                isAlt && hasWork -> "HIGH"
                closureMode == TrafficClosureMode.FULL_CLOSURE && distKm <= 2.2 -> "HIGH"
                hasWork || distKm <= 1.8 -> "MODERATE"
                else -> "LOW"
            }
            NearbyDivertedRoad(
                road = road,
                distanceKm = distKm,
                spilloverLevel = spillover,
                hasActiveWork = hasWork,
                isRecommendedAlt = isAlt
            )
        }

        // Compute estimated disruption score (0..100)
        val categoryBase = when (targetRoad.category) {
            "ARTERIAL" -> 24
            "SUB_ARTERIAL" -> 18
            "COLLECTOR" -> 13
            else -> 8
        }
        val durationFactor = (durationDays * 1.4).roundToInt().coerceAtMost(20)
        val overlapPenalty = (remainingOverlaps.size * 11).coerceAtMost(28)
        val scenarioAdjustment = when (scenario) {
            TrafficScenarioType.PLAN_A -> 0
            TrafficScenarioType.PLAN_B -> if (remainingOverlaps.size < rawOverlaps.size) -10 else -6
            TrafficScenarioType.PLAN_C -> -14
        }
        val rawScore = categoryBase + closureMode.severityWeight + durationFactor + overlapPenalty + scenarioAdjustment
        val score = rawScore.coerceIn(12, 98)

        val impactLevel = when {
            score >= 68 -> "HIGH"
            score >= 42 -> "MODERATE"
            else -> "LOW"
        }

        val (emergencyStatus, emergencyNote) = when {
            closureMode == TrafficClosureMode.FULL_CLOSURE && (remainingOverlaps.isNotEmpty() || targetRoad.category == "ARTERIAL") ->
                "BLOCKED" to "Direct ambulance/fire lane blocked. Pre-clear ${recommendedAlt?.name ?: "adjacent arterial"} with Traffic Police."
            closureMode == TrafficClosureMode.FULL_CLOSURE ->
                "RESTRICTED" to "Full stretch closed; keep removable barricades at junctions for emergency entry."
            closureMode == TrafficClosureMode.HALF_ROAD && remainingOverlaps.isNotEmpty() ->
                "RESTRICTED" to "Choke-point risk from overlapping works. Maintain 3.5m clear emergency strip."
            else ->
                "CLEAR" to "At least one clear lane remains open for fire tender and ambulance passage."
        }

        val agencies = buildList {
            add(primaryProposal?.agencyName?.ifBlank { "BMC Roads" } ?: "BMC Roads")
            if (scenario == TrafficScenarioType.PLAN_C) {
                rawOverlaps.filter { it.roadId == targetRoad.roadCode }.forEach { add(it.agencyName) }
                if (size == 1 && rawOverlaps.isNotEmpty()) {
                    add(rawOverlaps.first().agencyName)
                }
            }
        }.distinct()

        val daysSaved = if (scenario == TrafficScenarioType.PLAN_C) {
            (planADurationDays - durationDays).coerceAtLeast(0)
        } else 0

        val altNote = if (recommendedAlt != null) {
            val altStatus = if (recommendedAlt.roadCode in overlapRoadCodes) "has concurrent work — monitor closely" else "clear of conflicting works"
            "Divert via ${recommendedAlt.name} (${"%.1f".format(haversineKm(targetMid.first, targetMid.second, roadMidpoint(recommendedAlt).first, roadMidpoint(recommendedAlt).second))} km, $altStatus)."
        } else {
            "Use nearest parallel arterial road with police marshals."
        }

        val summaryNote = when (scenario) {
            TrafficScenarioType.PLAN_A ->
                if (remainingOverlaps.isNotEmpty()) "Original dates clash with ${remainingOverlaps.size} nearby/same-road work(s)."
                else "Original window has no detected overlapping excavations."
            TrafficScenarioType.PLAN_B ->
                if (remainingOverlaps.isEmpty()) "Shifting dates clears all detected overlapping excavations."
                else "Shifting dates reduces exposure; ${remainingOverlaps.size} work(s) remain nearby."
            TrafficScenarioType.PLAN_C ->
                if (daysSaved > 0) "Shared trench with ${agencies.joinToString(" + ")} saves ~$daysSaved road-closure day(s)."
                else "Coordinated utility phasing keeps half carriageway open."
        }

        return TrafficImpactResult(
            scenario = scenario,
            targetRoad = targetRoad,
            primaryProposal = primaryProposal,
            startDateIso = startDateIso,
            endDateIso = endDateIso,
            durationDays = durationDays,
            closureMode = closureMode,
            disruptionScore = score,
            impactLevel = impactLevel,
            affectedNearbyRoads = divertedList,
            recommendedAltRoute = recommendedAlt,
            recommendedAltNote = altNote,
            overlappingWorks = remainingOverlaps,
            emergencyAccessStatus = emergencyStatus,
            emergencyAccessNote = emergencyNote,
            agenciesInvolved = agencies,
            daysSavedVsPlanA = daysSaved,
            summaryNote = summaryNote
        )
    }

    fun roadMidpoint(road: RoadSegment): Pair<Double, Double> {
        val pts = RoadGeometryResolver.immediatePathFor(road)
        if (pts.isNotEmpty()) {
            return pts[pts.size / 2]
        }
        val s = WebMercator.parseCoord(road.startCoord)
        val e = WebMercator.parseCoord(road.endCoord)
        return if (s != null && e != null) {
            ((s.first + e.first) / 2.0) to ((s.second + e.second) / 2.0)
        } else {
            19.0760 to 72.8777
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun windowsOverlap(s1: String, e1: String, s2: String, e2: String): Boolean {
        val dS1 = parseIso(s1) ?: return false
        val dE1 = parseIso(e1) ?: return false
        val dS2 = parseIso(s2) ?: return false
        val dE2 = parseIso(e2) ?: return false
        return dS1.time <= dE2.time && dS2.time <= dE1.time
    }

    private fun addDays(iso: String, days: Int): String {
        val base = parseIso(iso) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = base
            add(Calendar.DAY_OF_YEAR, days)
        }
        return isoFormat.format(cal.time)
    }

    private fun parseIso(raw: String): Date? {
        return try {
            if (raw.length < 10) null else isoFormat.parse(raw.take(10))
        } catch (_: Exception) {
            null
        }
    }
}

private object WebMercator {
    fun parseCoord(raw: String): Pair<Double, Double>? {
        val parts = raw.split(",")
        if (parts.size < 2) return null
        val lat = parts[0].trim().toDoubleOrNull() ?: return null
        val lng = parts[1].trim().toDoubleOrNull() ?: return null
        return lat to lng
    }
}
