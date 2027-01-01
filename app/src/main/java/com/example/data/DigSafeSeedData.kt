package com.example.data

import com.google.firebase.Timestamp

/**
 * Focused Mumbai Western Line Infrastructure Dataset (Churchgate -> Borivali West).
 * Keeps data lightweight, fast, and visually clear for mobile pipeline mapping.
 *
 * Includes 10 Western Line corridors, 4 contractors, 8 work proposals (active + upcoming + overlap),
 * 4 contracts, 3 inspections, 2 financial alerts, 4 citizen reports, and 5 traffic advisories.
 */
object DigSafeSeedData {

    fun roads(): List<Pair<String, Map<String, Any>>> {
        data class SeedRoad(
            val code: String, val name: String, val ward: String, val cat: String,
            val km: Double, val sx: Double, val sy: Double, val ex: Double, val ey: Double,
            val sCoord: String, val eCoord: String, val cond: String, val status: String,
            val excCount: Int, val restored: String, val utils: List<String>
        )

        // Real-world Mumbai Western Line corridors (accurate lat/lng for OpenStreetMap basemap alignment)
        val list = listOf(
            SeedRoad("WL-ROAD-01", "S.V. Road, Bandra West", "Bandra West (H-W)", "ARTERIAL", 2.1, 0.24, 0.54, 0.78, 0.54, "19.0510, 72.8388", "19.0668, 72.8371", "UNDER_EXCAVATION", "PLANNED_EXCAVATION", 5, "2026-08-14", listOf("WATER", "ELECTRICITY", "TELECOM", "SEWERAGE")),
            SeedRoad("WL-ROAD-02", "Linking Road, Khar West", "Khar West (H-W)", "SUB_ARTERIAL", 1.9, 0.28, 0.44, 0.76, 0.44, "19.0612, 72.8336", "19.0778, 72.8358", "CRITICAL", "ACTIVE_EXCAVATION", 4, "2026-09-02", listOf("ELECTRICITY", "GAS", "TELECOM")),
            SeedRoad("WL-ROAD-03", "Juhu Tara Rd, Santacruz W", "Juhu / Santacruz W", "SUB_ARTERIAL", 2.2, 0.22, 0.35, 0.72, 0.35, "19.0858, 72.8266", "19.1052, 72.8286", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 4, "2026-02-09", listOf("WATER", "TELECOM", "SEWERAGE")),
            SeedRoad("WL-ROAD-04", "S.V. Road, Andheri West", "Andheri West (K-W)", "ARTERIAL", 2.4, 0.20, 0.25, 0.82, 0.25, "19.1128, 72.8430", "19.1322, 72.8460", "RESTORATION_PENDING", "PLANNED_EXCAVATION", 5, "2026-01-20", listOf("WATER", "ELECTRICITY", "GAS", "TELECOM")),
            SeedRoad("WL-ROAD-05", "New Link Rd, Oshiwara–Goregaon", "Oshiwara / Goregaon", "ARTERIAL", 2.3, 0.26, 0.16, 0.78, 0.16, "19.1462, 72.8338", "19.1672, 72.8356", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 3, "2026-05-11", listOf("WATER", "GAS", "ELECTRICITY")),
            SeedRoad("WL-ROAD-06", "S.V. Road, Malad–Borivali W", "Malad / Borivali W", "SUB_ARTERIAL", 3.1, 0.30, 0.08, 0.74, 0.08, "19.1860, 72.8482", "19.2190, 72.8538", "FAIR", "PLANNED_EXCAVATION", 2, "2026-07-19", listOf("WATER", "TELECOM", "GAS")),
            SeedRoad("WL-ROAD-07", "Lady Jamshedji Rd, Mahim W", "Mahim West (G-N)", "ARTERIAL", 1.7, 0.32, 0.64, 0.74, 0.64, "19.0312, 72.8398", "19.0458, 72.8414", "GOOD", "RESTORED", 2, "2026-11-18", listOf("WATER", "ELECTRICITY", "TELECOM")),
            SeedRoad("WL-ROAD-08", "Gokhale Road, Dadar West", "Dadar West (G-N)", "SUB_ARTERIAL", 1.6, 0.26, 0.74, 0.78, 0.74, "19.0152, 72.8365", "19.0276, 72.8394", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 4, "2026-03-10", listOf("WATER", "SEWERAGE", "ELECTRICITY")),
            SeedRoad("WL-ROAD-09", "Dr. Annie Besant Rd, Worli", "Worli (G-South)", "ARTERIAL", 2.1, 0.22, 0.83, 0.74, 0.83, "18.9990, 72.8154", "19.0168, 72.8172", "RESTORATION_PENDING", "PARTIAL_CLOSURE", 5, "2026-04-22", listOf("WATER", "ELECTRICITY", "GAS", "TELECOM")),
            SeedRoad("WL-ROAD-10", "Veer Nariman Rd, Churchgate", "Churchgate (A)", "SUB_ARTERIAL", 1.2, 0.30, 0.92, 0.72, 0.92, "18.9324, 72.8256", "18.9316, 72.8342", "GOOD", "OPEN", 1, "2026-10-05", listOf("WATER", "ELECTRICITY", "TELECOM"))
        )

        return list.map { r ->
            r.code to mapOf(
                "roadCode" to r.code,
                "name" to r.name,
                "city" to "Mumbai Western Line",
                "ward" to r.ward,
                "category" to r.cat,
                "lengthKm" to r.km,
                "startX" to r.sx,
                "startY" to r.sy,
                "endX" to r.ex,
                "endY" to r.ey,
                "startCoord" to r.sCoord,
                "endCoord" to r.eCoord,
                "condition" to r.cond,
                "status" to r.status,
                "excavationCount" to r.excCount,
                "lastRestoredDate" to r.restored,
                "utilities" to r.utils,
                "demoRecord" to true
            )
        }
    }

    fun contractors(): List<Pair<String, Map<String, Any>>> {
        data class SeedC(
            val id: String, val name: String, val reg: String, val gst: String, val contact: String,
            val cats: List<String>, val active: Int, val done: Int, val onTime: Int,
            val delay: Double, val restore: Int, val fails: Int, val rework: Int, val docScore: Int, val status: String
        )
        val list = listOf(
            SeedC("WL-CONT-01", "Sahyadri Infra Works", "BMC-W-2019-441", "27AABCS4412K1Z4", "Rajesh Kulkarni", listOf("WATER", "SEWERAGE"), 2, 24, 74, 5.2, 78, 3, 4, 82, "UNDER_REVIEW"),
            SeedC("WL-CONT-02", "Konkan Power & Cable", "BMC-W-2018-209", "27AAACK9901M1Z2", "Meera Deshmukh", listOf("ELECTRICITY", "TELECOM"), 2, 31, 92, 1.8, 95, 1, 1, 96, "VERIFIED"),
            SeedC("WL-CONT-03", "Western Ghats Gas Corp", "BMC-W-2017-115", "27AAACW1184R1Z1", "Anil Sawant", listOf("GAS", "WATER"), 2, 28, 95, 1.1, 97, 0, 1, 98, "VERIFIED"),
            SeedC("WL-CONT-04", "Mumbai Civic Resurfacing", "BMC-W-2016-063", "27AAACM6620N1Z9", "Sunita Patil", listOf("ROADS", "TELECOM"), 2, 41, 88, 2.4, 93, 1, 2, 92, "VERIFIED")
        )
        return list.map { c ->
            c.id to mapOf(
                "companyName" to c.name,
                "registrationNumber" to c.reg,
                "gstin" to c.gst,
                "contactPerson" to c.contact,
                "categories" to c.cats,
                "activeContracts" to c.active,
                "completedProjects" to c.done,
                "onTimeRatePct" to c.onTime,
                "avgDelayDays" to c.delay,
                "restorationAcceptancePct" to c.restore,
                "inspectionFailures" to c.fails,
                "reworkCount" to c.rework,
                "documentationScorePct" to c.docScore,
                "verificationStatus" to c.status,
                "demoRecord" to true
            )
        }
    }

    fun proposals(): List<Pair<String, Map<String, Any>>> {
        data class SeedP(
            val id: String, val code: String, val name: String, val desc: String, val cat: String,
            val agency: String, val roadId: String, val roadName: String, val ward: String,
            val start: String, val end: String, val days: Int, val l: Double, val w: Double, val d: Double,
            val contId: String, val contName: String, val cost: Double, val status: String,
            val stage: Int, val repPct: Int, val verPct: Int, val specs: String
        )

        val list = listOf(
            // OVERLAP SCENARIO 1: Bandra West S.V. Road (3 companies proposing overlapping pipeline work)
            SeedP("WL-PROP-01", "WL-2026-01", "Water Main Upgrade (450mm)", "Replacing old cast-iron water feeder near Bandra Station West.", "WATER", "BMC Hydraulic Dept", "WL-ROAD-01", "S.V. Road, Bandra West", "Bandra West (H-W)", "2026-12-20", "2027-01-10", 21, 520.0, 1.6, 2.1, "WL-CONT-01", "Sahyadri Infra Works", 12500000.0, "CONFLICT_DETECTED", 2, 80, 52, "DOCS [5/5]: Trench GIS, Safety Plan, Traffic NOC, Utility Clearance, Bond"),
            SeedP("WL-PROP-02", "WL-2026-02", "33kV Underground Power Cable", "Twin XLPE power feeder ducting along Bandra West market stretch.", "ELECTRICITY", "Adani Electricity Mumbai", "WL-ROAD-01", "S.V. Road, Bandra West", "Bandra West (H-W)", "2026-12-23", "2027-01-12", 20, 480.0, 1.2, 1.4, "WL-CONT-02", "Konkan Power & Cable", 9800000.0, "CONFLICT_DETECTED", 2, 0, 0, "DOCS [5/5]: Trench GIS, Safety Plan, Traffic NOC, Utility Clearance, Bond"),
            SeedP("WL-PROP-03", "WL-2026-03", "5G Fibre Optical Ducting", "4-way HDPE telecom ducts along Bandra West footpath edge.", "TELECOM", "Jio / Airtel Fibre Cell", "WL-ROAD-01", "S.V. Road, Bandra West", "Bandra West (H-W)", "2026-12-26", "2027-01-08", 13, 600.0, 0.7, 1.0, "WL-CONT-04", "Mumbai Civic Resurfacing", 4200000.0, "CONFLICT_DETECTED", 2, 0, 0, "DOCS [5/5]: Trench GIS, Safety Plan, Traffic NOC, Utility Clearance, Bond"),

            // OVERLAP SCENARIO 2: Linking Road Khar West (Gas + Power clearance check)
            SeedP("WL-PROP-04", "WL-2026-04", "PNG Gas Pipeline Extension", "125mm MDPE domestic gas loop on Linking Road.", "GAS", "Mahanagar Gas (MGL)", "WL-ROAD-02", "Linking Road, Khar West", "Khar West (H-W)", "2026-12-22", "2027-01-06", 15, 360.0, 1.0, 1.6, "WL-CONT-03", "Western Ghats Gas Corp", 6800000.0, "CONFLICT_DETECTED", 2, 0, 0, "DOCS [5/5]: Trench GIS, Safety Plan, Traffic NOC, Utility Clearance, Bond"),
            SeedP("WL-PROP-05", "WL-2026-05", "11kV Feeder Cable Replacement", "Night-shift electrical feeder upgrade near Khar junction.", "ELECTRICITY", "Adani Electricity Mumbai", "WL-ROAD-02", "Linking Road, Khar West", "Khar West (H-W)", "2026-12-25", "2027-01-09", 15, 390.0, 1.1, 1.4, "WL-CONT-02", "Konkan Power & Cable", 7600000.0, "CONFLICT_DETECTED", 2, 0, 0, "DOCS [5/5]: Trench GIS, Safety Plan, Traffic NOC, Utility Clearance, Bond"),

            // ACTIVE WORK: Santacruz West, Goregaon West, Dadar West
            SeedP("WL-PROP-06", "WL-2026-06", "Storm Sewer Relining", "Rehabilitating 600mm storm drain before monsoon readiness.", "SEWERAGE", "BMC Storm Water Dept", "WL-ROAD-03", "Juhu Tara Rd, Santacruz W", "Santacruz W (H-W)", "2026-12-05", "2026-12-28", 23, 450.0, 1.8, 2.5, "WL-CONT-01", "Sahyadri Infra Works", 11400000.0, "IN_EXECUTION", 6, 68, 65, "DOCS [5/5]: Verified by BMC Ward H-W"),
            SeedP("WL-PROP-07", "WL-2026-07", "Goregaon Gas Valve Chamber", "Installing sectionalizing PNG safety valve on S.V. Road.", "GAS", "Mahanagar Gas (MGL)", "WL-ROAD-05", "S.V. Road, Goregaon West", "Goregaon W (P-S)", "2026-12-08", "2026-12-24", 16, 280.0, 1.2, 1.6, "WL-CONT-03", "Western Ghats Gas Corp", 5900000.0, "IN_EXECUTION", 7, 74, 72, "DOCS [5/5]: Verified by BMC Ward P-S"),

            // RESTORATION READY: Andheri West
            SeedP("WL-PROP-08", "WL-2026-08", "Andheri Link Rd Resurfacing", "Final asphalt resurfacing after utility duct completion.", "WATER", "BMC Roads & Water Cell", "WL-ROAD-04", "New Link Rd, Andheri West", "Andheri West (K-W)", "2026-11-22", "2026-12-17", 25, 720.0, 2.0, 1.8, "WL-CONT-04", "Mumbai Civic Resurfacing", 10800000.0, "RESTORATION", 10, 95, 93, "DOCS [5/5]: Ready for final BMC restoration QC")
        )

        return list.map { p ->
            p.id to mapOf(
                "proposalCode" to p.code,
                "projectName" to p.name,
                "description" to p.desc,
                "utilityCategory" to p.cat,
                "agencyName" to p.agency,
                "roadId" to p.roadId,
                "roadName" to p.roadName,
                "ward" to p.ward,
                "startDate" to p.start,
                "endDate" to p.end,
                "durationDays" to p.days,
                "lengthM" to p.l,
                "widthM" to p.w,
                "depthM" to p.d,
                "contractorId" to p.contId,
                "contractorName" to p.contName,
                "estimatedCostInr" to p.cost,
                "status" to p.status,
                "executionStage" to p.stage,
                "reportedProgressPct" to p.repPct,
                "verifiedProgressPct" to p.verPct,
                "jointPlanId" to "",
                "technicalSpecs" to p.specs,
                "demoRecord" to true
            )
        }
    }

    fun contracts(): List<Pair<String, Map<String, Any>>> {
        data class SeedCon(
            val id: String, val code: String, val propId: String, val name: String, val roadId: String,
            val contId: String, val contName: String, val org: String, val tender: String,
            val orig: Double, val rev: Double, val billed: Double, val appr: Double, val paid: Double,
            val ret: Double, val start: String, val end: String, val scope: String, val amends: Int,
            val milestone: Int, val status: String
        )
        val list = listOf(
            SeedCon("CON-WL-01", "CON-2026-01", "WL-PROP-01", "Bandra S.V. Road Water Main", "WL-ROAD-01", "WL-CONT-01", "Sahyadri Infra Works", "BMC Hydraulic Dept", "BMC/WL/2026/101", 12500000.0, 15200000.0, 10800000.0, 7400000.0, 6800000.0, 760000.0, "2026-12-01", "2027-01-20", "450mm DI pipeline & trench restoration", 2, 52, "UNDER_REVIEW"),
            SeedCon("CON-WL-02", "CON-2026-02", "WL-PROP-06", "Santacruz Storm Sewer Relining", "WL-ROAD-03", "WL-CONT-01", "Sahyadri Infra Works", "BMC Storm Water Dept", "BMC/WL/2026/102", 11400000.0, 11400000.0, 7400000.0, 7200000.0, 6800000.0, 570000.0, "2026-12-05", "2026-12-28", "600mm sewer line relining", 0, 65, "ACTIVE"),
            SeedCon("CON-WL-03", "CON-2026-03", "WL-PROP-07", "Goregaon PNG Valve Chamber", "WL-ROAD-05", "WL-CONT-03", "Western Ghats Gas Corp", "Mahanagar Gas (MGL)", "MGL/WL/2026/204", 5900000.0, 5900000.0, 4200000.0, 4200000.0, 3950000.0, 295000.0, "2026-12-08", "2026-12-24", "MDPE gas valve & telemetry chamber", 0, 72, "ACTIVE"),
            SeedCon("CON-WL-04", "CON-2026-04", "WL-PROP-08", "Andheri Link Rd Resurfacing", "WL-ROAD-04", "WL-CONT-04", "Mumbai Civic Resurfacing", "BMC Roads Dept", "BMC/WL/2026/109", 10800000.0, 11200000.0, 10200000.0, 9800000.0, 9100000.0, 560000.0, "2026-11-22", "2026-12-17", "DBM + BC bituminous surfacing", 1, 93, "ACTIVE")
        )
        return list.map { c ->
            c.id to mapOf(
                "contractCode" to c.code,
                "projectId" to c.propId,
                "projectName" to c.name,
                "roadId" to c.roadId,
                "contractorId" to c.contId,
                "contractorName" to c.contName,
                "awardingOrg" to c.org,
                "tenderRef" to c.tender,
                "originalAmountInr" to c.orig,
                "revisedAmountInr" to c.rev,
                "billedAmountInr" to c.billed,
                "approvedAmountInr" to c.appr,
                "paidAmountInr" to c.paid,
                "retentionAmountInr" to c.ret,
                "startDate" to c.start,
                "endDate" to c.end,
                "scopeSummary" to c.scope,
                "amendmentCount" to c.amends,
                "milestoneCompletionPct" to c.milestone,
                "status" to c.status,
                "demoRecord" to true
            )
        }
    }

    fun amendments(): List<Pair<String, Map<String, Any>>> = listOf(
        "AMD-WL-01" to mapOf(
            "contractId" to "CON-WL-01",
            "contractCode" to "CON-2026-01",
            "versionNumber" to 1,
            "previousAmountInr" to 12500000.0,
            "revisedAmountInr" to 13900000.0,
            "reason" to "Additional rock-cutting near Bandra Station West feeder",
            "approvalAuthority" to "BMC Hydraulic Chief Engineer",
            "approvalDate" to "2026-12-06",
            "demoRecord" to true
        ),
        "AMD-WL-02" to mapOf(
            "contractId" to "CON-WL-01",
            "contractCode" to "CON-2026-01",
            "versionNumber" to 2,
            "previousAmountInr" to 13900000.0,
            "revisedAmountInr" to 15200000.0,
            "reason" to "Extra dewatering pumps and trench shoring",
            "approvalAuthority" to "BMC Standing Committee",
            "approvalDate" to "2026-12-12",
            "demoRecord" to true
        )
    )

    fun progressReports(): List<Pair<String, Map<String, Any>>> = listOf(
        "PRG-WL-01" to mapOf(
            "proposalId" to "WL-PROP-01",
            "projectName" to "Water Main Upgrade (450mm)",
            "roadId" to "WL-ROAD-01",
            "contractorName" to "Sahyadri Infra Works",
            "stageIndex" to 6,
            "stageLabel" to "6. Utility Work In Progress",
            "reportedPct" to 80,
            "verifiedPct" to 52,
            "workSummary" to "Pipe laying claimed complete across 410m; BMC measurement confirmed 270m.",
            "quantityCompleted" to "270m verified / 520m total",
            "labourEquipment" to "14 workers, 1 excavator",
            "issuesEncountered" to "Billing vs field measurement gap flagged for audit",
            "gpsTag" to "19.0596° N, 72.8381° E (Bandra W)",
            "reportDate" to "2026-12-14",
            "evidenceTag" to "Bandra_Site_Log_01.jpg",
            "demoRecord" to true
        ),
        "PRG-WL-02" to mapOf(
            "proposalId" to "WL-PROP-06",
            "projectName" to "Storm Sewer Relining",
            "roadId" to "WL-ROAD-03",
            "contractorName" to "Sahyadri Infra Works",
            "stageIndex" to 6,
            "stageLabel" to "6. Utility Work In Progress",
            "reportedPct" to 68,
            "verifiedPct" to 65,
            "workSummary" to "GRP liner installed on Juhu Tara Road northbound lane.",
            "quantityCompleted" to "300m / 450m relined",
            "labourEquipment" to "10 workers, bypass pump",
            "issuesEncountered" to "High tide water ingress managed",
            "gpsTag" to "19.0942° N, 72.8261° E (Santacruz W)",
            "reportDate" to "2026-12-14",
            "evidenceTag" to "Santacruz_Log_02.jpg",
            "demoRecord" to true
        )
    )

    fun inspections(): List<Pair<String, Map<String, Any>>> = listOf(
        "INSP-WL-01" to mapOf(
            "inspectionCode" to "INSP-2026-01",
            "proposalId" to "WL-PROP-08",
            "projectName" to "Andheri Link Rd Resurfacing",
            "roadId" to "WL-ROAD-04",
            "roadName" to "New Link Rd, Andheri West",
            "contractorName" to "Mumbai Civic Resurfacing",
            "inspectorName" to "Eng. S. Deshpande (BMC K-W)",
            "checklistCompleted" to 6,
            "checklistTotal" to 7,
            "status" to "PENDING_INSPECTION",
            "defectsNotes" to "Bituminous layer looks uniform; awaiting final lane markings & sign-off.",
            "inspectionDate" to "2026-12-15",
            "aiObservationSummary" to "",
            "qualityScore" to 0,
            "beforePhotoTag" to "andheri_before_trench.jpg",
            "duringPhotoTag" to "andheri_during_subbase.jpg",
            "afterPhotoTag" to "andheri_after_surface.jpg",
            "surfaceCracks" to "",
            "unevenPatches" to "",
            "exposedDebris" to "",
            "missingFinishing" to "",
            "beforeAfterDiff" to "",
            "verifiedByHuman" to false,
            "demoRecord" to true
        ),
        "INSP-WL-02" to mapOf(
            "inspectionCode" to "INSP-2026-02",
            "proposalId" to "WL-PROP-07",
            "projectName" to "Goregaon Gas Valve Chamber",
            "roadId" to "WL-ROAD-05",
            "roadName" to "S.V. Road, Goregaon West",
            "contractorName" to "Western Ghats Gas Corp",
            "inspectorName" to "Eng. P. Joshi (BMC P-S)",
            "checklistCompleted" to 5,
            "checklistTotal" to 7,
            "status" to "PENDING_INSPECTION",
            "defectsNotes" to "Chamber cover flush check scheduled for tomorrow morning.",
            "inspectionDate" to "2026-12-15",
            "aiObservationSummary" to "",
            "qualityScore" to 0,
            "beforePhotoTag" to "goregaon_before_dig.jpg",
            "duringPhotoTag" to "goregaon_during_valve.jpg",
            "afterPhotoTag" to "",
            "surfaceCracks" to "",
            "unevenPatches" to "",
            "exposedDebris" to "",
            "missingFinishing" to "",
            "beforeAfterDiff" to "",
            "verifiedByHuman" to false,
            "demoRecord" to true
        )
    )

    fun restorationQualityInspections(): List<Pair<String, Map<String, Any>>> = listOf(
        "INSP-WL-03" to mapOf(
            "inspectionCode" to "INSP-2026-03",
            "proposalId" to "WL-PROP-10",
            "projectName" to "Mahim LJ Rd Fibre Trench & Remake",
            "roadId" to "WL-ROAD-07",
            "roadName" to "Lady Jamshedji Rd, Mahim W",
            "contractorName" to "Mumbai Civic Resurfacing",
            "inspectorName" to "Eng. R. Naik (BMC G-N)",
            "checklistCompleted" to 7,
            "checklistTotal" to 7,
            "status" to "PASSED",
            "defectsNotes" to "Flush bituminous seal, crisp lane markings, drainage kerb cleared.",
            "inspectionDate" to "2026-12-19",
            "aiObservationSummary" to "No major surface defects flagged. Verified by BMC Ward G-N engineer.",
            "qualityScore" to 92,
            "beforePhotoTag" to "mahim_before_excav.jpg",
            "duringPhotoTag" to "mahim_during_duct.jpg",
            "afterPhotoTag" to "mahim_after_final.jpg",
            "surfaceCracks" to "None observed",
            "unevenPatches" to "Flush within tolerance",
            "exposedDebris" to "Cleared",
            "missingFinishing" to "Lane markings complete",
            "beforeAfterDiff" to "Full trench restored to grade with continuous asphalt coat.",
            "verifiedByHuman" to true,
            "demoRecord" to true
        ),
        "INSP-WL-04" to mapOf(
            "inspectionCode" to "INSP-2026-04",
            "proposalId" to "CL-PROP-01",
            "projectName" to "Dadar E Feeder Main (600mm)",
            "roadId" to "CL-ROAD-01",
            "roadName" to "Dr. B.A. Road, Dadar East",
            "contractorName" to "Sahyadri Infra Works",
            "inspectorName" to "Eng. V. Sawant (BMC F-N)",
            "checklistCompleted" to 3,
            "checklistTotal" to 7,
            "status" to "DEFECTS_IDENTIFIED",
            "defectsNotes" to "Edge settlement near TT Circle & loose gravel left on kerb. Re-milling issued.",
            "inspectionDate" to "2026-12-20",
            "aiObservationSummary" to "Defects corroborated by field engineer inspection.",
            "qualityScore" to 58,
            "beforePhotoTag" to "dadar_before_cut.jpg",
            "duringPhotoTag" to "dadar_during_pipe.jpg",
            "afterPhotoTag" to "dadar_after_patch.jpg",
            "surfaceCracks" to "Hairline longitudinal crack (4m)",
            "unevenPatches" to "18mm dip along trench seam",
            "exposedDebris" to "Loose aggregate at storm kerb",
            "missingFinishing" to "Thermoplastic stripe missing",
            "beforeAfterDiff" to "Patch darker and recessed vs pre-excavation deck.",
            "verifiedByHuman" to true,
            "demoRecord" to true
        ),
        "INSP-WL-05" to mapOf(
            "inspectionCode" to "INSP-2026-05",
            "proposalId" to "CL-PROP-03",
            "projectName" to "Ghatkopar Storm Drain Fix",
            "roadId" to "CL-ROAD-03",
            "roadName" to "LBS Marg, Ghatkopar West",
            "contractorName" to "Sahyadri Infra Works",
            "inspectorName" to "Eng. M. Kulkarni (BMC N)",
            "checklistCompleted" to 7,
            "checklistTotal" to 7,
            "status" to "REINSPECTION_COMPLETED",
            "defectsNotes" to "Second pass after compaction rework passed density and smoothness checks.",
            "inspectionDate" to "2026-12-21",
            "aiObservationSummary" to "Post-rework surface uniform. Approved after human reinspection.",
            "qualityScore" to 86,
            "beforePhotoTag" to "ghatkopar_before.jpg",
            "duringPhotoTag" to "ghatkopar_rework.jpg",
            "afterPhotoTag" to "ghatkopar_reinspected.jpg",
            "surfaceCracks" to "Sealed",
            "unevenPatches" to "Re-leveled & compacted",
            "exposedDebris" to "Cleared",
            "missingFinishing" to "Edge seal applied",
            "beforeAfterDiff" to "Rework resolved initial settlement; matches adjacent carriageway.",
            "verifiedByHuman" to true,
            "demoRecord" to true
        ),
        "INSP-WL-06" to mapOf(
            "inspectionCode" to "INSP-2026-06",
            "proposalId" to "WL-PROP-09",
            "projectName" to "Stormwater & Water Feeder Pipeline",
            "roadId" to "WL-ROAD-11",
            "roadName" to "Gajanan Maharaj Rd, Goregaon West",
            "contractorName" to "Sahyadri Infra Works",
            "inspectorName" to "Eng. P. Joshi (BMC P-S)",
            "checklistCompleted" to 2,
            "checklistTotal" to 7,
            "status" to "REWORK_REQUIRED",
            "defectsNotes" to "Temporary cold-mix sinking after heavy traffic; hot-mix rework ordered.",
            "inspectionDate" to "2026-12-22",
            "aiObservationSummary" to "Requires contractor rework prior to reopening.",
            "qualityScore" to 44,
            "beforePhotoTag" to "gajanan_before.jpg",
            "duringPhotoTag" to "gajanan_during.jpg",
            "afterPhotoTag" to "gajanan_temp_patch.jpg",
            "surfaceCracks" to "Alligator cracking on patch edge",
            "unevenPatches" to "25mm subsidence near junction",
            "exposedDebris" to "Excavated spoil on footpath",
            "missingFinishing" to "No tack coat or final BC layer",
            "beforeAfterDiff" to "Surface degraded compared to original paved lane.",
            "verifiedByHuman" to true,
            "demoRecord" to true
        )
    )

    fun financialAlerts(): List<Pair<String, Map<String, Any>>> = listOf(
        "ANOM-WL-01" to mapOf(
            "alertCode" to "ANOM-001",
            "contractId" to "CON-WL-01",
            "contractCode" to "CON-2026-01",
            "roadId" to "WL-ROAD-01",
            "contractorName" to "Sahyadri Infra Works",
            "anomalyType" to "PROGRESS_VS_MEASUREMENT_DISCREPANCY",
            "flaggedMetric" to "80% reported vs 52% verified (+28% gap)",
            "reason" to "Contractor claim exceeds field-verified pipeline length by 28%.",
            "evidenceSummary" to "Bandra S.V. Road field measurement sheet vs RA Bill #3.",
            "severity" to "HIGH",
            "reviewStatus" to "OPEN",
            "auditorNotes" to "Requires BMC engineer re-measurement before bill release.",
            "demoRecord" to true
        ),
        "ANOM-WL-02" to mapOf(
            "alertCode" to "ANOM-002",
            "contractId" to "CON-WL-01",
            "contractCode" to "CON-2026-01",
            "roadId" to "WL-ROAD-01",
            "contractorName" to "Sahyadri Infra Works",
            "anomalyType" to "BUDGET_REVISION_ANOMALY",
            "flaggedMetric" to "+21.6% over original estimate (2 amendments)",
            "reason" to "Revised budget ₹1.52 Cr exceeds ₹1.25 Cr original tender by >20%.",
            "evidenceSummary" to "Amendments v1 & v2 logged within 12 days.",
            "severity" to "MEDIUM",
            "reviewStatus" to "UNDER_INVESTIGATION",
            "auditorNotes" to "Reviewing dewatering invoices.",
            "demoRecord" to true
        )
    )

    fun citizenReports(): List<Pair<String, Map<String, Any>>> = listOf(
        "CIT-WL-01" to mapOf(
            "reportCode" to "CIT-2026-01",
            "roadId" to "WL-ROAD-04",
            "roadName" to "New Link Rd, Andheri West",
            "ward" to "Andheri West (K-W)",
            "category" to "POOR_RESTORATION",
            "description" to "Temporary gravel patch near Infinity Mall needs final asphalt leveling.",
            "reporterName" to "Aarav Mehta",
            "status" to "VERIFIED",
            "authorityResponse" to "Final bituminous resurfacing scheduled; QC inspection INSP-2026-01 active.",
            "submittedDate" to "2026-12-13",
            "demoRecord" to true
        ),
        "CIT-WL-02" to mapOf(
            "reportCode" to "CIT-2026-02",
            "roadId" to "WL-ROAD-03",
            "roadName" to "Juhu Tara Rd, Santacruz W",
            "ward" to "Santacruz W (H-W)",
            "category" to "MISSING_BARRICADES",
            "description" to "Reflective night barricades shifted near Santacruz bus stop.",
            "reporterName" to "Sneha Kulkarni",
            "status" to "IN_PROGRESS",
            "authorityResponse" to "Contractor instructed to restore LED blinkers immediately.",
            "submittedDate" to "2026-12-14",
            "demoRecord" to true
        ),
        "CIT-WL-03" to mapOf(
            "reportCode" to "CIT-2026-03",
            "roadId" to "WL-ROAD-08",
            "roadName" to "Gokhale Road, Dadar West",
            "ward" to "Dadar West (G-N)",
            "category" to "TIMELINE_EXCEEDED",
            "description" to "Water pipe trench near Shivaji Park corner open for 5 extra days.",
            "reporterName" to "Rohan Sawant",
            "status" to "SUBMITTED",
            "authorityResponse" to "Forwarded to Ward G-N engineer for verification.",
            "submittedDate" to "2026-12-15",
            "demoRecord" to true
        )
    )

    fun trafficAdvisories(): List<Pair<String, Map<String, Any>>> = listOf(
        "ADV-WL-01" to mapOf(
            "advisoryCode" to "TRAF-WL-01",
            "roadId" to "WL-ROAD-03",
            "roadName" to "Juhu Tara Rd, Santacruz W",
            "ward" to "Santacruz W (H-W)",
            "durationText" to "Active until 28 Dec 2026",
            "laneClosure" to "1 Northbound Lane Closed",
            "trafficImpact" to "MODERATE",
            "alternativeRoute" to "Take S.V. Road or Linking Road parallel corridor",
            "responsibleAgency" to "BMC & Mumbai Traffic Police",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-05",
            "demoRecord" to true
        ),
        "ADV-WL-02" to mapOf(
            "advisoryCode" to "TRAF-WL-02",
            "roadId" to "WL-ROAD-04",
            "roadName" to "New Link Rd, Andheri West",
            "ward" to "Andheri West (K-W)",
            "durationText" to "Night Resurfacing (23:00–05:00)",
            "laneClosure" to "Partial Lane Closure",
            "trafficImpact" to "LOW",
            "alternativeRoute" to "Use Veera Desai Rd or S.V. Road during night hours",
            "responsibleAgency" to "BMC Roads Dept",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-10",
            "demoRecord" to true
        ),
        "ADV-WL-03" to mapOf(
            "advisoryCode" to "TRAF-WL-03",
            "roadId" to "WL-ROAD-05",
            "roadName" to "S.V. Road, Goregaon West",
            "ward" to "Goregaon W (P-S)",
            "durationText" to "Active until 24 Dec 2026",
            "laneClosure" to "Left Service Lane Closed",
            "trafficImpact" to "MODERATE",
            "alternativeRoute" to "Use Western Express Highway via Goregaon Flyover",
            "responsibleAgency" to "Mahanagar Gas & Traffic Police",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-08",
            "demoRecord" to true
        ),
        "ADV-WL-04" to mapOf(
            "advisoryCode" to "TRAF-WL-04",
            "roadId" to "WL-ROAD-08",
            "roadName" to "Gokhale Road, Dadar West",
            "ward" to "Dadar West (G-N)",
            "durationText" to "Active until 26 Dec 2026",
            "laneClosure" to "Southbound Left Lane Closed",
            "trafficImpact" to "HIGH",
            "alternativeRoute" to "Divert via Veer Savarkar Marg (Cadell Road)",
            "responsibleAgency" to "BMC Ward G-N",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-11",
            "demoRecord" to true
        ),
        "ADV-WL-05" to mapOf(
            "advisoryCode" to "TRAF-WL-05",
            "roadId" to "WL-ROAD-01",
            "roadName" to "S.V. Road, Bandra West",
            "ward" to "Bandra West (H-W)",
            "durationText" to "Upcoming: 20 Dec – 12 Jan",
            "laneClosure" to "Pending BMC Joint Plan Approval",
            "trafficImpact" to "HIGH",
            "alternativeRoute" to "Use Hill Road & Western Express Highway once work starts",
            "responsibleAgency" to "BMC Joint Utility Cell",
            "status" to "DRAFT",
            "publishedDate" to "2026-12-15",
            "demoRecord" to true
        )
    )

    fun notifications(): List<Pair<String, Map<String, Any>>> = listOf(
        "NTF-WL-01" to mapOf(
            "title" to "3-Company Overlap on Bandra S.V. Road",
            "message" to "BMC flagged Water, Power & Fibre plans overlapping on S.V. Road, Bandra West.",
            "category" to "CONFLICT",
            "entityRef" to "WL-2026-01",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 09:30 IST"
        ),
        "NTF-WL-02" to mapOf(
            "title" to "Audit Alert: 80% vs 52% Gap",
            "message" to "CON-2026-01 progress claim exceeds verified measurement by 28%.",
            "category" to "ANOMALY",
            "entityRef" to "WL-2026-01",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 10:15 IST"
        ),
        "NTF-WL-03" to mapOf(
            "title" to "BMC Update: Andheri Link Rd Resurfacing",
            "message" to "BMC Roads Cell moved Andheri Link Rd resurfacing to final QC sign-off (93% verified).",
            "category" to "RESTORATION",
            "entityRef" to "WL-2026-08",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 11:00 IST"
        ),
        "NTF-WL-04" to mapOf(
            "title" to "BMC Update: Santacruz Storm Sewer Work",
            "message" to "Active sewer relining approved on Juhu Tara Rd until 28 Dec 2026 (1 lane open).",
            "category" to "APPROVAL",
            "entityRef" to "WL-2026-06",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 12:10 IST"
        )
    )

    fun centralAndHarbourRoads(): List<Pair<String, Map<String, Any>>> {
        data class SeedRoad(
            val code: String, val name: String, val city: String, val ward: String, val cat: String,
            val km: Double, val sx: Double, val sy: Double, val ex: Double, val ey: Double,
            val sCoord: String, val eCoord: String, val cond: String, val status: String,
            val excCount: Int, val restored: String, val utils: List<String>
        )
        val list = listOf(
            // Central Line corridors (CSMT -> Dadar E -> Kurla -> Ghatkopar -> Mulund -> Thane)
            SeedRoad("CL-ROAD-01", "Dr. B.A. Road, Dadar East", "Mumbai Central Line", "Dadar East (F-N)", "ARTERIAL", 2.0, 0.45, 0.72, 0.55, 0.72, "19.0176, 72.8475", "19.0320, 72.8520", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 4, "2026-06-18", listOf("WATER", "ELECTRICITY", "TELECOM")),
            SeedRoad("CL-ROAD-02", "LBS Marg, Kurla West", "Mumbai Central Line", "Kurla West (L)", "ARTERIAL", 2.5, 0.48, 0.58, 0.62, 0.58, "19.0655, 72.8780", "19.0830, 72.8855", "RESTORATION_PENDING", "PLANNED_EXCAVATION", 3, "2026-04-09", listOf("WATER", "GAS", "TELECOM")),
            SeedRoad("CL-ROAD-03", "LBS Marg, Ghatkopar West", "Mumbai Central Line", "Ghatkopar (N)", "ARTERIAL", 2.2, 0.52, 0.48, 0.68, 0.48, "19.0862, 72.9052", "19.1045, 72.9125", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 4, "2026-07-12", listOf("WATER", "SEWERAGE", "ELECTRICITY")),
            SeedRoad("CL-ROAD-04", "D.N. Road, CSMT Fort", "Mumbai Central Line", "CSMT (A)", "SUB_ARTERIAL", 1.3, 0.36, 0.90, 0.48, 0.90, "18.9388, 72.8350", "18.9482, 72.8376", "GOOD", "OPEN", 1, "2026-11-01", listOf("WATER", "ELECTRICITY", "TELECOM")),
            SeedRoad("CL-ROAD-05", "LBS Marg, Mulund West", "Mumbai Central Line", "Mulund West (T)", "SUB_ARTERIAL", 2.4, 0.60, 0.22, 0.72, 0.22, "19.1670, 72.9480", "19.1855, 72.9560", "FAIR", "PLANNED_EXCAVATION", 2, "2026-08-22", listOf("GAS", "TELECOM", "WATER")),
            SeedRoad("CL-ROAD-06", "Gokhale Road, Thane West", "Mumbai Central Line", "Thane West (TMC)", "ARTERIAL", 2.1, 0.66, 0.14, 0.80, 0.14, "19.1865, 72.9718", "19.2030, 72.9752", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 3, "2026-05-30", listOf("WATER", "ELECTRICITY", "GAS")),

            // Harbour Line corridors (Dockyard Rd -> Wadala -> Chembur -> Vashi -> Panvel)
            SeedRoad("HL-ROAD-01", "Reay Rd – Dockyard Rd", "Mumbai Harbour Line", "Dockyard (E)", "SUB_ARTERIAL", 1.8, 0.42, 0.82, 0.54, 0.82, "18.9675, 72.8452", "18.9830, 72.8490", "FAIR", "PLANNED_EXCAVATION", 2, "2026-09-14", listOf("WATER", "TELECOM")),
            SeedRoad("HL-ROAD-02", "R.A. Kidwai Marg, Wadala", "Mumbai Harbour Line", "Wadala (F-N)", "ARTERIAL", 2.0, 0.48, 0.68, 0.60, 0.68, "19.0125, 72.8588", "19.0290, 72.8640", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 3, "2026-06-25", listOf("WATER", "SEWERAGE", "GAS")),
            SeedRoad("HL-ROAD-03", "Sion–Trombay Rd, Chembur", "Mumbai Harbour Line", "Chembur (M-W)", "ARTERIAL", 2.6, 0.58, 0.58, 0.72, 0.58, "19.0462, 72.8930", "19.0620, 72.9050", "RESTORATION_PENDING", "PLANNED_EXCAVATION", 4, "2026-03-19", listOf("GAS", "ELECTRICITY", "WATER")),
            SeedRoad("HL-ROAD-04", "Sector 17 Rd, Vashi", "Mumbai Harbour Line", "Vashi (NMMC)", "ARTERIAL", 2.2, 0.78, 0.52, 0.90, 0.52, "19.0660, 72.9965", "19.0825, 73.0050", "UNDER_EXCAVATION", "ACTIVE_EXCAVATION", 3, "2026-08-05", listOf("WATER", "ELECTRICITY", "TELECOM")),
            SeedRoad("HL-ROAD-05", "Old Panvel Hwy, Panvel", "Mumbai Harbour Line", "Panvel (PMC)", "SUB_ARTERIAL", 2.5, 0.84, 0.78, 0.96, 0.78, "18.9850, 73.1060", "19.0015, 73.1180", "GOOD", "OPEN", 1, "2026-10-20", listOf("WATER", "GAS", "TELECOM"))
        )
        return list.map { r ->
            r.code to mapOf(
                "roadCode" to r.code,
                "name" to r.name,
                "city" to r.city,
                "ward" to r.ward,
                "category" to r.cat,
                "lengthKm" to r.km,
                "startX" to r.sx,
                "startY" to r.sy,
                "endX" to r.ex,
                "endY" to r.ey,
                "startCoord" to r.sCoord,
                "endCoord" to r.eCoord,
                "condition" to r.cond,
                "status" to r.status,
                "excavationCount" to r.excCount,
                "lastRestoredDate" to r.restored,
                "utilities" to r.utils,
                "demoRecord" to true
            )
        }
    }

    fun centralAndHarbourProposals(): List<Pair<String, Map<String, Any>>> {
        data class SeedP(
            val id: String, val code: String, val name: String, val desc: String, val cat: String,
            val agency: String, val roadId: String, val roadName: String, val ward: String,
            val start: String, val end: String, val days: Int, val l: Double, val w: Double, val d: Double,
            val contId: String, val contName: String, val cost: Double, val status: String,
            val stage: Int, val repPct: Int, val verPct: Int, val specs: String
        )
        val list = listOf(
            SeedP("CL-PROP-01", "CL-2026-01", "Dadar E Feeder Main (600mm)", "Upgrading high-pressure hydraulic water feeder near Dadar TT Circle.", "WATER", "BMC Hydraulic Dept", "CL-ROAD-01", "Dr. B.A. Road, Dadar East", "Dadar East (F-N)", "2026-12-10", "2026-12-30", 20, 480.0, 1.5, 2.2, "WL-CONT-01", "Sahyadri Infra Works", 13200000.0, "IN_EXECUTION", 6, 60, 58, "DOCS [5/5]: Approved by BMC Ward F-N"),
            SeedP("CL-PROP-02", "CL-2026-02", "Kurla LBS Power Ducting", "Underground 22kV cable reinforcement along Kurla West corridor.", "ELECTRICITY", "Tata Power Mumbai", "CL-ROAD-02", "LBS Marg, Kurla West", "Kurla West (L)", "2026-12-26", "2027-01-14", 19, 520.0, 1.1, 1.4, "WL-CONT-02", "Konkan Power & Cable", 8900000.0, "APPROVED", 3, 0, 0, "DOCS [5/5]: Scheduled night work approved by BMC"),
            SeedP("CL-PROP-03", "CL-2026-03", "Ghatkopar Storm Drain Fix", "Reinforcing underground culvert crossing near Ghatkopar station.", "SEWERAGE", "BMC Storm Water Dept", "CL-ROAD-03", "LBS Marg, Ghatkopar West", "Ghatkopar (N)", "2026-12-09", "2026-12-29", 20, 390.0, 1.6, 2.4, "WL-CONT-01", "Sahyadri Infra Works", 10400000.0, "IN_EXECUTION", 7, 72, 70, "DOCS [5/5]: Live field QC active"),
            SeedP("CL-PROP-04", "CL-2026-04", "Thane West PNG Gas Loop", "Extending 125mm domestic gas pipeline near Thane station west.", "GAS", "Mahanagar Gas (MGL)", "CL-ROAD-06", "Gokhale Road, Thane West", "Thane West (TMC)", "2026-12-12", "2026-12-28", 16, 350.0, 1.0, 1.6, "WL-CONT-03", "Western Ghats Gas Corp", 6400000.0, "IN_EXECUTION", 5, 50, 48, "DOCS [5/5]: TMC & MGL joint clearance"),
            SeedP("HL-PROP-01", "HL-2026-01", "Wadala Water & Drain Relay", "Replacing aging sewer-water parallel stretch along R.A. Kidwai Marg.", "SEWERAGE", "BMC Hydraulic Dept", "HL-ROAD-02", "R.A. Kidwai Marg, Wadala", "Wadala (F-N)", "2026-12-11", "2026-12-27", 16, 410.0, 1.5, 2.3, "WL-CONT-01", "Sahyadri Infra Works", 9600000.0, "IN_EXECUTION", 6, 62, 60, "DOCS [5/5]: Barricades & night blinkers verified"),
            SeedP("HL-PROP-02", "HL-2026-02", "Chembur Gas & Fibre Trench", "Combined gas distribution & 5G duct trench along Sion–Trombay Rd.", "GAS", "Mahanagar Gas (MGL)", "HL-ROAD-03", "Sion–Trombay Rd, Chembur", "Chembur (M-W)", "2026-12-27", "2027-01-11", 15, 440.0, 1.2, 1.5, "WL-CONT-03", "Western Ghats Gas Corp", 7200000.0, "APPROVED", 3, 0, 0, "DOCS [5/5]: BMC approved single coordinated dig"),
            SeedP("HL-PROP-03", "HL-2026-03", "Vashi Sector 17 Power Line", "HT cable replacement across Vashi Sector 17 commercial corridor.", "ELECTRICITY", "MSEDCL / NMMC Cell", "HL-ROAD-04", "Sector 17 Rd, Vashi", "Vashi (NMMC)", "2026-12-13", "2026-12-28", 15, 360.0, 1.1, 1.4, "WL-CONT-02", "Konkan Power & Cable", 8100000.0, "IN_EXECUTION", 5, 45, 44, "DOCS [5/5]: NMMC traffic diversion live")
        )
        return list.map { p ->
            p.id to mapOf(
                "proposalCode" to p.code,
                "projectName" to p.name,
                "description" to p.desc,
                "utilityCategory" to p.cat,
                "agencyName" to p.agency,
                "roadId" to p.roadId,
                "roadName" to p.roadName,
                "ward" to p.ward,
                "startDate" to p.start,
                "endDate" to p.end,
                "durationDays" to p.days,
                "lengthM" to p.l,
                "widthM" to p.w,
                "depthM" to p.d,
                "contractorId" to p.contId,
                "contractorName" to p.contName,
                "estimatedCostInr" to p.cost,
                "status" to p.status,
                "executionStage" to p.stage,
                "reportedProgressPct" to p.repPct,
                "verifiedProgressPct" to p.verPct,
                "jointPlanId" to "",
                "technicalSpecs" to p.specs,
                "demoRecord" to true
            )
        }
    }

    fun centralAndHarbourAdvisories(): List<Pair<String, Map<String, Any>>> = listOf(
        "ADV-CL-01" to mapOf(
            "advisoryCode" to "TRAF-CL-01",
            "roadId" to "CL-ROAD-01",
            "roadName" to "Dr. B.A. Road, Dadar East",
            "ward" to "Dadar East (F-N)",
            "durationText" to "Active until 30 Dec 2026",
            "laneClosure" to "Northbound Right Lane Closed",
            "trafficImpact" to "MODERATE",
            "alternativeRoute" to "Use Tilak Bridge or Eastern Express Highway diversion",
            "responsibleAgency" to "BMC & Mumbai Traffic Police",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-10",
            "demoRecord" to true
        ),
        "ADV-CL-02" to mapOf(
            "advisoryCode" to "TRAF-CL-02",
            "roadId" to "CL-ROAD-03",
            "roadName" to "LBS Marg, Ghatkopar West",
            "ward" to "Ghatkopar (N)",
            "durationText" to "Active until 29 Dec 2026",
            "laneClosure" to "1 Westbound Lane Closed",
            "trafficImpact" to "MODERATE",
            "alternativeRoute" to "Use Eastern Express Highway via Ghatkopar–Mankhurd Link Rd",
            "responsibleAgency" to "BMC Storm Water Dept",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-09",
            "demoRecord" to true
        ),
        "ADV-HL-01" to mapOf(
            "advisoryCode" to "TRAF-HL-01",
            "roadId" to "HL-ROAD-02",
            "roadName" to "R.A. Kidwai Marg, Wadala",
            "ward" to "Wadala (F-N)",
            "durationText" to "Active until 27 Dec 2026",
            "laneClosure" to "Left Service Lane Closed",
            "trafficImpact" to "MODERATE",
            "alternativeRoute" to "Use Eastern Freeway or Bhakti Park parallel road",
            "responsibleAgency" to "BMC Hydraulic Dept",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-11",
            "demoRecord" to true
        ),
        "ADV-HL-02" to mapOf(
            "advisoryCode" to "TRAF-HL-02",
            "roadId" to "HL-ROAD-04",
            "roadName" to "Sector 17 Rd, Vashi",
            "ward" to "Vashi (NMMC)",
            "durationText" to "Active until 28 Dec 2026",
            "laneClosure" to "Night Work (22:30–05:30)",
            "trafficImpact" to "LOW",
            "alternativeRoute" to "Use Palm Beach Road or Sion–Panvel Highway",
            "responsibleAgency" to "NMMC & Traffic Police",
            "status" to "PUBLISHED",
            "publishedDate" to "2026-12-13",
            "demoRecord" to true
        )
    )

    fun centralAndHarbourNotifications(): List<Pair<String, Map<String, Any>>> = listOf(
        "NTF-CL-01" to mapOf(
            "title" to "BMC Update: Dadar East Water Main",
            "message" to "Active hydraulic feeder upgrade on Dr. B.A. Road (58% verified). Expect lane taper till 30 Dec.",
            "category" to "APPROVAL",
            "entityRef" to "CL-2026-01",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 13:05 IST"
        ),
        "NTF-HL-01" to mapOf(
            "title" to "BMC Update: Chembur Coordinated Trench",
            "message" to "Single-dig Gas + 5G ducting approved on Sion–Trombay Rd starting 27 Dec 2026.",
            "category" to "TRAFFIC",
            "entityRef" to "HL-2026-02",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 13:40 IST"
        )
    )

    fun goregaonAndExtendedRoads(): List<Pair<String, Map<String, Any>>> = listOf(
        "WL-ROAD-11" to mapOf(
            "roadCode" to "WL-ROAD-11",
            "name" to "Gajanan Maharaj Rd, Goregaon West",
            "city" to "Mumbai Western Line",
            "ward" to "Goregaon W (P-S)",
            "category" to "COLLECTOR",
            "lengthKm" to 0.9,
            "startX" to 0.34,
            "startY" to 0.14,
            "endX" to 0.62,
            "endY" to 0.14,
            "startCoord" to "19.1628, 72.8438",
            "endCoord" to "19.1686, 72.8492",
            "condition" to "UNDER_EXCAVATION",
            "status" to "ACTIVE_EXCAVATION",
            "excavationCount" to 3,
            "lastRestoredDate" to "2025-11-12",
            "utilities" to listOf("WATER", "ELECTRICITY", "SEWERAGE"),
            "demoRecord" to true
        )
    )

    fun goregaonAndExtendedProposals(): List<Pair<String, Map<String, Any>>> = listOf(
        "WL-PROP-09" to mapOf(
            "proposalCode" to "WL-2026-09",
            "projectName" to "Stormwater & Water Feeder Pipeline",
            "description" to "Laying 300mm water feeder and stormwater culvert along Gajanan Maharaj Rd, Goregaon West.",
            "utilityCategory" to "WATER",
            "agencyName" to "BMC Hydraulic Dept",
            "roadId" to "WL-ROAD-11",
            "roadName" to "Gajanan Maharaj Rd, Goregaon West",
            "ward" to "Goregaon W (P-S)",
            "startDate" to "2026-11-28",
            "endDate" to "2026-12-14",
            "durationDays" to 16,
            "lengthM" to 420.0,
            "widthM" to 1.6,
            "depthM" to 2.0,
            "contractorId" to "WL-CONT-01",
            "contractorName" to "Sahyadri Infra Works",
            "estimatedCostInr" to 9600000.0,
            "status" to "IN_EXECUTION",
            "executionStage" to 6,
            "reportedProgressPct" to 62,
            "verifiedProgressPct" to 55,
            "jointPlanId" to "",
            "technicalSpecs" to "DOCS [5/5]: Extended past 14 Dec due to utility shifting",
            "demoRecord" to true
        ),
        "WL-PROP-10" to mapOf(
            "proposalCode" to "WL-2026-10",
            "projectName" to "Water & Fibre Duct (Completed)",
            "description" to "Completed underground trench on Lady Jamshedji Rd; awaiting citizen verification of surface remake.",
            "utilityCategory" to "TELECOM",
            "agencyName" to "Jio / Airtel Fibre Cell",
            "roadId" to "WL-ROAD-07",
            "roadName" to "Lady Jamshedji Rd, Mahim W",
            "ward" to "Mahim West (G-N)",
            "startDate" to "2026-11-01",
            "endDate" to "2026-11-18",
            "durationDays" to 17,
            "lengthM" to 380.0,
            "widthM" to 1.0,
            "depthM" to 1.2,
            "contractorId" to "WL-CONT-04",
            "contractorName" to "Mumbai Civic Resurfacing",
            "estimatedCostInr" to 5400000.0,
            "status" to "COMPLETED",
            "executionStage" to 12,
            "reportedProgressPct" to 100,
            "verifiedProgressPct" to 100,
            "jointPlanId" to "",
            "technicalSpecs" to "DOCS [5/5]: Work marked complete — surface remake check open",
            "demoRecord" to true
        )
    )

    fun goregaonAndExtendedContracts(): List<Pair<String, Map<String, Any>>> = listOf(
        "CON-WL-05" to mapOf(
            "contractCode" to "CON-2026-05",
            "projectId" to "WL-PROP-09",
            "projectName" to "Gajanan Maharaj Rd Feeder Pipeline",
            "roadId" to "WL-ROAD-11",
            "contractorId" to "WL-CONT-01",
            "contractorName" to "Sahyadri Infra Works",
            "awardingOrg" to "BMC Hydraulic Dept (P-South Ward)",
            "tenderRef" to "BMC/PS/2026/GM-412",
            "originalAmountInr" to 8800000.0,
            "revisedAmountInr" to 9600000.0,
            "billedAmountInr" to 5800000.0,
            "approvedAmountInr" to 5200000.0,
            "paidAmountInr" to 4900000.0,
            "retentionAmountInr" to 480000.0,
            "startDate" to "2026-11-28",
            "endDate" to "2026-12-14",
            "scopeSummary" to "300mm DI water feeder, stormwater box & full BC resurfacing",
            "amendmentCount" to 1,
            "milestoneCompletionPct" to 55,
            "status" to "AMENDED",
            "demoRecord" to true
        ),
        "CON-WL-06" to mapOf(
            "contractCode" to "CON-2026-06",
            "projectId" to "WL-PROP-10",
            "projectName" to "Mahim LJ Rd Fibre Trench & Remake",
            "roadId" to "WL-ROAD-07",
            "contractorId" to "WL-CONT-04",
            "contractorName" to "Mumbai Civic Resurfacing",
            "awardingOrg" to "BMC Roads Dept (G-North Ward)",
            "tenderRef" to "BMC/GN/2026/LJ-208",
            "originalAmountInr" to 5400000.0,
            "revisedAmountInr" to 5400000.0,
            "billedAmountInr" to 5400000.0,
            "approvedAmountInr" to 5400000.0,
            "paidAmountInr" to 5130000.0,
            "retentionAmountInr" to 270000.0,
            "startDate" to "2026-11-01",
            "endDate" to "2026-11-18",
            "scopeSummary" to "4-way HDPE ducting and bituminous resurfacing",
            "amendmentCount" to 0,
            "milestoneCompletionPct" to 100,
            "status" to "COMPLETED",
            "demoRecord" to true
        )
    )

    fun goregaonAndExtendedNotifications(): List<Pair<String, Map<String, Any>>> = listOf(
        "NTF-GM-01" to mapOf(
            "title" to "BMC Update: Gajanan Maharaj Rd Extended",
            "message" to "Goregaon West pipeline work (Tender BMC/PS/2026/GM-412) passed its 14 Dec deadline. Citizens can report delays with a photo.",
            "category" to "APPROVAL",
            "entityRef" to "WL-2026-09",
            "read" to false,
            "timestampLabel" to "22 Dec 2026, 09:15 IST"
        )
    )

    fun auditLogs(): List<Pair<String, Map<String, Any>>> = listOf(
        "LOG-WL-01" to mapOf(
            "actorRole" to "UTILITY_COMPANY",
            "organisation" to "Adani Electricity Mumbai",
            "action" to "SUBMITTED_PLAN_WITH_DOCS",
            "entityRef" to "WL-2026-02",
            "previousValue" to "NONE",
            "newValue" to "CONFLICT_DETECTED (5/5 Docs)",
            "reason" to "Submitted Bandra S.V. Road 33kV cable plan with pre-plan documentation",
            "timestampLabel" to "14 Dec 2026, 14:20 IST"
        ),
        "LOG-WL-02" to mapOf(
            "actorRole" to "MUNICIPAL_AUTHORITY",
            "organisation" to "BMC Roads Dept",
            "action" to "PUBLISHED_TRAFFIC_ADVISORY",
            "entityRef" to "TRAF-WL-02",
            "previousValue" to "DRAFT",
            "newValue" to "PUBLISHED",
            "reason" to "Notified citizens of night resurfacing on Andheri Link Rd",
            "timestampLabel" to "14 Dec 2026, 17:45 IST"
        )
    )

    /**
     * Builds an instant read-only in-memory workspace for Guest Mode or the Offline Demo Sandbox
     * (never touches Firestore and complies with strict Google Sign-In auth rules).
     */
    fun buildGuestWorkspaceData(role: UserRole = UserRole.CITIZEN): com.example.viewmodel.DigSafeWorkspaceData {
        val now = Timestamp.now()
        val roadObjs = (roads() + centralAndHarbourRoads() + goregaonAndExtendedRoads()).map { (id, m) ->
            @Suppress("UNCHECKED_CAST")
            RoadSegment(
                id = id,
                roadCode = m["roadCode"] as String,
                name = m["name"] as String,
                city = m["city"] as String,
                ward = m["ward"] as String,
                category = m["category"] as String,
                lengthKm = m["lengthKm"] as Double,
                startX = m["startX"] as Double,
                startY = m["startY"] as Double,
                endX = m["endX"] as Double,
                endY = m["endY"] as Double,
                startCoord = m["startCoord"] as String,
                endCoord = m["endCoord"] as String,
                condition = m["condition"] as String,
                status = m["status"] as String,
                excavationCount = m["excavationCount"] as Int,
                lastRestoredDate = m["lastRestoredDate"] as String,
                utilities = m["utilities"] as List<String>,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val propObjs = (proposals() + centralAndHarbourProposals() + goregaonAndExtendedProposals()).map { (id, m) ->
            WorkProposal(
                id = id,
                proposalCode = m["proposalCode"] as String,
                projectName = m["projectName"] as String,
                description = m["description"] as String,
                utilityCategory = m["utilityCategory"] as String,
                agencyName = m["agencyName"] as String,
                roadId = m["roadId"] as String,
                roadName = m["roadName"] as String,
                ward = m["ward"] as String,
                startDate = m["startDate"] as String,
                endDate = m["endDate"] as String,
                durationDays = m["durationDays"] as Int,
                lengthM = m["lengthM"] as Double,
                widthM = m["widthM"] as Double,
                depthM = m["depthM"] as Double,
                contractorId = m["contractorId"] as String,
                contractorName = m["contractorName"] as String,
                estimatedCostInr = m["estimatedCostInr"] as Double,
                status = m["status"] as String,
                executionStage = m["executionStage"] as Int,
                reportedProgressPct = m["reportedProgressPct"] as Int,
                verifiedProgressPct = m["verifiedProgressPct"] as Int,
                jointPlanId = "",
                technicalSpecs = m["technicalSpecs"] as String,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val contractObjs = (contracts() + goregaonAndExtendedContracts()).map { (id, m) ->
            ContractRecord(
                id = id,
                contractCode = m["contractCode"] as String,
                projectId = m["projectId"] as String,
                projectName = m["projectName"] as String,
                roadId = m["roadId"] as String,
                contractorId = m["contractorId"] as String,
                contractorName = m["contractorName"] as String,
                awardingOrg = m["awardingOrg"] as String,
                tenderRef = m["tenderRef"] as String,
                originalAmountInr = m["originalAmountInr"] as Double,
                revisedAmountInr = m["revisedAmountInr"] as Double,
                billedAmountInr = m["billedAmountInr"] as Double,
                approvedAmountInr = m["approvedAmountInr"] as Double,
                paidAmountInr = m["paidAmountInr"] as Double,
                retentionAmountInr = m["retentionAmountInr"] as Double,
                startDate = m["startDate"] as String,
                endDate = m["endDate"] as String,
                scopeSummary = m["scopeSummary"] as String,
                amendmentCount = m["amendmentCount"] as Int,
                milestoneCompletionPct = m["milestoneCompletionPct"] as Int,
                status = m["status"] as String,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        @Suppress("UNCHECKED_CAST")
        val contractorObjs = contractors().map { (id, m) ->
            ContractorProfile(
                id = id,
                companyName = m["companyName"] as String,
                registrationNumber = m["registrationNumber"] as String,
                gstin = m["gstin"] as String,
                contactPerson = m["contactPerson"] as String,
                categories = m["categories"] as List<String>,
                activeContracts = m["activeContracts"] as Int,
                completedProjects = m["completedProjects"] as Int,
                onTimeRatePct = m["onTimeRatePct"] as Int,
                avgDelayDays = m["avgDelayDays"] as Double,
                restorationAcceptancePct = m["restorationAcceptancePct"] as Int,
                inspectionFailures = m["inspectionFailures"] as Int,
                reworkCount = m["reworkCount"] as Int,
                documentationScorePct = m["documentationScorePct"] as Int,
                verificationStatus = m["verificationStatus"] as String,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val advObjs = (trafficAdvisories() + centralAndHarbourAdvisories()).map { (id, m) ->
            TrafficAdvisory(
                id = id,
                advisoryCode = m["advisoryCode"] as String,
                roadId = m["roadId"] as String,
                roadName = m["roadName"] as String,
                ward = m["ward"] as String,
                durationText = m["durationText"] as String,
                laneClosure = m["laneClosure"] as String,
                trafficImpact = m["trafficImpact"] as String,
                alternativeRoute = m["alternativeRoute"] as String,
                responsibleAgency = m["responsibleAgency"] as String,
                status = m["status"] as String,
                publishedDate = m["publishedDate"] as String,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val repObjs = citizenReports().map { (id, m) ->
            CitizenReport(
                id = id,
                reportCode = m["reportCode"] as String,
                roadId = m["roadId"] as String,
                roadName = m["roadName"] as String,
                ward = m["ward"] as String,
                category = m["category"] as String,
                description = m["description"] as String,
                reporterName = m["reporterName"] as String,
                status = m["status"] as String,
                authorityResponse = m["authorityResponse"] as String,
                submittedDate = m["submittedDate"] as String,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val notifObjs = (notifications() + centralAndHarbourNotifications() + goregaonAndExtendedNotifications()).map { (id, m) ->
            AppNotification(
                id = id,
                title = m["title"] as String,
                message = m["message"] as String,
                category = m["category"] as String,
                entityRef = m["entityRef"] as String,
                read = m["read"] as Boolean,
                timestampLabel = m["timestampLabel"] as String,
                createdAt = now
            )
        }
        val inspObjs = (inspections() + restorationQualityInspections()).map { (id, m) ->
            RestorationInspection(
                id = id,
                inspectionCode = m["inspectionCode"] as String,
                proposalId = m["proposalId"] as String,
                projectName = m["projectName"] as String,
                roadId = m["roadId"] as String,
                roadName = m["roadName"] as String,
                contractorName = m["contractorName"] as String,
                inspectorName = m["inspectorName"] as String,
                checklistCompleted = m["checklistCompleted"] as Int,
                checklistTotal = m["checklistTotal"] as Int,
                status = m["status"] as String,
                defectsNotes = m["defectsNotes"] as String,
                inspectionDate = m["inspectionDate"] as String,
                aiObservationSummary = m["aiObservationSummary"] as String,
                qualityScore = m["qualityScore"] as? Int ?: 0,
                beforePhotoTag = m["beforePhotoTag"] as? String ?: "",
                duringPhotoTag = m["duringPhotoTag"] as? String ?: "",
                afterPhotoTag = m["afterPhotoTag"] as? String ?: "",
                surfaceCracks = m["surfaceCracks"] as? String ?: "",
                unevenPatches = m["unevenPatches"] as? String ?: "",
                exposedDebris = m["exposedDebris"] as? String ?: "",
                missingFinishing = m["missingFinishing"] as? String ?: "",
                beforeAfterDiff = m["beforeAfterDiff"] as? String ?: "",
                verifiedByHuman = m["verifiedByHuman"] as? Boolean ?: false,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val conflicts = DigSafeEngines.detectConflicts(roadObjs, propObjs)
        val wardRei = DigSafeEngines.computeWardReiMetrics(roadObjs)
        val restorationHistory = DigSafeEngines.computeContractorRestorationHistory(inspObjs)
        val ratingObjs = citizenRatings().map { (id, m) ->
            CitizenQualityRating(
                id = id,
                proposalId = m["proposalId"] as String,
                proposalCode = m["proposalCode"] as String,
                projectName = m["projectName"] as String,
                roadId = m["roadId"] as String,
                roadName = m["roadName"] as String,
                tenderMaker = m["tenderMaker"] as String,
                companyName = m["companyName"] as String,
                projectScore = m["projectScore"] as Int,
                tenderMakerScore = m["tenderMakerScore"] as Int,
                companyScore = m["companyScore"] as Int,
                comment = m["comment"] as String,
                raterName = m["raterName"] as String,
                submittedDate = m["submittedDate"] as String,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val amendmentObjs = amendments().map { (id, m) ->
            ContractAmendment(
                id = id,
                contractId = m["contractId"] as String,
                contractCode = m["contractCode"] as String,
                versionNumber = m["versionNumber"] as Int,
                previousAmountInr = m["previousAmountInr"] as Double,
                revisedAmountInr = m["revisedAmountInr"] as Double,
                reason = m["reason"] as String,
                approvalAuthority = m["approvalAuthority"] as String,
                approvalDate = m["approvalDate"] as String,
                demoRecord = true,
                createdAt = now
            )
        }
        val progressObjs = progressReports().map { (id, m) ->
            WorkProgressReport(
                id = id,
                proposalId = m["proposalId"] as String,
                projectName = m["projectName"] as String,
                roadId = m["roadId"] as String,
                contractorName = m["contractorName"] as String,
                stageIndex = m["stageIndex"] as Int,
                stageLabel = m["stageLabel"] as String,
                reportedPct = m["reportedPct"] as Int,
                verifiedPct = m["verifiedPct"] as Int,
                workSummary = m["workSummary"] as String,
                quantityCompleted = m["quantityCompleted"] as String,
                labourEquipment = m["labourEquipment"] as String,
                issuesEncountered = m["issuesEncountered"] as String,
                gpsTag = m["gpsTag"] as String,
                reportDate = m["reportDate"] as String,
                evidenceTag = m["evidenceTag"] as String,
                demoRecord = true,
                createdAt = now
            )
        }
        val alertObjs = financialAlerts().map { (id, m) ->
            FinancialAlert(
                id = id,
                alertCode = m["alertCode"] as String,
                contractId = m["contractId"] as String,
                contractCode = m["contractCode"] as String,
                roadId = m["roadId"] as String,
                contractorName = m["contractorName"] as String,
                anomalyType = m["anomalyType"] as String,
                flaggedMetric = m["flaggedMetric"] as String,
                reason = m["reason"] as String,
                evidenceSummary = m["evidenceSummary"] as String,
                severity = m["severity"] as String,
                reviewStatus = m["reviewStatus"] as String,
                auditorNotes = m["auditorNotes"] as String,
                demoRecord = true,
                createdAt = now,
                updatedAt = now
            )
        }
        val logObjs = auditLogs().map { (id, m) ->
            AuditLog(
                id = id,
                actorRole = m["actorRole"] as String,
                organisation = m["organisation"] as String,
                action = m["action"] as String,
                entityRef = m["entityRef"] as String,
                previousValue = m["previousValue"] as String,
                newValue = m["newValue"] as String,
                reason = m["reason"] as String,
                timestampLabel = m["timestampLabel"] as String,
                createdAt = now
            )
        }
        val profileDisplayName = if (role == UserRole.CITIZEN) {
            "Citizen Demo (${role.badgeId})"
        } else {
            "${role.shortLabel} Demo (${role.badgeId})"
        }
        return com.example.viewmodel.DigSafeWorkspaceData(
            profile = UserProfile(
                userId = "demo_${role.badgeId.lowercase()}",
                displayName = profileDisplayName,
                activeRole = role.name,
                organisation = role.defaultOrganisation,
                demoSeeded = true
            ),
            roads = roadObjs,
            proposals = propObjs,
            contracts = contractObjs,
            amendments = amendmentObjs,
            contractors = contractorObjs,
            progressReports = progressObjs,
            inspections = inspObjs,
            financialAlerts = alertObjs,
            trafficAdvisories = advObjs,
            citizenReports = repObjs,
            notifications = notifObjs,
            auditLogs = logObjs,
            conflicts = conflicts,
            wardReiMetrics = wardRei,
            restorationHistory = restorationHistory,
            citizenRatings = ratingObjs
        )
    }

    fun citizenRatings(): List<Pair<String, Map<String, Any>>> = listOf(
        "CRATE-WL-01" to mapOf(
            "proposalId" to "WL-PROP-10",
            "proposalCode" to "WL-2026-10",
            "projectName" to "Water & Fibre Duct (Completed)",
            "roadId" to "WL-ROAD-07",
            "roadName" to "Lady Jamshedji Rd, Mahim W",
            "tenderMaker" to "BMC Roads Dept (G-North Ward)",
            "companyName" to "Mumbai Civic Resurfacing",
            "projectScore" to 5,
            "tenderMakerScore" to 4,
            "companyScore" to 5,
            "comment" to "Smooth tarmac finish and lanes repainted cleanly.",
            "raterName" to "Priya Nair",
            "submittedDate" to "2026-12-20",
            "demoRecord" to true
        ),
        "CRATE-WL-02" to mapOf(
            "proposalId" to "WL-PROP-09",
            "proposalCode" to "WL-2026-09",
            "projectName" to "Stormwater & Water Feeder Pipeline",
            "roadId" to "WL-ROAD-11",
            "roadName" to "Gajanan Maharaj Rd, Goregaon West",
            "tenderMaker" to "BMC Hydraulic Dept (P-South Ward)",
            "companyName" to "Sahyadri Infra Works",
            "projectScore" to 2,
            "tenderMakerScore" to 2,
            "companyScore" to 2,
            "comment" to "Timeline extended and temporary patch is uneven.",
            "raterName" to "Rohan Deshmukh",
            "submittedDate" to "2026-12-22",
            "demoRecord" to true
        ),
        "CRATE-CL-01" to mapOf(
            "proposalId" to "CL-PROP-03",
            "proposalCode" to "CL-2026-03",
            "projectName" to "Ghatkopar Storm Drain Fix",
            "roadId" to "CL-ROAD-03",
            "roadName" to "LBS Marg, Ghatkopar West",
            "tenderMaker" to "BMC Storm Water Dept",
            "companyName" to "Sahyadri Infra Works",
            "projectScore" to 4,
            "tenderMakerScore" to 4,
            "companyScore" to 4,
            "comment" to "Rework made the road level again.",
            "raterName" to "Amit Shah",
            "submittedDate" to "2026-12-21",
            "demoRecord" to true
        )
    )
}
