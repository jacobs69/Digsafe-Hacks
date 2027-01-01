package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class UserRole(
    val displayName: String,
    val shortLabel: String,
    val badgeId: String,
    val defaultOrganisation: String,
    val summary: String
) {
    SUPER_ADMIN(
        displayName = "Super Administrator",
        shortLabel = "Super Admin",
        badgeId = "ADM-01",
        defaultOrganisation = "DigSafe State Infrastructure Directorate (Demo)",
        summary = "Full city-wide governance, organisations, audit logs, and analytics."
    ),
    MUNICIPAL_AUTHORITY(
        displayName = "Municipal Authority",
        shortLabel = "Municipal",
        badgeId = "BMC-officer-01",
        defaultOrganisation = "Brihanmumbai Municipal Corp — Roads Dept (Demo)",
        summary = "Review proposals, approve Joint Work Plans, contracts, and restorations."
    ),
    UTILITY_COMPANY(
        displayName = "Utility Company",
        shortLabel = "Utility",
        badgeId = "UTIL-01",
        defaultOrganisation = "Mumbai Hydraulic Engineering Dept (Demo)",
        summary = "Submit excavation proposals, view overlaps, and coordinate schedules."
    ),
    CONTRACTOR(
        displayName = "Contractor",
        shortLabel = "Contractor",
        badgeId = "CON-01",
        defaultOrganisation = "Sahyadri Infra Works Pvt. Ltd. (Demo)",
        summary = "Log daily progress, upload geo-tagged site evidence, and request inspections."
    ),
    TRAFFIC_AUTHORITY(
        displayName = "Traffic Authority",
        shortLabel = "Traffic",
        badgeId = "TRF-01",
        defaultOrganisation = "Mumbai Traffic Police Command (Demo)",
        summary = "Review lane closures, configure diversions, and publish official advisories."
    ),
    AUDITOR(
        displayName = "Auditor / Inspector",
        shortLabel = "Auditor",
        badgeId = "AUD-01",
        defaultOrganisation = "Municipal Audit & Vigilance Directorate (Demo)",
        summary = "Review financial anomalies, inspect restorations, and escalate discrepancies."
    ),
    CITIZEN(
        displayName = "Citizen",
        shortLabel = "Citizen",
        badgeId = "CL-01",
        defaultOrganisation = "Mumbai Public Portal (Demo)",
        summary = "View public road closures, diversion routes, and report roadwork issues."
    );

    companion object {
        fun safeFrom(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CITIZEN
    }
}

enum class UtilityCategory(val label: String, val defaultDepthM: Double) {
    WATER("Water Pipeline", 2.1),
    ELECTRICITY("Electricity Cable", 1.4),
    TELECOM("Telecom Fibre", 1.0),
    GAS("Gas Pipeline", 1.6),
    SEWERAGE("Sewerage Line", 2.6);

    companion object {
        fun safeFrom(raw: String?): UtilityCategory =
            entries.firstOrNull { it.name == raw } ?: WATER
    }
}

enum class CitizenIssueCategory(val label: String) {
    ROAD_DAMAGED("Road Damaged After Excavation"),
    TIMELINE_EXCEEDED("Work Exceeding Declared Timeline"),
    MISSING_BARRICADES("Missing Safety Barricades"),
    ABANDONED_EXCAVATION("Abandoned Excavation"),
    POOR_RESTORATION("Poor Road Restoration");

    companion object {
        fun safeFrom(raw: String?): CitizenIssueCategory =
            entries.firstOrNull { it.name == raw } ?: POOR_RESTORATION
    }
}

enum class RestorationStatus(val label: String) {
    PENDING_INSPECTION("Pending Inspection"),
    PASSED("Passed"),
    DEFECTS_IDENTIFIED("Defects Identified"),
    REWORK_REQUIRED("Rework Required"),
    REINSPECTION_COMPLETED("Reinspection Completed");

    val isVerifiedOutcome: Boolean
        get() = this != PENDING_INSPECTION

    companion object {
        fun safeFrom(raw: String?): RestorationStatus = when (raw?.uppercase()) {
            "PENDING", "PENDING_INSPECTION" -> PENDING_INSPECTION
            "APPROVED", "PASSED" -> PASSED
            "REJECTED", "DEFECTS_IDENTIFIED" -> DEFECTS_IDENTIFIED
            "REWORK_REQUIRED" -> REWORK_REQUIRED
            "REINSPECTION_COMPLETED" -> REINSPECTION_COMPLETED
            else -> PENDING_INSPECTION
        }
    }
}

val EXECUTION_STAGES = listOf(
    "1. Contract Awarded",
    "2. Work Scheduled",
    "3. Permission Confirmed",
    "4. Pre-Excavation Inspection",
    "5. Excavation Started",
    "6. Utility Work In Progress",
    "7. Underground Install Complete",
    "8. Backfilling Started",
    "9. Road Restoration Started",
    "10. Final Inspection Requested",
    "11. Restoration Approved",
    "12. Project Closed"
)

val RESTORATION_CHECKLIST_ITEMS = listOf(
    "Excavation completion record verified",
    "Utility installation & pressure/continuity confirmed",
    "Compacted backfilling density log approved",
    "Surface restoration geo-tagged photographs submitted",
    "Site quality control inspection report logged",
    "Municipal Engineer sign-off recorded",
    "Road reopening & lane marking confirmation"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val activeRole: String = UserRole.CITIZEN.name,
    val organisation: String = UserRole.CITIZEN.defaultOrganisation,
    val demoSeeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.safeFrom(activeRole)
}

@Keep
@IgnoreExtraProperties
data class RoadSegment(
    @DocumentId val id: String = "",
    val roadCode: String = "",
    val name: String = "",
    val city: String = "Mumbai",
    val ward: String = "",
    val category: String = "ARTERIAL",
    val lengthKm: Double = 1.0,
    val startX: Double = 0.1,
    val startY: Double = 0.1,
    val endX: Double = 0.9,
    val endY: Double = 0.1,
    val startCoord: String = "",
    val endCoord: String = "",
    val condition: String = "GOOD",
    val status: String = "OPEN",
    val excavationCount: Int = 0,
    val lastRestoredDate: String = "",
    val utilities: List<String> = emptyList(),
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    // Road Re-excavation Index = Excavation events / Road length in kilometres
    val reiScore: Double
        get() = if (lengthKm > 0.0) excavationCount.toDouble() / lengthKm else 0.0
}

@Keep
@IgnoreExtraProperties
data class WorkProposal(
    @DocumentId val id: String = "",
    val proposalCode: String = "",
    val projectName: String = "",
    val description: String = "",
    val utilityCategory: String = "WATER",
    val agencyName: String = "",
    val roadId: String = "",
    val roadName: String = "",
    val ward: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val durationDays: Int = 14,
    val lengthM: Double = 100.0,
    val widthM: Double = 1.5,
    val depthM: Double = 1.8,
    val contractorId: String = "",
    val contractorName: String = "",
    val estimatedCostInr: Double = 0.0,
    val status: String = "SUBMITTED",
    val executionStage: Int = 1,
    val reportedProgressPct: Int = 0,
    val verifiedProgressPct: Int = 0,
    val jointPlanId: String = "",
    val technicalSpecs: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JointWorkPlan(
    @DocumentId val id: String = "",
    val planCode: String = "",
    val title: String = "",
    val roadId: String = "",
    val roadName: String = "",
    val proposalIds: List<String> = emptyList(),
    val agencies: List<String> = emptyList(),
    val independentDays: Int = 60,
    val coordinatedDays: Int = 34,
    val daysSaved: Int = 26,
    val scheduleSummary: String = "",
    val safetyNotes: String = "",
    val meetingAgenda: String = "",
    val status: String = "DRAFT",
    val approvedBy: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContractRecord(
    @DocumentId val id: String = "",
    val contractCode: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val roadId: String = "",
    val contractorId: String = "",
    val contractorName: String = "",
    val awardingOrg: String = "",
    val tenderRef: String = "",
    val originalAmountInr: Double = 0.0,
    val revisedAmountInr: Double = 0.0,
    val billedAmountInr: Double = 0.0,
    val approvedAmountInr: Double = 0.0,
    val paidAmountInr: Double = 0.0,
    val retentionAmountInr: Double = 0.0,
    val startDate: String = "",
    val endDate: String = "",
    val scopeSummary: String = "",
    val amendmentCount: Int = 0,
    val milestoneCompletionPct: Int = 0,
    val status: String = "ACTIVE",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val variancePct: Double
        get() = if (originalAmountInr > 0.0) ((revisedAmountInr - originalAmountInr) / originalAmountInr) * 100.0 else 0.0
    val remainingBudgetInr: Double
        get() = (revisedAmountInr - paidAmountInr).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class ContractAmendment(
    @DocumentId val id: String = "",
    val contractId: String = "",
    val contractCode: String = "",
    val versionNumber: Int = 1,
    val previousAmountInr: Double = 0.0,
    val revisedAmountInr: Double = 0.0,
    val reason: String = "",
    val approvalAuthority: String = "",
    val approvalDate: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContractorProfile(
    @DocumentId val id: String = "",
    val companyName: String = "",
    val registrationNumber: String = "",
    val gstin: String = "",
    val contactPerson: String = "",
    val categories: List<String> = emptyList(),
    val activeContracts: Int = 0,
    val completedProjects: Int = 0,
    val onTimeRatePct: Int = 0,
    val avgDelayDays: Double = 0.0,
    val restorationAcceptancePct: Int = 0,
    val inspectionFailures: Int = 0,
    val reworkCount: Int = 0,
    val documentationScorePct: Int = 0,
    val verificationStatus: String = "VERIFIED",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkProgressReport(
    @DocumentId val id: String = "",
    val proposalId: String = "",
    val projectName: String = "",
    val roadId: String = "",
    val contractorName: String = "",
    val stageIndex: Int = 1,
    val stageLabel: String = "",
    val reportedPct: Int = 0,
    val verifiedPct: Int = 0,
    val workSummary: String = "",
    val quantityCompleted: String = "",
    val labourEquipment: String = "",
    val issuesEncountered: String = "",
    val gpsTag: String = "",
    val reportDate: String = "",
    val evidenceTag: String = "",
    val photoTag: String = "",
    val photoBase64: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RestorationInspection(
    @DocumentId val id: String = "",
    val inspectionCode: String = "",
    val proposalId: String = "",
    val projectName: String = "",
    val roadId: String = "",
    val roadName: String = "",
    val contractorName: String = "",
    val inspectorName: String = "",
    val checklistCompleted: Int = 0,
    val checklistTotal: Int = 7,
    val status: String = RestorationStatus.PENDING_INSPECTION.name,
    val defectsNotes: String = "",
    val inspectionDate: String = "",
    val aiObservationSummary: String = "",
    val qualityScore: Int = 0,
    val beforePhotoTag: String = "",
    val duringPhotoTag: String = "",
    val afterPhotoTag: String = "",
    val surfaceCracks: String = "",
    val unevenPatches: String = "",
    val exposedDebris: String = "",
    val missingFinishing: String = "",
    val beforeAfterDiff: String = "",
    val verifiedByHuman: Boolean = false,
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: RestorationStatus get() = RestorationStatus.safeFrom(status)
    val photoCount: Int
        get() = listOf(beforePhotoTag, duringPhotoTag, afterPhotoTag).count { it.isNotBlank() }
    val isVerified: Boolean
        get() = verifiedByHuman || statusEnum.isVerifiedOutcome
}

@Keep
@IgnoreExtraProperties
data class FinancialAlert(
    @DocumentId val id: String = "",
    val alertCode: String = "",
    val contractId: String = "",
    val contractCode: String = "",
    val roadId: String = "",
    val contractorName: String = "",
    val anomalyType: String = "",
    val flaggedMetric: String = "",
    val reason: String = "",
    val evidenceSummary: String = "",
    val severity: String = "MEDIUM",
    val reviewStatus: String = "OPEN",
    val auditorNotes: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CitizenReport(
    @DocumentId val id: String = "",
    val reportCode: String = "",
    val roadId: String = "",
    val roadName: String = "",
    val ward: String = "",
    val category: String = "POOR_RESTORATION",
    val description: String = "",
    val reporterName: String = "",
    val status: String = "SUBMITTED",
    val authorityResponse: String = "",
    val submittedDate: String = "",
    val photoTag: String = "",
    val photoBase64: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrafficAdvisory(
    @DocumentId val id: String = "",
    val advisoryCode: String = "",
    val roadId: String = "",
    val roadName: String = "",
    val ward: String = "",
    val durationText: String = "",
    val laneClosure: String = "",
    val trafficImpact: String = "MODERATE",
    val alternativeRoute: String = "",
    val responsibleAgency: String = "",
    val status: String = "PUBLISHED",
    val publishedDate: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "CONFLICT",
    val entityRef: String = "",
    val read: Boolean = false,
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorRole: String = "",
    val organisation: String = "",
    val action: String = "",
    val entityRef: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val reason: String = "",
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Derived deterministic models (not stored separately in Firestore)
data class ConflictAlert(
    val conflictId: String,
    val roadId: String,
    val roadName: String,
    val ward: String,
    val overlapType: String,
    val severity: String,
    val proposalIds: List<String>,
    val proposalCodes: List<String>,
    val agencies: List<String>,
    val dateWindow: String,
    val explanation: String,
    val suggestedAction: String
)

data class GanttPhase(
    val phaseNumber: Int,
    val agencyName: String,
    val utilityCategory: String,
    val taskLabel: String,
    val startDayOffset: Int,
    val durationDays: Int,
    val depthMeters: Double,
    val executionMode: String // "SEQUENTIAL" or "PARALLEL"
)

data class WardReiMetric(
    val ward: String,
    val roadCount: Int,
    val totalExcavations: Int,
    val totalKm: Double,
    val rei: Double
)

/**
 * Derived strictly from verified human inspections (NEVER from unverified AI predictions).
 */
data class ContractorRestorationHistory(
    val contractorName: String,
    val verifiedCount: Int,
    val passedCount: Int,
    val defectsCount: Int,
    val reworkCount: Int,
    val reinspectedCount: Int,
    val avgQualityScore: Int,
    val passRatePct: Int
)

@Keep
@IgnoreExtraProperties
data class CitizenQualityRating(
    @DocumentId val id: String = "",
    val proposalId: String = "",
    val proposalCode: String = "",
    val projectName: String = "",
    val roadId: String = "",
    val roadName: String = "",
    val tenderMaker: String = "",
    val companyName: String = "",
    val projectScore: Int = 0,
    val tenderMakerScore: Int = 0,
    val companyScore: Int = 0,
    val comment: String = "",
    val raterName: String = "",
    val submittedDate: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageOutOfFive: Double
        get() = (projectScore + tenderMakerScore + companyScore) / 3.0
}

data class CitizenEntityScoreSummary(
    val entityName: String,
    val entityType: String, // "COMPANY" or "TENDER_MAKER"
    val ratingCount: Int,
    val avgScoreOutOfFive: Double
)

// Indian Currency & IST Date Formatting Utilities
object IndianFormatters {
    private val decimalTwo = DecimalFormat("0.00")
    private val decimalOne = DecimalFormat("0.0")
    private val istZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    fun formatInrCompact(amount: Double): String {
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 10_000_000.0 -> "${sign}₹${decimalTwo.format(absVal / 10_000_000.0)} Cr"
            absVal >= 100_000.0 -> "${sign}₹${decimalTwo.format(absVal / 100_000.0)} L"
            absVal >= 1_000.0 -> "${sign}₹${decimalOne.format(absVal / 1_000.0)}K"
            else -> "${sign}₹${absVal.toLong()}"
        }
    }

    fun nowIstLabel(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm 'IST'", Locale.ENGLISH)
        sdf.timeZone = istZone
        return sdf.format(Date())
    }

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        sdf.timeZone = istZone
        return sdf.format(Date())
    }

    fun formatIsoToIndianDate(iso: String): String {
        if (iso.length < 10) return iso
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
            val formatter = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            val parsed = parser.parse(iso.take(10))
            if (parsed != null) formatter.format(parsed) else iso
        } catch (_: Exception) {
            iso
        }
    }
}
