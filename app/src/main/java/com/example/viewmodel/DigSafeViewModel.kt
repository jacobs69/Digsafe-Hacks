package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "DigSafeViewModel"

sealed interface WorkspaceState {
    data object Loading : WorkspaceState
    data class Ready(val data: DigSafeWorkspaceData) : WorkspaceState
    data class Error(val message: String) : WorkspaceState
}

data class DigSafeWorkspaceData(
    val profile: UserProfile = UserProfile(),
    val roads: List<RoadSegment> = emptyList(),
    val proposals: List<WorkProposal> = emptyList(),
    val jointPlans: List<JointWorkPlan> = emptyList(),
    val contracts: List<ContractRecord> = emptyList(),
    val amendments: List<ContractAmendment> = emptyList(),
    val contractors: List<ContractorProfile> = emptyList(),
    val progressReports: List<WorkProgressReport> = emptyList(),
    val inspections: List<RestorationInspection> = emptyList(),
    val financialAlerts: List<FinancialAlert> = emptyList(),
    val citizenReports: List<CitizenReport> = emptyList(),
    val trafficAdvisories: List<TrafficAdvisory> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val conflicts: List<ConflictAlert> = emptyList(),
    val wardReiMetrics: List<WardReiMetric> = emptyList(),
    val restorationHistory: List<ContractorRestorationHistory> = emptyList(),
    val citizenRatings: List<CitizenQualityRating> = emptyList(),
    val profileLoaded: Boolean = false
) {
    val activeRole: UserRole get() = profile.roleEnum
    val totalRoads: Int get() = roads.size
    val activeExcavations: Int get() = proposals.count { it.status == "IN_EXECUTION" }
    val upcomingExcavations: Int get() = proposals.count { it.status in listOf("SUBMITTED", "CONFLICT_DETECTED", "IN_COORDINATION", "APPROVED") }
    val needingCoordination: Int get() = conflicts.size
    val awaitingApproval: Int get() = proposals.count { it.status in listOf("SUBMITTED", "IN_COORDINATION") } + jointPlans.count { it.status == "DRAFT" }
    val ongoingRestoration: Int get() = proposals.count { it.status == "RESTORATION" } +
        inspections.count { it.status in listOf("PENDING", "PENDING_INSPECTION") }
    val delayedProjects: Int get() = proposals.count { it.reportedProgressPct - it.verifiedProgressPct >= 15 } + financialAlerts.count { it.severity == "HIGH" && it.reviewStatus != "RESOLVED" }
    val repeatHotspots: Int get() = roads.count { it.excavationCount >= 4 }
    val totalSanctionedInr: Double get() = contracts.sumOf { it.revisedAmountInr }
    val completedProjects: Int get() = proposals.count { it.status == "COMPLETED" } + contracts.count { it.status == "COMPLETED" }
    val unreadNotifications: Int get() = notifications.count { !it.read }
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

sealed interface TenderAiState {
    data object Idle : TenderAiState
    data object Loading : TenderAiState
    data class Success(val result: TenderAnalysisResult) : TenderAiState
    data class Error(val message: String) : TenderAiState
}

sealed interface RestorationVisionState {
    data object Idle : RestorationVisionState
    data object Loading : RestorationVisionState
    data class Success(val assessment: RestorationAiAssessment) : RestorationVisionState
    data class Error(val message: String) : RestorationVisionState
}

data class ChatTurn(
    val isUser: Boolean,
    val text: String,
    val timestamp: String,
    val matchedKeywords: List<String> = emptyList(),
    val sourceLabel: String = ""
)

class DigSafeViewModel(
    private val repository: DigSafeRepository,
    private val aiRepository: DigSafeAiRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val initialRole: UserRole? = null
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _seedingInProgress = MutableStateFlow(true)
    val seedingInProgress: StateFlow<Boolean> = _seedingInProgress.asStateFlow()

    // AI Assistant States
    private val _chatHistory = MutableStateFlow<List<ChatTurn>>(emptyList())
    val chatHistory: StateFlow<List<ChatTurn>> = _chatHistory.asStateFlow()

    private val _aiChatState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiChatState: StateFlow<AiStreamState> = _aiChatState.asStateFlow()

    private val _tenderAiState = MutableStateFlow<TenderAiState>(TenderAiState.Idle)
    val tenderAiState: StateFlow<TenderAiState> = _tenderAiState.asStateFlow()

    private val _visionAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val visionAiState: StateFlow<AiStreamState> = _visionAiState.asStateFlow()

    private val _restorationVisionState = MutableStateFlow<RestorationVisionState>(RestorationVisionState.Idle)
    val restorationVisionState: StateFlow<RestorationVisionState> = _restorationVisionState.asStateFlow()

    private val retryTrigger = MutableStateFlow(0)

    init {
        runWorkspaceSeed()
    }

    private fun runWorkspaceSeed() {
        viewModelScope.launch {
            _seedingInProgress.value = true
            val res = repository.ensureWorkspaceSeeded(userDisplayName, initialRole)
            res.onFailure { err ->
                if (repository.currentUid() != currentUserId) return@onFailure
                if (com.example.BuildConfig.DEBUG) {
                    Log.e(TAG, "Failed to seed workspace", err)
                }
                _snackbarMessage.value = "Unable to sync workspace. Please check your connection."
            }
            _seedingInProgress.value = false
        }
    }

    fun retrySync() {
        retryTrigger.update { it + 1 }
        runWorkspaceSeed()
    }

    private val coreGroupA = combine(
        repository.observeProfile(currentUserId),
        repository.observeRoads(currentUserId),
        repository.observeProposals(currentUserId),
        repository.observeJointPlans(currentUserId),
        repository.observeContracts(currentUserId)
    ) { profile, roads, proposals, plans, contracts ->
        GroupA(profile, roads, proposals, plans, contracts)
    }

    private val coreGroupB = combine(
        repository.observeAmendments(currentUserId),
        repository.observeContractors(currentUserId),
        repository.observeProgressReports(currentUserId),
        repository.observeInspections(currentUserId),
        repository.observeFinancialAlerts(currentUserId)
    ) { amendments, contractors, progress, inspections, alerts ->
        GroupB(amendments, contractors, progress, inspections, alerts)
    }

    private val coreGroupC = combine(
        repository.observeCitizenReports(currentUserId),
        repository.observeTrafficAdvisories(currentUserId),
        repository.observeNotifications(currentUserId),
        repository.observeAuditLogs(currentUserId),
        repository.observeCitizenRatings(currentUserId)
    ) { citizen, traffic, notifications, logs, ratings ->
        GroupC(citizen, traffic, notifications, logs, ratings)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val workspaceState: StateFlow<WorkspaceState> = retryTrigger.flatMapLatest {
        combine(coreGroupA, coreGroupB, coreGroupC) { a, b, c ->
            val hasMumbaiCorridors = a.roads.any {
                it.roadCode.startsWith("WL-ROAD-") || it.roadCode.startsWith("CL-ROAD-") || it.roadCode.startsWith("HL-ROAD-")
            }
            val activeRoads = if (hasMumbaiCorridors) {
                a.roads.filter {
                    it.roadCode.startsWith("WL-ROAD-") || it.roadCode.startsWith("CL-ROAD-") || it.roadCode.startsWith("HL-ROAD-")
                }
            } else a.roads
            val activeRoadCodes = activeRoads.map { it.roadCode }.toSet()
            val activeProposals = if (hasMumbaiCorridors) a.proposals.filter { it.roadId in activeRoadCodes } else a.proposals
            val activeContracts = if (hasMumbaiCorridors) a.contracts.filter { it.roadId in activeRoadCodes } else a.contracts
            val activeContractIds = activeContracts.map { it.id }.toSet()
            val activeContractors = if (hasMumbaiCorridors) {
                b.contractors.filter { it.id.startsWith("WL-CONT-") }.ifEmpty { b.contractors }
            } else b.contractors
            val activeAmendments = if (hasMumbaiCorridors) b.amendments.filter { it.contractId in activeContractIds } else b.amendments
            val activeProgress = if (hasMumbaiCorridors) b.progress.filter { it.roadId in activeRoadCodes } else b.progress
            val activeAdvisories = if (hasMumbaiCorridors) c.traffic.filter { it.roadId in activeRoadCodes } else c.traffic
            val activeCitizenReports = if (hasMumbaiCorridors) c.citizen.filter { it.roadId in activeRoadCodes } else c.citizen
            val activeInspections = if (hasMumbaiCorridors) b.inspections.filter { it.roadId in activeRoadCodes } else b.inspections
            val activeAlerts = if (hasMumbaiCorridors) b.alerts.filter { it.roadId in activeRoadCodes } else b.alerts

            val sortedRoads = activeRoads.sortedBy { it.roadCode }
            val sortedProposals = activeProposals.sortedBy { it.proposalCode }
            val conflicts = DigSafeEngines.detectConflicts(sortedRoads, sortedProposals)
            val wardRei = DigSafeEngines.computeWardReiMetrics(sortedRoads)
            val restorationHistory = DigSafeEngines.computeContractorRestorationHistory(activeInspections)

            WorkspaceState.Ready(
                DigSafeWorkspaceData(
                    profile = a.profile ?: UserProfile(
                        userId = currentUserId,
                        displayName = userDisplayName.ifBlank { "DigSafe User" },
                        activeRole = (initialRole ?: UserRole.CITIZEN).name,
                        organisation = (initialRole ?: UserRole.CITIZEN).defaultOrganisation,
                        demoSeeded = sortedRoads.isNotEmpty()
                    ),
                    roads = sortedRoads,
                    proposals = sortedProposals,
                    jointPlans = a.plans.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    contracts = activeContracts.sortedBy { it.contractCode },
                    amendments = activeAmendments.sortedByDescending { it.versionNumber },
                    contractors = activeContractors.sortedByDescending { it.onTimeRatePct },
                    progressReports = activeProgress.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    inspections = activeInspections.sortedBy { it.inspectionCode },
                    financialAlerts = activeAlerts.sortedByDescending {
                        when (it.severity) {
                            "HIGH" -> 3
                            "MEDIUM" -> 2
                            else -> 1
                        }
                    },
                    citizenReports = activeCitizenReports.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    trafficAdvisories = activeAdvisories.sortedBy { it.advisoryCode },
                    notifications = c.notifications.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    auditLogs = c.logs.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    conflicts = conflicts,
                    wardReiMetrics = wardRei,
                    restorationHistory = restorationHistory,
                    citizenRatings = c.ratings.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    profileLoaded = a.profile != null
                )
            ) as WorkspaceState
        }.onStart {
            emit(WorkspaceState.Loading)
        }.flowOn(Dispatchers.Default).catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (repository.currentUid() != currentUserId) return@catch
            val rootError = firestoreError ?: error
            if (com.example.BuildConfig.DEBUG) {
                Log.w(TAG, "Error observing DigSafe workspace", rootError)
            }
            emit(WorkspaceState.Error("Unable to connect to DigSafe database. Please check your connection and retry."))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = WorkspaceState.Loading
    )

    private fun currentData(): DigSafeWorkspaceData? =
        (workspaceState.value as? WorkspaceState.Ready)?.data

    private fun currentRole(): UserRole =
        currentData()?.activeRole ?: UserRole.CITIZEN

    private fun requireRole(vararg allowed: UserRole, actionLabel: String): Boolean {
        val role = currentRole()
        if (role in allowed) return true
        _snackbarMessage.value = "Your assigned role (${role.shortLabel}) is not authorized to $actionLabel."
        return false
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun submitProposal(
        projectName: String,
        description: String,
        utilityCategory: UtilityCategory,
        agencyName: String,
        road: RoadSegment,
        startDate: String,
        endDate: String,
        durationDays: Int,
        lengthM: Double,
        widthM: Double,
        depthM: Double,
        contractor: ContractorProfile?,
        estimatedCostInr: Double,
        technicalSpecs: String
    ) {
        if (!requireRole(UserRole.UTILITY_COMPANY, UserRole.MUNICIPAL_AUTHORITY, actionLabel = "submit excavation proposals")) {
            return
        }
        if (projectName.trim().length < 3) {
            _snackbarMessage.value = "Project name must be at least 3 characters."
            return
        }
        val data = currentData()
        val hasOverlap = data?.proposals?.any {
            it.roadId == road.roadCode && it.status !in listOf("COMPLETED", "REJECTED")
        } == true

        viewModelScope.launch {
            repository.submitWorkProposal(
                projectName = projectName,
                description = description,
                utilityCategory = utilityCategory,
                agencyName = agencyName,
                road = road,
                startDate = startDate,
                endDate = endDate,
                durationDays = durationDays,
                lengthM = lengthM,
                widthM = widthM,
                depthM = depthM,
                contractor = contractor,
                estimatedCostInr = estimatedCostInr,
                technicalSpecs = technicalSpecs,
                hasOverlapConflict = hasOverlap,
                role = currentRole()
            ).onSuccess {
                _snackbarMessage.value = if (hasOverlap) {
                    "Proposal saved — OVERLAP CONFLICT automatically detected on ${road.roadCode}!"
                } else {
                    "Work proposal submitted for ${road.roadCode}."
                }
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not submit proposal."
            }
        }
    }

    fun createJointPlanFromConflict(conflict: ConflictAlert) {
        if (!requireRole(UserRole.MUNICIPAL_AUTHORITY, actionLabel = "combine joint excavation plans")) return
        val data = currentData() ?: return
        val relatedProposals = data.proposals.filter { it.id in conflict.proposalIds || it.roadId == conflict.roadId }
            .filter { it.status !in listOf("COMPLETED", "REJECTED") }
        if (relatedProposals.isEmpty()) {
            _snackbarMessage.value = "No active proposals found for ${conflict.roadId}."
            return
        }
        viewModelScope.launch {
            repository.createJointWorkPlan(conflict, relatedProposals, currentRole())
                .onSuccess {
                    _snackbarMessage.value = "Joint Work Plan drafted for ${conflict.roadId}. Ready for Municipal Approval."
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to create Joint Work Plan."
                }
        }
    }

    fun approveJointPlan(plan: JointWorkPlan) {
        if (!requireRole(UserRole.MUNICIPAL_AUTHORITY, actionLabel = "approve joint work plans")) return
        viewModelScope.launch {
            repository.approveJointWorkPlan(plan, currentRole())
                .onSuccess {
                    _snackbarMessage.value = "Joint Plan ${plan.planCode} approved! Posted live to Citizens."
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Approval failed."
                }
        }
    }

    fun approveProposal(proposal: WorkProposal) {
        if (!requireRole(UserRole.MUNICIPAL_AUTHORITY, actionLabel = "approve work proposals")) return
        viewModelScope.launch {
            repository.approveSingleProposal(proposal, currentRole())
                .onSuccess {
                    _snackbarMessage.value = "Approved by BMC! Posted to Map & Citizen Alerts."
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Approval failed."
                }
        }
    }

    fun addContractAmendment(contract: ContractRecord, newAmountInr: Double, reason: String) {
        if (!requireRole(UserRole.MUNICIPAL_AUTHORITY, UserRole.AUDITOR, actionLabel = "record contract amendments")) return
        if (reason.trim().length < 3) {
            _snackbarMessage.value = "Please enter an amendment justification (min 3 chars)."
            return
        }
        viewModelScope.launch {
            repository.addContractAmendment(contract, newAmountInr, reason, currentRole())
                .onSuccess {
                    _snackbarMessage.value = "Amendment recorded for ${contract.contractCode} (immutable history preserved)."
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to record amendment."
                }
        }
    }

    fun updateAnomalyStatus(alert: FinancialAlert, newStatus: String, notes: String) {
        if (!requireRole(UserRole.AUDITOR, UserRole.MUNICIPAL_AUTHORITY, actionLabel = "update audit alerts")) return
        viewModelScope.launch {
            repository.updateFinancialAlertStatus(alert, newStatus, notes, currentRole())
                .onSuccess {
                    _snackbarMessage.value = "${alert.alertCode} updated to $newStatus and logged in Audit Trail."
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Could not update alert."
                }
        }
    }

    fun submitDailyProgress(
        proposal: WorkProposal,
        stageIndex: Int,
        reportedPct: Int,
        verifiedPct: Int,
        summary: String,
        quantity: String,
        labour: String,
        issues: String,
        evidenceTag: String,
        photoTag: String = "",
        photoBase64: String = ""
    ) {
        if (!requireRole(UserRole.UTILITY_COMPANY, UserRole.MUNICIPAL_AUTHORITY, UserRole.AUDITOR, actionLabel = "log field progress")) return
        if (summary.trim().length < 3) {
            _snackbarMessage.value = "Please enter a brief work summary."
            return
        }
        val contract = currentData()?.contracts?.firstOrNull { it.projectId == proposal.id || it.roadId == proposal.roadId }
        viewModelScope.launch {
            repository.submitDailyProgress(
                proposal = proposal,
                relatedContract = contract,
                stageIndex = stageIndex,
                reportedPct = reportedPct,
                verifiedPct = verifiedPct,
                workSummary = summary,
                quantityCompleted = quantity,
                labourEquipment = labour,
                issues = issues,
                evidenceTag = evidenceTag,
                role = currentRole(),
                photoTag = photoTag,
                photoBase64 = photoBase64
            ).onSuccess {
                val gap = reportedPct - verifiedPct
                val photoSuffix = if (photoBase64.isNotBlank()) " (photo saved to Firebase)" else ""
                _snackbarMessage.value = if (gap >= 15) {
                    "Progress logged — Discrepancy Alert (+${gap}%) auto-triggered$photoSuffix!"
                } else {
                    "Daily progress saved to Firebase for ${proposal.proposalCode}$photoSuffix."
                }
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to submit progress."
            }
        }
    }

    fun uploadRestorationPhotos(
        inspection: RestorationInspection,
        beforeTag: String,
        duringTag: String,
        afterTag: String
    ) {
        if (!requireRole(UserRole.UTILITY_COMPANY, UserRole.MUNICIPAL_AUTHORITY, UserRole.AUDITOR, actionLabel = "upload restoration evidence")) return
        viewModelScope.launch {
            repository.uploadRestorationPhotos(
                inspection = inspection,
                beforePhotoTag = beforeTag,
                duringPhotoTag = duringTag,
                afterPhotoTag = afterTag,
                role = currentRole()
            ).onSuccess {
                _snackbarMessage.value = "3-photo evidence saved for ${inspection.inspectionCode}."
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Photo record update failed."
            }
        }
    }

    fun decideRestoration(
        inspection: RestorationInspection,
        newStatus: String,
        checklistCount: Int,
        qualityScore: Int,
        notes: String,
        aiObservation: String? = null,
        surfaceCracks: String? = null,
        unevenPatches: String? = null,
        exposedDebris: String? = null,
        missingFinishing: String? = null,
        beforeAfterDiff: String? = null
    ) {
        if (!requireRole(UserRole.MUNICIPAL_AUTHORITY, UserRole.AUDITOR, actionLabel = "verify restoration inspections")) return
        val statusEnum = RestorationStatus.safeFrom(newStatus)
        viewModelScope.launch {
            repository.decideRestorationInspection(
                inspection = inspection,
                newStatus = newStatus,
                checklistCompleted = checklistCount,
                qualityScore = qualityScore,
                notes = notes,
                aiObservation = aiObservation,
                surfaceCracks = surfaceCracks,
                unevenPatches = unevenPatches,
                exposedDebris = exposedDebris,
                missingFinishing = missingFinishing,
                beforeAfterDiff = beforeAfterDiff,
                role = currentRole()
            ).onSuccess {
                _snackbarMessage.value = if (statusEnum == RestorationStatus.PASSED || statusEnum == RestorationStatus.REINSPECTION_COMPLETED) {
                    "${inspection.inspectionCode} verified (${statusEnum.label}, QS $qualityScore). Contractor history updated."
                } else {
                    "${inspection.inspectionCode} marked ${statusEnum.label} (QS $qualityScore)."
                }
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Inspection update failed."
            }
        }
    }

    fun submitCitizenReport(
        road: RoadSegment,
        category: CitizenIssueCategory,
        description: String,
        reporter: String,
        photoTag: String = "",
        photoBase64: String = ""
    ) {
        if (description.trim().length < 6) {
            _snackbarMessage.value = "Please describe the roadwork issue (at least 6 characters)."
            return
        }
        viewModelScope.launch {
            repository.submitCitizenReport(
                road = road,
                category = category,
                description = description,
                reporterName = reporter,
                role = currentRole(),
                photoTag = photoTag,
                photoBase64 = photoBase64
            ).onSuccess {
                val suffix = if (photoBase64.isNotBlank()) " with photo saved to Firebase." else " (saved to Firebase)."
                _snackbarMessage.value = "Citizen report submitted for ${road.name}$suffix"
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "Submission failed." }
        }
    }

    fun moderateCitizenReport(report: CitizenReport, newStatus: String, response: String) {
        if (!requireRole(UserRole.MUNICIPAL_AUTHORITY, UserRole.TRAFFIC_AUTHORITY, UserRole.AUDITOR, actionLabel = "moderate citizen reports")) return
        viewModelScope.launch {
            repository.moderateCitizenReport(report, newStatus, response, currentRole())
                .onSuccess { _snackbarMessage.value = "${report.reportCode} updated to $newStatus." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Moderation failed." }
        }
    }

    fun publishAdvisory(advisory: TrafficAdvisory) {
        if (!requireRole(UserRole.TRAFFIC_AUTHORITY, UserRole.MUNICIPAL_AUTHORITY, actionLabel = "publish traffic advisories")) return
        viewModelScope.launch {
            repository.publishTrafficAdvisory(advisory, currentRole())
                .onSuccess { _snackbarMessage.value = "Traffic Advisory ${advisory.advisoryCode} is now LIVE on Citizen Portal." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to publish advisory." }
        }
    }

    fun saveDraftAdvisory(simulation: TrafficImpactResult) {
        if (!requireRole(UserRole.TRAFFIC_AUTHORITY, UserRole.MUNICIPAL_AUTHORITY, actionLabel = "save traffic advisories")) return
        viewModelScope.launch {
            repository.createDraftTrafficAdvisory(simulation, currentRole())
                .onSuccess { _snackbarMessage.value = "Saved ${simulation.scenario.shortCode} draft advisory for ${simulation.targetRoad.name}." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save draft advisory." }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    // --- DIGSAFE INTELLIGENCE (FIREBASE AI LOGIC) ---

    private fun buildLivePlatformContext(): String {
        val d = currentData() ?: return "No workspace records loaded yet."
        val topRei = d.roads.sortedByDescending { it.reiScore }.take(6)
            .joinToString("; ") { "${it.roadCode} (${it.name}, ${it.ward}): ${it.excavationCount} digs, ${it.lengthKm}km, REI=${"%.2f".format(it.reiScore)}, status=${it.status}" }
        val conflictStr = d.conflicts.take(6)
            .joinToString("; ") { "${it.conflictId} on ${it.roadId}: ${it.agencies.joinToString("+")} [${it.proposalCodes.joinToString(",")}] (${it.dateWindow})" }
        val contractStr = d.contracts.take(8)
            .joinToString("; ") { "${it.contractCode} (${it.roadId}, ${it.contractorName}): orig=${IndianFormatters.formatInrCompact(it.originalAmountInr)}, rev=${IndianFormatters.formatInrCompact(it.revisedAmountInr)}, amendments=${it.amendmentCount}, milestone=${it.milestoneCompletionPct}%, status=${it.status}" }
        val anomalyStr = d.financialAlerts.take(6)
            .joinToString("; ") { "${it.alertCode} on ${it.contractCode} (${it.contractorName}): ${it.flaggedMetric} [status=${it.reviewStatus}]" }
        val inspStr = d.inspections.take(5)
            .joinToString("; ") { "${it.inspectionCode} on ${it.roadId} (${it.contractorName}): ${it.checklistCompleted}/7 checklist, status=${it.status}" }
        val wardStr = d.wardReiMetrics.take(5)
            .joinToString("; ") { "${it.ward}: ${it.totalExcavations} digs across ${"%.1f".format(it.totalKm)}km (REI=${"%.2f".format(it.rei)})" }

        return """
            SUMMARY: ${d.totalRoads} roads, ${d.proposals.size} proposals, ${d.conflicts.size} conflicts, ${d.jointPlans.size} joint plans, ${d.contracts.size} contracts (Total ${IndianFormatters.formatInrCompact(d.totalSanctionedInr)}), ${d.financialAlerts.size} financial alerts.
            TOP REPEAT-EXCAVATION ROADS (REI): $topRei
            WARD REI RANKING: $wardStr
            ACTIVE OVERLAP CONFLICTS: $conflictStr
            CONTRACTS: $contractStr
            FINANCIAL ANOMALY ALERTS: $anomalyStr
            RESTORATION INSPECTIONS: $inspStr
        """.trimIndent()
    }

    fun askDigSafeIntelligence(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val nowLabel = IndianFormatters.nowIstLabel()
        _chatHistory.value = _chatHistory.value + ChatTurn(isUser = true, text = trimmed, timestamp = nowLabel)
        _aiChatState.value = AiStreamState.Loading

        val workspace = currentData()

        viewModelScope.launch {
            val trieResult = workspace?.let {
                withContext(Dispatchers.Default) {
                    DigSafeTrieSeoEngine.analyzeQuery(trimmed, it)
                }
            }
            val detectedKeywords = trieResult?.detectedKeywords.orEmpty()
            try {
                val contextStr = buildString {
                    if (trieResult != null) {
                        appendLine(trieResult.focusedContextText)
                        appendLine()
                    }
                    append(buildLivePlatformContext())
                }
                val finalAnswer = aiRepository.streamIntelligenceAnswer(trimmed, contextStr) { partial ->
                    _aiChatState.value = AiStreamState.Streaming(cleanMarkdownText(partial))
                }
                val cleaned = cleanMarkdownText(finalAnswer)
                if (cleaned.isNotBlank()) {
                    _chatHistory.value = _chatHistory.value + ChatTurn(
                        isUser = false,
                        text = cleaned,
                        timestamp = IndianFormatters.nowIstLabel(),
                        matchedKeywords = detectedKeywords,
                        sourceLabel = "Trie + SEO · Gemini AI"
                    )
                    _aiChatState.value = AiStreamState.Success(cleaned)
                } else if (trieResult != null) {
                    _chatHistory.value = _chatHistory.value + ChatTurn(
                        isUser = false,
                        text = trieResult.instantAnswerText,
                        timestamp = IndianFormatters.nowIstLabel(),
                        matchedKeywords = detectedKeywords,
                        sourceLabel = "Trie + SEO · Live Firebase"
                    )
                    _aiChatState.value = AiStreamState.Success(trieResult.instantAnswerText)
                } else {
                    _aiChatState.value = AiStreamState.Error("DIGSAFE Intelligence returned an empty response.")
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException && trieResult != null) {
                    _chatHistory.value = _chatHistory.value + ChatTurn(
                        isUser = false,
                        text = trieResult.instantAnswerText,
                        timestamp = IndianFormatters.nowIstLabel(),
                        matchedKeywords = detectedKeywords,
                        sourceLabel = "Trie + SEO · Live Firebase"
                    )
                    _aiChatState.value = AiStreamState.Success(trieResult.instantAnswerText)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                if (com.example.BuildConfig.DEBUG) {
                    Log.w(TAG, "Cloud AI unavailable; serving Trie+SEO live Firebase match", e)
                }
                if (trieResult != null) {
                    _chatHistory.value = _chatHistory.value + ChatTurn(
                        isUser = false,
                        text = trieResult.instantAnswerText,
                        timestamp = IndianFormatters.nowIstLabel(),
                        matchedKeywords = detectedKeywords,
                        sourceLabel = "Trie + SEO · Live Firebase"
                    )
                    _aiChatState.value = AiStreamState.Success(trieResult.instantAnswerText)
                } else {
                    _aiChatState.value = AiStreamState.Error(formatAiError(e, "AI analysis failed."))
                }
            }
        }
    }

    private fun cleanMarkdownText(raw: String): String {
        return raw
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace(Regex("^\\s*\\*\\s+", RegexOption.MULTILINE), "• ")
            .replace(Regex("^\\s*-\\s+", RegexOption.MULTILINE), "• ")
            .trim()
    }

    fun analyzeTenderText(tenderText: String) {
        if (tenderText.trim().length < 15) {
            _tenderAiState.value = TenderAiState.Error("Please paste or use the sample tender/contract text (min 15 chars).")
            return
        }
        _tenderAiState.value = TenderAiState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.analyzeTenderDocumentStructured(tenderText)
                _tenderAiState.value = TenderAiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Tender extraction timed out", e)
                _tenderAiState.value = TenderAiState.Error("Document extraction timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Tender extraction failed", e)
                _tenderAiState.value = TenderAiState.Error(formatAiError(e, "Could not extract contract JSON."))
            }
        }
    }

    fun analyzeRestoration3Photos(
        roadCode: String,
        roadName: String,
        beforeBitmap: Bitmap,
        duringBitmap: Bitmap,
        afterBitmap: Bitmap
    ) {
        _restorationVisionState.value = RestorationVisionState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.analyzeRestorationPhotos(
                    roadCode = roadCode,
                    roadName = roadName,
                    beforeBitmap = beforeBitmap,
                    duringBitmap = duringBitmap,
                    afterBitmap = afterBitmap
                )
                _restorationVisionState.value = RestorationVisionState.Success(result)
            } catch (e: TimeoutCancellationException) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "3-photo restoration AI timed out", e)
                _restorationVisionState.value = RestorationVisionState.Error("Analysis timed out. Retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "3-photo restoration AI failed", e)
                _restorationVisionState.value = RestorationVisionState.Error(formatAiError(e, "AI analysis failed."))
            }
        }
    }

    private fun formatAiError(e: Exception, fallback: String): String {
        val raw = e.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        return if (raw.contains("app check", ignoreCase = true)) {
            "$raw\nRun inside the AI Studio preview (or register this device's debug token in Firebase App Check) for live Gemini calls."
        } else {
            raw
        }
    }

    fun compareRestorationPhotos(roadCode: String, roadName: String, beforeBitmap: Bitmap, afterBitmap: Bitmap) {
        _visionAiState.value = AiStreamState.Loading
        viewModelScope.launch {
            try {
                val fullText = aiRepository.compareSitePhotos(roadCode, roadName, beforeBitmap, afterBitmap) { partial ->
                    _visionAiState.value = AiStreamState.Streaming(partial)
                }
                if (fullText.isNotBlank()) {
                    _visionAiState.value = AiStreamState.Success(fullText)
                } else {
                    _visionAiState.value = AiStreamState.Error("Vision comparison returned empty output.")
                }
            } catch (e: TimeoutCancellationException) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Vision comparison timed out", e)
                _visionAiState.value = AiStreamState.Error("Image comparison timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (com.example.BuildConfig.DEBUG) Log.e(TAG, "Vision comparison failed", e)
                _visionAiState.value = AiStreamState.Error("AI vision comparison failed. Please retry.")
            }
        }
    }

    fun submitCitizenRating(
        proposal: WorkProposal,
        tenderMaker: String,
        companyName: String,
        projectScore: Int,
        tenderMakerScore: Int,
        companyScore: Int,
        comment: String
    ) {
        val rater = currentData()?.profile?.displayName?.ifBlank { "Mumbai Citizen" } ?: "Mumbai Citizen"
        viewModelScope.launch {
            repository.submitCitizenRating(
                proposal = proposal,
                tenderMaker = tenderMaker,
                companyName = companyName,
                projectScore = projectScore,
                tenderMakerScore = tenderMakerScore,
                companyScore = companyScore,
                comment = comment,
                raterName = rater
            ).onSuccess {
                _snackbarMessage.value = "Rating saved for ${proposal.projectName} ($projectScore/5)."
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save rating."
            }
        }
    }

    private data class GroupA(
        val profile: UserProfile?,
        val roads: List<RoadSegment>,
        val proposals: List<WorkProposal>,
        val plans: List<JointWorkPlan>,
        val contracts: List<ContractRecord>
    )

    private data class GroupB(
        val amendments: List<ContractAmendment>,
        val contractors: List<ContractorProfile>,
        val progress: List<WorkProgressReport>,
        val inspections: List<RestorationInspection>,
        val alerts: List<FinancialAlert>
    )

    private data class GroupC(
        val citizen: List<CitizenReport>,
        val traffic: List<TrafficAdvisory>,
        val notifications: List<AppNotification>,
        val logs: List<AuditLog>,
        val ratings: List<CitizenQualityRating>
    )
}
