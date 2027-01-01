package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class DigSafeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun currentUid(): String? = auth.currentUser?.uid

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (auth.currentUser?.uid != uid) {
                        // Sign-out transitioned auth to null while listener was tearing down
                        return@catch
                    }
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (auth.currentUser?.uid != uid) {
                        return@catch
                    }
                    if (ex != null) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoads(uid: String) = observeSubcollection(uid, "roads", RoadSegment::class.java)
    fun observeProposals(uid: String) = observeSubcollection(uid, "proposals", WorkProposal::class.java)
    fun observeJointPlans(uid: String) = observeSubcollection(uid, "jointPlans", JointWorkPlan::class.java)
    fun observeContracts(uid: String) = observeSubcollection(uid, "contracts", ContractRecord::class.java)
    fun observeAmendments(uid: String) = observeSubcollection(uid, "amendments", ContractAmendment::class.java)
    fun observeContractors(uid: String) = observeSubcollection(uid, "contractors", ContractorProfile::class.java)
    fun observeProgressReports(uid: String) = observeSubcollection(uid, "progressReports", WorkProgressReport::class.java)
    fun observeInspections(uid: String) = observeSubcollection(uid, "inspections", RestorationInspection::class.java)
    fun observeFinancialAlerts(uid: String) = observeSubcollection(uid, "financialAlerts", FinancialAlert::class.java)
    fun observeCitizenReports(uid: String) = observeSubcollection(uid, "citizenReports", CitizenReport::class.java)
    fun observeTrafficAdvisories(uid: String) = observeSubcollection(uid, "trafficAdvisories", TrafficAdvisory::class.java)
    fun observeNotifications(uid: String) = observeSubcollection(uid, "notifications", AppNotification::class.java)
    fun observeAuditLogs(uid: String) = observeSubcollection(uid, "auditLogs", AuditLog::class.java)
    fun observeCitizenRatings(uid: String) = observeSubcollection(uid, "citizenRatings", CitizenQualityRating::class.java)

    /**
     * Initializes user profile and seeds the lightweight Mumbai Western Line dataset once.
     */
    suspend fun ensureWorkspaceSeeded(
        displayName: String,
        initialRole: UserRole? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val profilePath = "users/$uid"
        return try {
            val profileSnap = userDoc(uid).get().await()
            val westernRoadSnap = userDoc(uid).collection("roads").document("WL-ROAD-01").get().await()
            val westernContractSnap = userDoc(uid).collection("contracts").document("CON-WL-01").get().await()

            val allowedSelfRoles = setOf(
                UserRole.CITIZEN,
                UserRole.UTILITY_COMPANY,
                UserRole.MUNICIPAL_AUTHORITY,
                UserRole.AUDITOR,
                UserRole.TRAFFIC_AUTHORITY
            )
            val existingRole = profileSnap.getString("activeRole")?.let { UserRole.safeFrom(it) }
            val explicitRole = initialRole?.takeIf { it in allowedSelfRoles }
            val roleToSet = explicitRole ?: existingRole ?: UserRole.CITIZEN
            val safeName = displayName.ifBlank { "DigSafe User" }.take(100)
            val safeOrg = roleToSet.defaultOrganisation.take(120)
            val nowTs = FieldValue.serverTimestamp()

            // Step 1: Create profile on first login, or update role when user explicitly selects a domain at login
            if (!profileSnap.exists()) {
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "activeRole" to roleToSet.name,
                        "organisation" to safeOrg,
                        "demoSeeded" to true,
                        "createdAt" to nowTs,
                        "updatedAt" to nowTs
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>()
                if (explicitRole != null && explicitRole != existingRole) {
                    updates["activeRole"] = explicitRole.name
                    updates["organisation"] = explicitRole.defaultOrganisation.take(120)
                }
                if (profileSnap.getBoolean("demoSeeded") != true) {
                    updates["demoSeeded"] = true
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = nowTs
                    userDoc(uid).update(updates).await()
                }
            }

            // Step 2: Seed Batch 1 (Western Line Roads + Contractors + Proposals) only if not already seeded
            if (!westernRoadSnap.exists()) {
                val batch1 = db.batch()
                DigSafeSeedData.roads().forEach { (id, map) ->
                    batch1.set(
                        userDoc(uid).collection("roads").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.contractors().forEach { (id, map) ->
                    batch1.set(
                        userDoc(uid).collection("contractors").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.proposals().forEach { (id, map) ->
                    batch1.set(
                        userDoc(uid).collection("proposals").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                batch1.commit().await()
            }

            // Step 3: Seed Batch 2 (Contracts, Amendments, Progress, Inspections, Alerts, Reports, Advisories, Notifications, Audit Logs)
            if (!westernContractSnap.exists()) {
                val batch2 = db.batch()
                DigSafeSeedData.contracts().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("contracts").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.amendments().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("amendments").document(id),
                        map + mapOf("createdAt" to nowTs)
                    )
                }
                DigSafeSeedData.progressReports().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("progressReports").document(id),
                        map + mapOf("createdAt" to nowTs)
                    )
                }
                DigSafeSeedData.inspections().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("inspections").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.financialAlerts().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("financialAlerts").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.citizenReports().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("citizenReports").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.trafficAdvisories().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("trafficAdvisories").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.notifications().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("notifications").document(id),
                        map + mapOf("createdAt" to nowTs)
                    )
                }
                DigSafeSeedData.auditLogs().forEach { (id, map) ->
                    batch2.set(
                        userDoc(uid).collection("auditLogs").document(id),
                        map + mapOf("createdAt" to nowTs)
                    )
                }
                batch2.commit().await()
            }

            // Step 4: Seed Batch 3 (Central Line & Harbour Line corridors + BMC update notifications)
            val centralRoadSnap = userDoc(uid).collection("roads").document("CL-ROAD-01").get().await()
            if (!centralRoadSnap.exists()) {
                val batch3 = db.batch()
                DigSafeSeedData.centralAndHarbourRoads().forEach { (id, map) ->
                    batch3.set(
                        userDoc(uid).collection("roads").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.centralAndHarbourProposals().forEach { (id, map) ->
                    batch3.set(
                        userDoc(uid).collection("proposals").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.centralAndHarbourAdvisories().forEach { (id, map) ->
                    batch3.set(
                        userDoc(uid).collection("trafficAdvisories").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.centralAndHarbourNotifications().forEach { (id, map) ->
                    batch3.set(
                        userDoc(uid).collection("notifications").document(id),
                        map + mapOf("createdAt" to nowTs)
                    )
                }
                batch3.commit().await()
            }

            // Step 5: Seed Batch 4 (Goregaon Gajanan Maharaj Rd extended work + Mahim completed check)
            val goregaonGmSnap = userDoc(uid).collection("roads").document("WL-ROAD-11").get().await()
            if (!goregaonGmSnap.exists()) {
                val batch4 = db.batch()
                DigSafeSeedData.goregaonAndExtendedRoads().forEach { (id, map) ->
                    batch4.set(
                        userDoc(uid).collection("roads").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.goregaonAndExtendedProposals().forEach { (id, map) ->
                    batch4.set(
                        userDoc(uid).collection("proposals").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.goregaonAndExtendedContracts().forEach { (id, map) ->
                    batch4.set(
                        userDoc(uid).collection("contracts").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                DigSafeSeedData.goregaonAndExtendedNotifications().forEach { (id, map) ->
                    batch4.set(
                        userDoc(uid).collection("notifications").document(id),
                        map + mapOf("createdAt" to nowTs)
                    )
                }
                batch4.commit().await()
            }

            // Step 6: Seed Batch 5 (Verified Restoration Quality Score inspections for contractor history)
            val restQualitySnap = userDoc(uid).collection("inspections").document("INSP-WL-03").get().await()
            if (!restQualitySnap.exists()) {
                val batch5 = db.batch()
                DigSafeSeedData.restorationQualityInspections().forEach { (id, map) ->
                    batch5.set(
                        userDoc(uid).collection("inspections").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                batch5.commit().await()
            }

            // Step 7: Seed Batch 6 (Starter citizen ratings for project, tender maker & company)
            val ratingSnap = userDoc(uid).collection("citizenRatings").document("CRATE-WL-01").get().await()
            if (!ratingSnap.exists()) {
                val batch6 = db.batch()
                DigSafeSeedData.citizenRatings().forEach { (id, map) ->
                    batch6.set(
                        userDoc(uid).collection("citizenRatings").document(id),
                        map + mapOf("createdAt" to nowTs, "updatedAt" to nowTs)
                    )
                }
                batch6.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditAndNotification(
        uid: String,
        role: UserRole,
        action: String,
        entityRef: String,
        prevVal: String,
        newValue: String,
        reason: String,
        notifTitle: String? = null,
        notifMsg: String? = null,
        notifCategory: String = "APPROVAL"
    ) {
        val nowLabel = IndianFormatters.nowIstLabel()
        val nowTs = FieldValue.serverTimestamp()
        val batch = db.batch()
        val logId = "LOG-${UUID.randomUUID().toString().take(8).uppercase()}"
        batch.set(
            userDoc(uid).collection("auditLogs").document(logId),
            mapOf(
                "actorRole" to role.name,
                "organisation" to role.defaultOrganisation.take(140),
                "action" to action.take(160),
                "entityRef" to entityRef.take(80),
                "previousValue" to prevVal.take(300),
                "newValue" to newValue.take(300),
                "reason" to reason.take(600),
                "timestampLabel" to nowLabel,
                "createdAt" to nowTs
            )
        )
        if (!notifTitle.isNullOrBlank() && !notifMsg.isNullOrBlank()) {
            val nId = "NTF-${UUID.randomUUID().toString().take(8).uppercase()}"
            batch.set(
                userDoc(uid).collection("notifications").document(nId),
                mapOf(
                    "title" to notifTitle.take(160),
                    "message" to notifMsg.take(600),
                    "category" to notifCategory,
                    "entityRef" to entityRef.take(80),
                    "read" to false,
                    "timestampLabel" to nowLabel,
                    "createdAt" to nowTs
                )
            )
        }
        batch.commit().await()
    }


    suspend fun submitWorkProposal(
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
        technicalSpecs: String,
        hasOverlapConflict: Boolean,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "PROP-${UUID.randomUUID().toString().take(6).uppercase()}"
        val code = "PROP-2026-${(100..999).random()}"
        val path = "users/$uid/proposals/$docId"
        val initialStatus = if (hasOverlapConflict) "CONFLICT_DETECTED" else "SUBMITTED"

        return try {
            val nowTs = FieldValue.serverTimestamp()
            userDoc(uid).collection("proposals").document(docId).set(
                mapOf(
                    "proposalCode" to code,
                    "projectName" to projectName.trim().take(180),
                    "description" to description.trim().take(1200),
                    "utilityCategory" to utilityCategory.name,
                    "agencyName" to agencyName.trim().ifBlank { role.defaultOrganisation }.take(140),
                    "roadId" to road.roadCode,
                    "roadName" to road.name.take(160),
                    "ward" to road.ward.take(60),
                    "startDate" to startDate.take(20),
                    "endDate" to endDate.take(20),
                    "durationDays" to durationDays.coerceIn(1, 365),
                    "lengthM" to lengthM.coerceIn(1.0, 50000.0),
                    "widthM" to widthM.coerceIn(0.3, 30.0),
                    "depthM" to depthM.coerceIn(0.3, 20.0),
                    "contractorId" to (contractor?.id ?: "WL-CONT-01"),
                    "contractorName" to (contractor?.companyName ?: "Sahyadri Infra Works"),
                    "estimatedCostInr" to estimatedCostInr.coerceIn(0.0, 5_000_000_000.0),
                    "status" to initialStatus,
                    "executionStage" to 1,
                    "reportedProgressPct" to 0,
                    "verifiedProgressPct" to 0,
                    "technicalSpecs" to technicalSpecs.trim().take(1000),
                    "demoRecord" to true,
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            ).await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "SUBMITTED_WORK_PROPOSAL",
                entityRef = code,
                prevVal = "NONE",
                newValue = initialStatus,
                reason = if (hasOverlapConflict) "Spatial/temporal conflict detected on ${road.roadCode}" else "Submitted for municipal review on ${road.roadCode}",
                notifTitle = if (hasOverlapConflict) "Overlap Conflict Detected on ${road.roadCode}" else "New Work Proposal $code",
                notifMsg = "$projectName (${utilityCategory.label}) on ${road.name} marked as $initialStatus.",
                notifCategory = if (hasOverlapConflict) "CONFLICT" else "APPROVAL"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createJointWorkPlan(
        conflict: ConflictAlert,
        proposals: List<WorkProposal>,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val planId = "JWP-${conflict.roadId.replace("-", "")}-${(10..99).random()}"
        val planCode = "JWP-2026-${(10..99).random()}"
        val path = "users/$uid/jointPlans/$planId"
        val (indDays, coordDays, savedDays) = DigSafeEngines.calculateCoordinatedScheduleMetrics(proposals)
        val phases = DigSafeEngines.buildGanttPhases(proposals)

        val summary = phases.joinToString("\n") { ph ->
            "Phase ${ph.phaseNumber} (Day ${ph.startDayOffset + 1}–${ph.startDayOffset + ph.durationDays}): ${ph.agencyName} — ${ph.taskLabel} [${ph.executionMode}, ${ph.depthMeters}m depth]"
        }.take(1950)

        val hasGasElec = proposals.any { it.utilityCategory == "GAS" } && proposals.any { it.utilityCategory == "ELECTRICITY" }
        val safetyNotes = if (hasGasElec) {
            "Mandatory engineering constraint enforced: Gas pipeline and Electrical cable trenches separated sequentially with minimum 1.2m horizontal safety clearance. Deepest gravity lines execute first."
        } else {
            "Deep-to-shallow utility sequencing applied (Sewerage/Water first, followed by shallow Electricity/Telecom ducts). Unified single backfill & bituminous resurfacing prevents repeated excavation."
        }

        val agenda = "1. Confirm GIS utility depth clearance on ${conflict.roadId}.\n2. Lock contractor mobilization window ($coordDays coordinated days vs $indDays independent days).\n3. Align Mumbai Traffic Police lane diversion plan.\n4. Assign shared municipal QC inspector for single restoration sign-off."

        return try {
            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()
            batch.set(
                userDoc(uid).collection("jointPlans").document(planId),
                mapOf(
                    "planCode" to planCode,
                    "title" to "Joint Corridor Plan — ${conflict.roadName}".take(180),
                    "roadId" to conflict.roadId,
                    "roadName" to conflict.roadName.take(160),
                    "proposalIds" to proposals.map { it.id }.take(20),
                    "agencies" to conflict.agencies.take(12),
                    "independentDays" to indDays.coerceAtLeast(1),
                    "coordinatedDays" to coordDays.coerceAtLeast(1),
                    "daysSaved" to savedDays.coerceAtLeast(0),
                    "scheduleSummary" to summary,
                    "safetyNotes" to safetyNotes.take(1500),
                    "meetingAgenda" to agenda.take(2000),
                    "status" to "DRAFT",
                    "demoRecord" to true,
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            )
            proposals.forEach { prop ->
                if (prop.id.isNotBlank()) {
                    batch.update(
                        userDoc(uid).collection("proposals").document(prop.id),
                        mapOf(
                            "status" to "IN_COORDINATION",
                            "jointPlanId" to planId,
                            "updatedAt" to nowTs
                        )
                    )
                }
            }
            batch.commit().await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "CREATED_JOINT_WORK_PLAN",
                entityRef = planCode,
                prevVal = "CONFLICT_DETECTED",
                newValue = "DRAFT ($savedDays days saved)",
                reason = "Coordinated ${proposals.size} overlapping proposals on ${conflict.roadId}",
                notifTitle = "Joint Work Plan Drafted ($planCode)",
                notifMsg = "Coordinated ${proposals.size} agencies on ${conflict.roadName}; saves $savedDays days of citizen disruption.",
                notifCategory = "APPROVAL"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Approves Joint Work Plan, moves all linked proposals to APPROVED, updates Road status,
     * and publishes a simulated Public Traffic Advisory on the Citizen Portal!
     */
    suspend fun approveJointWorkPlan(
        plan: JointWorkPlan,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/jointPlans/${plan.id}"
        return try {
            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()
            batch.update(
                userDoc(uid).collection("jointPlans").document(plan.id),
                mapOf(
                    "status" to "APPROVED",
                    "approvedBy" to "${role.displayName} (${role.defaultOrganisation})".take(140),
                    "updatedAt" to nowTs
                )
            )
            plan.proposalIds.forEach { pId ->
                if (pId.isNotBlank()) {
                    batch.update(
                        userDoc(uid).collection("proposals").document(pId),
                        mapOf(
                            "status" to "APPROVED",
                            "executionStage" to 3,
                            "updatedAt" to nowTs
                        )
                    )
                }
            }
            if (plan.roadId.isNotBlank()) {
                batch.update(
                    userDoc(uid).collection("roads").document(plan.roadId),
                    mapOf(
                        "status" to "PARTIAL_CLOSURE",
                        "condition" to "UNDER_EXCAVATION",
                        "updatedAt" to nowTs
                    )
                )
            }
            // Publish public Traffic Advisory automatically upon Municipal Approval
            val advId = "ADV-${plan.roadId.replace("-", "")}-${(10..99).random()}"
            batch.set(
                userDoc(uid).collection("trafficAdvisories").document(advId),
                mapOf(
                    "advisoryCode" to "TRAF-${plan.planCode}".take(40),
                    "roadId" to plan.roadId.take(60),
                    "roadName" to plan.roadName.take(160),
                    "ward" to "Western Line",
                    "durationText" to "${plan.coordinatedDays} days coordinated window (Single Dig)".take(120),
                    "laneClosure" to "1 Lane Managed Utility Corridor (${plan.agencies.size} agencies phased)".take(140),
                    "trafficImpact" to "MODERATE",
                    "alternativeRoute" to "Use parallel arterial diversion — single coordinated closure saves ${plan.daysSaved} days".take(300),
                    "responsibleAgency" to "DigSafe Joint Utility Cell & Traffic Police".take(140),
                    "status" to "PUBLISHED",
                    "publishedDate" to IndianFormatters.todayIso(),
                    "demoRecord" to true,
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            )
            batch.commit().await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "APPROVED_JOINT_WORK_PLAN",
                entityRef = plan.planCode,
                prevVal = plan.status,
                newValue = "APPROVED + TRAFFIC ADVISORY PUBLISHED",
                reason = "Approved unified phased schedule saving ${plan.daysSaved} days on ${plan.roadId}",
                notifTitle = "Joint Plan ${plan.planCode} Approved",
                notifMsg = "Unified schedule on ${plan.roadName} approved and public traffic advisory published to Citizen Portal.",
                notifCategory = "TRAFFIC"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * BMC approves a single company plan directly, updates the Western Line map status,
     * and posts an official advisory to the Citizen Updates feed.
     */
    suspend fun approveSingleProposal(
        proposal: WorkProposal,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/proposals/${proposal.id}"
        return try {
            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()
            batch.update(
                userDoc(uid).collection("proposals").document(proposal.id),
                mapOf(
                    "status" to "APPROVED",
                    "executionStage" to 3,
                    "updatedAt" to nowTs
                )
            )
            if (proposal.roadId.isNotBlank()) {
                batch.update(
                    userDoc(uid).collection("roads").document(proposal.roadId),
                    mapOf(
                        "status" to "PLANNED_EXCAVATION",
                        "condition" to "UNDER_EXCAVATION",
                        "updatedAt" to nowTs
                    )
                )
            }
            val advId = "ADV-${proposal.roadId.replace("-", "")}-${(10..99).random()}"
            batch.set(
                userDoc(uid).collection("trafficAdvisories").document(advId),
                mapOf(
                    "advisoryCode" to "TRAF-${proposal.proposalCode}".take(40),
                    "roadId" to proposal.roadId.take(60),
                    "roadName" to proposal.roadName.take(160),
                    "ward" to proposal.ward.ifBlank { "Western Line" }.take(60),
                    "durationText" to "${proposal.startDate} to ${proposal.endDate} (${proposal.durationDays}d)".take(120),
                    "laneClosure" to "${proposal.utilityCategory} Pipeline Work — 1 Lane Managed".take(140),
                    "trafficImpact" to "MODERATE",
                    "alternativeRoute" to "Use parallel Western Express / S.V. Road stretch during work window".take(300),
                    "responsibleAgency" to "${proposal.agencyName} (BMC Approved)".take(140),
                    "status" to "PUBLISHED",
                    "publishedDate" to IndianFormatters.todayIso(),
                    "demoRecord" to true,
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs
                )
            )
            batch.commit().await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "BMC_APPROVED_AND_POSTED_PLAN",
                entityRef = proposal.proposalCode,
                prevVal = proposal.status,
                newValue = "APPROVED + CITIZEN ADVISORY LIVE",
                reason = "BMC verified pre-plan docs & posted ${proposal.projectName} to citizens",
                notifTitle = "BMC Approved: ${proposal.projectName}",
                notifMsg = "Published to citizens for ${proposal.roadName} (${proposal.startDate}–${proposal.endDate}).",
                notifCategory = "APPROVAL"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addContractAmendment(
        contract: ContractRecord,
        newRevisedAmountInr: Double,
        reason: String,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/contracts/${contract.id}"
        val nextVersion = contract.amendmentCount + 1
        val amdId = "AMD-${UUID.randomUUID().toString().take(6).uppercase()}"

        return try {
            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()
            // Immutable amendment version record
            batch.set(
                userDoc(uid).collection("amendments").document(amdId),
                mapOf(
                    "contractId" to contract.id,
                    "contractCode" to contract.contractCode,
                    "versionNumber" to nextVersion,
                    "previousAmountInr" to contract.revisedAmountInr,
                    "revisedAmountInr" to newRevisedAmountInr,
                    "reason" to reason.trim().take(1000),
                    "approvalAuthority" to role.defaultOrganisation.take(140),
                    "approvalDate" to IndianFormatters.todayIso(),
                    "demoRecord" to true,
                    "createdAt" to nowTs
                )
            )
            // Update contract revised amount while preserving originalAmountInr
            val anomalyReason = DigSafeEngines.checkBudgetEscalation(
                contract.originalAmountInr,
                newRevisedAmountInr,
                nextVersion
            )
            batch.update(
                userDoc(uid).collection("contracts").document(contract.id),
                mapOf(
                    "revisedAmountInr" to newRevisedAmountInr,
                    "amendmentCount" to nextVersion,
                    "status" to if (anomalyReason != null) "UNDER_REVIEW" else "AMENDED",
                    "updatedAt" to nowTs
                )
            )
            if (anomalyReason != null) {
                val alertId = "ANOM-${UUID.randomUUID().toString().take(5).uppercase()}"
                batch.set(
                    userDoc(uid).collection("financialAlerts").document(alertId),
                    mapOf(
                        "alertCode" to alertId,
                        "contractId" to contract.id,
                        "contractCode" to contract.contractCode,
                        "roadId" to contract.roadId,
                        "contractorName" to contract.contractorName.ifBlank { "Contractor" }.take(160),
                        "anomalyType" to "BUDGET_REVISION_ANOMALY",
                        "flaggedMetric" to "Revision #$nextVersion (${IndianFormatters.formatInrCompact(newRevisedAmountInr)})".take(160),
                        "reason" to anomalyReason.take(1200),
                        "evidenceSummary" to "Amendment v$nextVersion logged: ${reason.take(240)}".take(1200),
                        "severity" to "HIGH",
                        "reviewStatus" to "OPEN",
                        "auditorNotes" to "Auto-generated by DigSafe financial rules engine; requires human audit review.",
                        "demoRecord" to true,
                        "createdAt" to nowTs,
                        "updatedAt" to nowTs
                    )
                )
            }
            batch.commit().await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "RECORDED_CONTRACT_AMENDMENT",
                entityRef = contract.contractCode,
                prevVal = IndianFormatters.formatInrCompact(contract.revisedAmountInr),
                newValue = IndianFormatters.formatInrCompact(newRevisedAmountInr),
                reason = reason,
                notifTitle = if (anomalyReason != null) "Financial Anomaly Flagged on ${contract.contractCode}" else "Amendment v$nextVersion Recorded",
                notifMsg = anomalyReason ?: "Revised budget updated to ${IndianFormatters.formatInrCompact(newRevisedAmountInr)}.",
                notifCategory = if (anomalyReason != null) "ANOMALY" else "APPROVAL"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFinancialAlertStatus(
        alert: FinancialAlert,
        newStatus: String,
        auditorNotes: String,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/financialAlerts/${alert.id}"
        return try {
            userDoc(uid).collection("financialAlerts").document(alert.id).update(
                mapOf(
                    "reviewStatus" to newStatus,
                    "auditorNotes" to auditorNotes.trim().ifBlank { "Reviewed by ${role.displayName}" }.take(1200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "UPDATED_ANOMALY_REVIEW",
                entityRef = alert.alertCode,
                prevVal = alert.reviewStatus,
                newValue = newStatus,
                reason = auditorNotes.ifBlank { "Auditor action on ${alert.contractCode}" },
                notifTitle = "Audit Update: ${alert.alertCode} → $newStatus",
                notifMsg = "${alert.contractCode} (${alert.contractorName}): ${auditorNotes.take(120)}",
                notifCategory = "ANOMALY"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDailyProgress(
        proposal: WorkProposal,
        relatedContract: ContractRecord?,
        stageIndex: Int,
        reportedPct: Int,
        verifiedPct: Int,
        workSummary: String,
        quantityCompleted: String,
        labourEquipment: String,
        issues: String,
        evidenceTag: String,
        role: UserRole,
        photoTag: String = "",
        photoBase64: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val repId = "PRG-${UUID.randomUUID().toString().take(6).uppercase()}"
        val path = "users/$uid/progressReports/$repId"
        val safeStage = stageIndex.coerceIn(1, 12)
        val stageLabel = EXECUTION_STAGES.getOrElse(safeStage - 1) { "6. Utility Work In Progress" }

        return try {
            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()
            val reportPayload = mutableMapOf<String, Any>(
                "proposalId" to proposal.id,
                "projectName" to proposal.projectName.take(180),
                "roadId" to proposal.roadId,
                "contractorName" to proposal.contractorName.ifBlank { role.defaultOrganisation }.take(160),
                "stageIndex" to safeStage,
                "stageLabel" to stageLabel,
                "reportedPct" to reportedPct.coerceIn(0, 100),
                "verifiedPct" to verifiedPct.coerceIn(0, 100),
                "workSummary" to workSummary.trim().take(1000),
                "quantityCompleted" to quantityCompleted.trim().take(200),
                "labourEquipment" to labourEquipment.trim().take(200),
                "issuesEncountered" to issues.trim().take(600),
                "gpsTag" to "19.0145° N, 72.8160° E (Mumbai)",
                "reportDate" to IndianFormatters.todayIso(),
                "evidenceTag" to evidenceTag.ifBlank { "Geo-tagged Site Photo" }.take(120),
                "demoRecord" to true,
                "createdAt" to nowTs
            )
            if (photoTag.isNotBlank()) reportPayload["photoTag"] = photoTag.take(160)
            if (photoBase64.isNotBlank() && photoBase64.length <= ImageEncodingHelper.MAX_BASE64_LENGTH) {
                reportPayload["photoBase64"] = photoBase64
            }
            batch.set(
                userDoc(uid).collection("progressReports").document(repId),
                reportPayload
            )
            val newPropStatus = when {
                safeStage >= 12 -> "COMPLETED"
                safeStage >= 9 -> "RESTORATION"
                safeStage >= 5 -> "IN_EXECUTION"
                else -> proposal.status
            }
            batch.update(
                userDoc(uid).collection("proposals").document(proposal.id),
                mapOf(
                    "executionStage" to safeStage,
                    "reportedProgressPct" to reportedPct.coerceIn(0, 100),
                    "verifiedProgressPct" to verifiedPct.coerceIn(0, 100),
                    "status" to newPropStatus,
                    "updatedAt" to nowTs
                )
            )

            // Auto-detect progress discrepancy anomaly!
            val anomalyMsg = DigSafeEngines.checkProgressDiscrepancy(reportedPct, verifiedPct, relatedContract)
            if (anomalyMsg != null) {
                val alertId = "ANOM-${UUID.randomUUID().toString().take(5).uppercase()}"
                batch.set(
                    userDoc(uid).collection("financialAlerts").document(alertId),
                    mapOf(
                        "alertCode" to alertId,
                        "contractId" to (relatedContract?.id ?: proposal.id),
                        "contractCode" to (relatedContract?.contractCode ?: proposal.proposalCode),
                        "roadId" to proposal.roadId,
                        "contractorName" to proposal.contractorName.ifBlank { role.defaultOrganisation }.take(160),
                        "anomalyType" to "PROGRESS_VS_MEASUREMENT_DISCREPANCY",
                        "flaggedMetric" to "$reportedPct% reported vs $verifiedPct% verified (+${reportedPct - verifiedPct}% variance)".take(160),
                        "reason" to anomalyMsg.take(1200),
                        "evidenceSummary" to "Daily progress report $repId: $quantityCompleted".take(1200),
                        "severity" to "HIGH",
                        "reviewStatus" to "OPEN",
                        "auditorNotes" to "Auto-flagged for field verification.",
                        "demoRecord" to true,
                        "createdAt" to nowTs,
                        "updatedAt" to nowTs
                    )
                )
            }
            batch.commit().await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "SUBMITTED_PROGRESS_REPORT",
                entityRef = proposal.proposalCode,
                prevVal = "${proposal.reportedProgressPct}%",
                newValue = "$reportedPct% reported ($verifiedPct% verified)",
                reason = workSummary.take(250),
                notifTitle = if (anomalyMsg != null) "Discrepancy Flagged on ${proposal.proposalCode}" else "Progress Updated (${proposal.proposalCode})",
                notifMsg = anomalyMsg ?: "$stageLabel — $reportedPct% completed on ${proposal.roadName}.",
                notifCategory = if (anomalyMsg != null) "ANOMALY" else "PROGRESS"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadRestorationPhotos(
        inspection: RestorationInspection,
        beforePhotoTag: String,
        duringPhotoTag: String,
        afterPhotoTag: String,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/inspections/${inspection.id}"
        return try {
            val nowTs = FieldValue.serverTimestamp()
            userDoc(uid).collection("inspections").document(inspection.id).update(
                mapOf(
                    "beforePhotoTag" to beforePhotoTag.trim().take(160),
                    "duringPhotoTag" to duringPhotoTag.trim().take(160),
                    "afterPhotoTag" to afterPhotoTag.trim().take(160),
                    "updatedAt" to nowTs
                )
            ).await()
            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "UPLOADED_RESTORATION_PHOTOS",
                entityRef = inspection.inspectionCode,
                prevVal = "${inspection.photoCount}/3 photos",
                newValue = "${listOf(beforePhotoTag, duringPhotoTag, afterPhotoTag).count { it.isNotBlank() }}/3 photos",
                reason = "Contractor uploaded restoration evidence photos for ${inspection.roadName}",
                notifTitle = "Restoration Photos Uploaded (${inspection.inspectionCode})",
                notifMsg = "${inspection.roadName}: before/during/final photo set updated for inspection.",
                notifCategory = "RESTORATION"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun decideRestorationInspection(
        inspection: RestorationInspection,
        newStatus: String,
        checklistCompleted: Int,
        qualityScore: Int,
        notes: String,
        aiObservation: String?,
        surfaceCracks: String? = null,
        unevenPatches: String? = null,
        exposedDebris: String? = null,
        missingFinishing: String? = null,
        beforeAfterDiff: String? = null,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/inspections/${inspection.id}"
        val statusEnum = RestorationStatus.safeFrom(newStatus)
        val isVerifiedOutcome = statusEnum.isVerifiedOutcome
        val isRestoredPass = statusEnum == RestorationStatus.PASSED || statusEnum == RestorationStatus.REINSPECTION_COMPLETED
        return try {
            val nowTs = FieldValue.serverTimestamp()
            val batch = db.batch()
            val updateMap = mutableMapOf<String, Any>(
                "checklistCompleted" to checklistCompleted.coerceIn(0, 7),
                "qualityScore" to qualityScore.coerceIn(0, 100),
                "status" to newStatus,
                "defectsNotes" to notes.trim().take(1200),
                "inspectionDate" to IndianFormatters.todayIso(),
                "verifiedByHuman" to isVerifiedOutcome,
                "updatedAt" to nowTs
            )
            if (!aiObservation.isNullOrBlank()) updateMap["aiObservationSummary"] = aiObservation.take(1900)
            if (!surfaceCracks.isNullOrBlank()) updateMap["surfaceCracks"] = surfaceCracks.take(300)
            if (!unevenPatches.isNullOrBlank()) updateMap["unevenPatches"] = unevenPatches.take(300)
            if (!exposedDebris.isNullOrBlank()) updateMap["exposedDebris"] = exposedDebris.take(300)
            if (!missingFinishing.isNullOrBlank()) updateMap["missingFinishing"] = missingFinishing.take(300)
            if (!beforeAfterDiff.isNullOrBlank()) updateMap["beforeAfterDiff"] = beforeAfterDiff.take(400)
            batch.update(userDoc(uid).collection("inspections").document(inspection.id), updateMap)

            // When restoration is PASSED / APPROVED / REINSPECTION_COMPLETED, reopen road on Public Portal!
            if (isRestoredPass) {
                if (inspection.roadId.isNotBlank()) {
                    batch.update(
                        userDoc(uid).collection("roads").document(inspection.roadId),
                        mapOf(
                            "condition" to "GOOD",
                            "status" to "RESTORED",
                            "lastRestoredDate" to IndianFormatters.todayIso(),
                            "updatedAt" to nowTs
                        )
                    )
                }
                if (inspection.proposalId.isNotBlank()) {
                    batch.update(
                        userDoc(uid).collection("proposals").document(inspection.proposalId),
                        mapOf(
                            "status" to "COMPLETED",
                            "executionStage" to 12,
                            "verifiedProgressPct" to 100,
                            "updatedAt" to nowTs
                        )
                    )
                }
            }
            batch.commit().await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "RESTORATION_INSPECTION_$newStatus",
                entityRef = inspection.inspectionCode,
                prevVal = inspection.status,
                newValue = "$newStatus (QS $qualityScore)",
                reason = notes.ifBlank { "Inspection decision recorded for ${inspection.roadId}" },
                notifTitle = "Restoration ${inspection.inspectionCode}: ${statusEnum.label}",
                notifMsg = if (isRestoredPass) {
                    "${inspection.roadName} verified (QS $qualityScore/100) and reopened."
                } else {
                    "${inspection.roadName} marked ${statusEnum.label} (QS $qualityScore/100)."
                },
                notifCategory = "RESTORATION"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitCitizenReport(
        road: RoadSegment,
        category: CitizenIssueCategory,
        description: String,
        reporterName: String,
        role: UserRole,
        photoTag: String = "",
        photoBase64: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "CIT-${UUID.randomUUID().toString().take(6).uppercase()}"
        val code = "CIT-2026-${(100..999).random()}"
        val path = "users/$uid/citizenReports/$docId"
        return try {
            val nowTs = FieldValue.serverTimestamp()
            val payload = mutableMapOf<String, Any>(
                "reportCode" to code,
                "roadId" to road.roadCode,
                "roadName" to road.name.take(160),
                "ward" to road.ward.take(60),
                "category" to category.name,
                "description" to description.trim().take(1200),
                "reporterName" to reporterName.trim().ifBlank { "Mumbai Citizen" }.take(120),
                "status" to "SUBMITTED",
                "authorityResponse" to "Submitted to ${road.ward} engineering desk; awaiting authority verification.",
                "submittedDate" to IndianFormatters.todayIso(),
                "demoRecord" to false,
                "createdAt" to nowTs,
                "updatedAt" to nowTs
            )
            if (photoTag.isNotBlank()) payload["photoTag"] = photoTag.take(160)
            if (photoBase64.isNotBlank() && photoBase64.length <= ImageEncodingHelper.MAX_BASE64_LENGTH) {
                payload["photoBase64"] = photoBase64
            }
            userDoc(uid).collection("citizenReports").document(docId).set(payload).await()

            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "SUBMITTED_CITIZEN_REPORT",
                entityRef = code,
                prevVal = "NONE",
                newValue = if (photoBase64.isNotBlank()) "SUBMITTED (+PHOTO)" else "SUBMITTED",
                reason = "${category.label} reported on ${road.roadCode}",
                notifTitle = "Citizen Issue Reported ($code)",
                notifMsg = "${category.label} on ${road.name}${if (photoBase64.isNotBlank()) " with photo evidence" else ""} queued for moderation.",
                notifCategory = "RESTORATION"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderateCitizenReport(
        report: CitizenReport,
        newStatus: String,
        response: String,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/citizenReports/${report.id}"
        return try {
            userDoc(uid).collection("citizenReports").document(report.id).update(
                mapOf(
                    "status" to newStatus,
                    "authorityResponse" to response.trim().take(800),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "MODERATED_CITIZEN_REPORT",
                entityRef = report.reportCode,
                prevVal = report.status,
                newValue = newStatus,
                reason = response
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishTrafficAdvisory(
        advisory: TrafficAdvisory,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/trafficAdvisories/${advisory.id}"
        return try {
            userDoc(uid).collection("trafficAdvisories").document(advisory.id).update(
                mapOf(
                    "status" to "PUBLISHED",
                    "publishedDate" to IndianFormatters.todayIso(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "PUBLISHED_TRAFFIC_ADVISORY",
                entityRef = advisory.advisoryCode,
                prevVal = advisory.status,
                newValue = "PUBLISHED",
                reason = "Approved official diversion advisory for ${advisory.roadName}",
                notifTitle = "Traffic Advisory Live (${advisory.advisoryCode})",
                notifMsg = "Diversion route published for ${advisory.roadName}: ${advisory.alternativeRoute}",
                notifCategory = "TRAFFIC"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createDraftTrafficAdvisory(
        simulation: TrafficImpactResult,
        role: UserRole
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val advCode = "TADV-${UUID.randomUUID().toString().take(6).uppercase()}"
        val path = "users/$uid/trafficAdvisories/$advCode"
        val altRouteText = simulation.recommendedAltRoute?.let {
            "${simulation.scenario.shortCode}: ${it.name} (${it.ward})"
        } ?: "${simulation.scenario.shortCode}: Follow Traffic Police diversion signage"
        val impact = if (simulation.impactLevel in listOf("HIGH", "MODERATE", "LOW")) {
            simulation.impactLevel
        } else "MODERATE"
        val payload = mapOf(
            "advisoryCode" to advCode,
            "roadId" to simulation.targetRoad.roadCode.take(60),
            "roadName" to simulation.targetRoad.name.take(160),
            "ward" to simulation.targetRoad.ward.ifBlank { "Mumbai" }.take(60),
            "durationText" to "${simulation.durationDays}d (${IndianFormatters.formatIsoToIndianDate(simulation.startDateIso)} – ${IndianFormatters.formatIsoToIndianDate(simulation.endDateIso)})".take(120),
            "laneClosure" to "${simulation.closureMode.laneText} · ${simulation.scenario.title}".take(140),
            "trafficImpact" to impact,
            "alternativeRoute" to altRouteText.take(300),
            "responsibleAgency" to simulation.agenciesInvolved.joinToString(", ").ifBlank { "Mumbai Traffic Police" }.take(140),
            "status" to "DRAFT",
            "publishedDate" to IndianFormatters.todayIso(),
            "demoRecord" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            userDoc(uid).collection("trafficAdvisories").document(advCode).set(payload).await()
            writeAuditAndNotification(
                uid = uid,
                role = role,
                action = "SIMULATED_TRAFFIC_DRAFT",
                entityRef = advCode,
                prevVal = "NONE",
                newValue = "DRAFT (${simulation.scenario.shortCode})",
                reason = "What-if simulation draft (${simulation.disruptionScore}/100) for ${simulation.targetRoad.name}",
                notifTitle = "Traffic Plan Drafted ($advCode)",
                notifMsg = "${simulation.scenario.shortCode} simulated for ${simulation.targetRoad.name} (${simulation.durationDays}d, $impact impact).",
                notifCategory = "TRAFFIC"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            userDoc(uid).collection("notifications").document(notificationId).update(
                mapOf("read" to true)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitCitizenRating(
        proposal: WorkProposal,
        tenderMaker: String,
        companyName: String,
        projectScore: Int,
        tenderMakerScore: Int,
        companyScore: Int,
        comment: String,
        raterName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "CRATE-${UUID.randomUUID().toString().take(8).uppercase()}"
        val path = "users/$uid/citizenRatings/$docId"
        val cleanTenderMaker = tenderMaker.trim().ifBlank { proposal.agencyName }.take(160).padEnd(2, ' ')
        val cleanCompany = companyName.trim().ifBlank { proposal.contractorName.ifBlank { proposal.agencyName } }.take(160).padEnd(2, ' ')
        val cleanRater = raterName.trim().ifBlank { "Mumbai Citizen" }.take(120)
        val cleanComment = comment.trim().take(500)
        val payload = mapOf(
            "proposalId" to proposal.id.ifBlank { proposal.proposalCode }.take(80),
            "proposalCode" to proposal.proposalCode.ifBlank { proposal.id }.take(40),
            "projectName" to proposal.projectName.ifBlank { "Roadwork Project" }.take(180),
            "roadId" to proposal.roadId.ifBlank { "RD-00" }.take(60),
            "roadName" to proposal.roadName.ifBlank { "Mumbai Road" }.take(160),
            "tenderMaker" to cleanTenderMaker,
            "companyName" to cleanCompany,
            "projectScore" to projectScore.coerceIn(1, 5),
            "tenderMakerScore" to tenderMakerScore.coerceIn(1, 5),
            "companyScore" to companyScore.coerceIn(1, 5),
            "comment" to cleanComment,
            "raterName" to cleanRater,
            "submittedDate" to IndianFormatters.todayIso(),
            "demoRecord" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            userDoc(uid).collection("citizenRatings").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}

