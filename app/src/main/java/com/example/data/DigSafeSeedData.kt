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
            "status" to "PENDING",
            "defectsNotes" to "Bituminous layer looks uniform; awaiting final lane markings & sign-off.",
            "inspectionDate" to "2026-12-15",
            "aiObservationSummary" to "",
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
            "status" to "PENDING",
            "defectsNotes" to "Chamber cover flush check scheduled for tomorrow morning.",
            "inspectionDate" to "2026-12-15",
            "aiObservationSummary" to "",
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
            "message" to "Water, Power & Fibre plans overlap on WL-ROAD-01. Combine into 1 Joint Plan.",
            "category" to "CONFLICT",
            "entityRef" to "WL-ROAD-01",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 09:30 IST"
        ),
        "NTF-WL-02" to mapOf(
            "title" to "Audit Alert: 80% vs 52% Gap",
            "message" to "CON-2026-01 progress claim exceeds verified measurement by 28%.",
            "category" to "ANOMALY",
            "entityRef" to "ANOM-001",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 10:15 IST"
        ),
        "NTF-WL-03" to mapOf(
            "title" to "Andheri Link Rd Ready for QC Sign-Off",
            "message" to "INSP-2026-01 resurfacing completed (6/7 checks). Ready to reopen road.",
            "category" to "RESTORATION",
            "entityRef" to "INSP-2026-01",
            "read" to false,
            "timestampLabel" to "15 Dec 2026, 11:00 IST"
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
     * Builds an instant read-only in-memory workspace for Guest Mode
     * (never touches Firestore and complies with strict Google Sign-In auth rules).
     */
    fun buildGuestWorkspaceData(): com.example.viewmodel.DigSafeWorkspaceData {
        val now = Timestamp.now()
        val roadObjs = roads().map { (id, m) ->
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
        val propObjs = proposals().map { (id, m) ->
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
        val advObjs = trafficAdvisories().map { (id, m) ->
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
        val conflicts = DigSafeEngines.detectConflicts(roadObjs, propObjs)
        val wardRei = DigSafeEngines.computeWardReiMetrics(roadObjs)
        return com.example.viewmodel.DigSafeWorkspaceData(
            profile = UserProfile(
                userId = "guest",
                displayName = "Guest Visitor",
                activeRole = UserRole.CITIZEN.name,
                organisation = "Mumbai Western Line Public View",
                demoSeeded = true
            ),
            roads = roadObjs,
            proposals = propObjs,
            trafficAdvisories = advObjs,
            citizenReports = repObjs,
            conflicts = conflicts,
            wardReiMetrics = wardRei
        )
    }
}
