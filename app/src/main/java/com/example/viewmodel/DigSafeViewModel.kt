package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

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
    val wardReiMetrics: List<WardReiMetric> = emptyList()
) {
    val activeRole: UserRole get() = profile.roleEnum
    val totalRoads: Int get() = roads.size
    val activeExcavations: Int get() = proposals.count { it.status == "IN_EXECUTION" }
    val upcomingExcavations: Int get() = proposals.count { it.status in listOf("SUBMITTED", "CONFLICT_DETECTED", "IN_COORDINATION", "APPROVED") }
    val needingCoordination: Int get() = conflicts.size
    val awaitingApproval: Int get() = proposals.count { it.status in listOf("SUBMITTED", "IN_COORDINATION") } + jointPlans.count { it.status == "DRAFT" }
    val ongoingRestoration: Int get() = proposals.count { it.status == "RESTORATION" } + inspections.count { it.status == "PENDING" }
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

data class ChatTurn(
    val isUser: Boolean,
    val text: String,
    val timestamp: String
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

    init {
        viewModelScope.launch {
            _seedingInProgress.value = true
            val res = repository.ensureWorkspaceSeeded(userDisplayName, initialRole)
            res.onFailure { err ->
                Log.e(TAG, "Failed to seed workspace", err)
                _snackbarMessage.value = "Workspace sync warning: ${err.localizedMessage ?: "Check connection"}"
            }
            _seedingInProgress.value = false
        }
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
        repository.observeAuditLogs(currentUserId)
    ) { citizen, traffic, notifications, logs ->
        GroupC(citizen, traffic, notifications, logs)
    }

    val workspaceState: StateFlow<WorkspaceState> = combine(coreGroupA, coreGroupB, coreGroupC) { a, b, c ->
        val hasWesternLine = a.roads.any { it.roadCode.startsWith("WL-ROAD-") }
        val activeRoads = if (hasWesternLine) a.roads.filter { it.roadCode.startsWith("WL-ROAD-") } else a.roads
        val activeRoadCodes = activeRoads.map { it.roadCode }.toSet()
        val activeProposals = if (hasWesternLine) a.proposals.filter { it.roadId in activeRoadCodes } else a.proposals
        val activeContracts = if (hasWesternLine) a.contracts.filter { it.roadId in activeRoadCodes } else a.contracts
        val activeContractIds = activeContracts.map { it.id }.toSet()
        val activeContractors = if (hasWesternLine) {
            b.contractors.filter { it.id.startsWith("WL-CONT-") }.ifEmpty { b.contractors }
        } else b.contractors
        val activeAmendments = if (hasWesternLine) b.amendments.filter { it.contractId in activeContractIds } else b.amendments
        val activeProgress = if (hasWesternLine) b.progress.filter { it.roadId in activeRoadCodes } else b.progress
        val activeAdvisories = if (hasWesternLine) c.traffic.filter { it.roadId in activeRoadCodes } else c.traffic
        val activeCitizenReports = if (hasWesternLine) c.citizen.filter { it.roadId in activeRoadCodes } else c.citizen
        val activeInspections = if (hasWesternLine) b.inspections.filter { it.roadId in activeRoadCodes } else b.inspections
        val activeAlerts = if (hasWesternLine) b.alerts.filter { it.roadId in activeRoadCodes } else b.alerts

        val sortedRoads = activeRoads.sortedBy { it.roadCode }
        val sortedProposals = activeProposals.sortedBy { it.proposalCode }
        val conflicts = DigSafeEngines.detectConflicts(sortedRoads, sortedProposals)
        val wardRei = DigSafeEngines.computeWardReiMetrics(sortedRoads)

        WorkspaceState.Ready(
            DigSafeWorkspaceData(
                profile = a.profile ?: UserProfile(
                    userId = currentUserId,
                    displayName = userDisplayName.ifBlank { "DigSafe User" },
                    activeRole = (initialRole ?: UserRole.MUNICIPAL_AUTHORITY).name,
                    organisation = (initialRole ?: UserRole.MUNICIPAL_AUTHORITY).defaultOrganisation,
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
                wardReiMetrics = wardRei
            )
        ) as WorkspaceState
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing DigSafe workspace", rootError)
        emit(WorkspaceState.Error(rootError.message ?: "Unable to connect to DigSafe database."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = WorkspaceState.Loading
    )

    private fun currentData(): DigSafeWorkspaceData? =
        (workspaceState.value as? WorkspaceState.Ready)?.data

    private fun currentRole(): UserRole =
        currentData()?.activeRole ?: UserRole.MUNICIPAL_AUTHORITY

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun switchRole(role: UserRole) {
        viewModelScope.launch {
            repository.switchActiveRole(role)
                .onSuccess { _snackbarMessage.value = "Switched Demo Role to ${role.displayName}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Role switch failed" }
        }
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
        evidenceTag: String
    ) {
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
                role = currentRole()
            ).onSuccess {
                val gap = reportedPct - verifiedPct
                _snackbarMessage.value = if (gap >= 15) {
                    "Progress logged — Discrepancy Alert (+${gap}%) auto-triggered for Auditor review!"
                } else {
                    "Daily progress logged for ${proposal.proposalCode}."
                }
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to submit progress."
            }
        }
    }

    fun decideRestoration(
        inspection: RestorationInspection,
        newStatus: String,
        checklistCount: Int,
        notes: String,
        aiObservation: String? = null
    ) {
        viewModelScope.launch {
            repository.decideRestorationInspection(
                inspection = inspection,
                newStatus = newStatus,
                checklistCompleted = checklistCount,
                notes = notes,
                aiObservation = aiObservation,
                role = currentRole()
            ).onSuccess {
                _snackbarMessage.value = if (newStatus == "APPROVED") {
                    "Restoration approved! ${inspection.roadId} marked RESTORED and reopened on Public Portal."
                } else {
                    "Inspection ${inspection.inspectionCode} marked $newStatus."
                }
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Inspection update failed."
            }
        }
    }

    fun submitCitizenReport(road: RoadSegment, category: CitizenIssueCategory, description: String, reporter: String) {
        if (description.trim().length < 6) {
            _snackbarMessage.value = "Please describe the roadwork issue (at least 6 characters)."
            return
        }
        viewModelScope.launch {
            repository.submitCitizenReport(road, category, description, reporter, currentRole())
                .onSuccess { _snackbarMessage.value = "Citizen report submitted for ${road.name} (queued for verification)." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Submission failed." }
        }
    }

    fun moderateCitizenReport(report: CitizenReport, newStatus: String, response: String) {
        viewModelScope.launch {
            repository.moderateCitizenReport(report, newStatus, response, currentRole())
                .onSuccess { _snackbarMessage.value = "${report.reportCode} updated to $newStatus." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Moderation failed." }
        }
    }

    fun publishAdvisory(advisory: TrafficAdvisory) {
        viewModelScope.launch {
            repository.publishTrafficAdvisory(advisory, currentRole())
                .onSuccess { _snackbarMessage.value = "Traffic Advisory ${advisory.advisoryCode} is now LIVE on Citizen Portal." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to publish advisory." }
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

        viewModelScope.launch {
            try {
                val contextStr = buildLivePlatformContext()
                val finalAnswer = aiRepository.streamIntelligenceAnswer(trimmed, contextStr) { partial ->
                    _aiChatState.value = AiStreamState.Streaming(partial)
                }
                if (finalAnswer.isNotBlank()) {
                    _chatHistory.value = _chatHistory.value + ChatTurn(
                        isUser = false,
                        text = finalAnswer,
                        timestamp = IndianFormatters.nowIstLabel()
                    )
                    _aiChatState.value = AiStreamState.Success(finalAnswer)
                } else {
                    _aiChatState.value = AiStreamState.Error("DIGSAFE Intelligence returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Intelligence query timed out", e)
                _aiChatState.value = AiStreamState.Error("Analysis timed out. Please retry your query.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Intelligence query failed", e)
                _aiChatState.value = AiStreamState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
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
                Log.e(TAG, "Tender extraction timed out", e)
                _tenderAiState.value = TenderAiState.Error("Document extraction timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tender extraction failed", e)
                _tenderAiState.value = TenderAiState.Error(e.localizedMessage ?: "Could not extract contract JSON.")
            }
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
                Log.e(TAG, "Vision comparison timed out", e)
                _visionAiState.value = AiStreamState.Error("Image comparison timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision comparison failed", e)
                _visionAiState.value = AiStreamState.Error(e.localizedMessage ?: "AI vision comparison failed.")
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
        val logs: List<AuditLog>
    )
}
