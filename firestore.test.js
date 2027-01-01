const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_digsafe_123";
const BOB_UID = "bob_digsafe_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across user workspace and subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("roads").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("proposals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("contracts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("auditLogs").get());
});

test("User profile create, allowed role switch, SUPER_ADMIN denial, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Reject self-assignment of SUPER_ADMIN role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Escalation Attempt",
      activeRole: "SUPER_ADMIN",
      organisation: "Unauthorized",
      demoSeeded: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Citizen Member",
      activeRole: "CITIZEN",
      organisation: "Mumbai Citizen",
      demoSeeded: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid non-role profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Verified Citizen",
      updatedAt: pastDate(1000),
    })
  );

  // Owner can switch between allowed workspace roles on login with the same email
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "MUNICIPAL_AUTHORITY",
      organisation: "Brihanmumbai Municipal Corp (Demo)",
      updatedAt: pastDate(700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "UTILITY_COMPANY",
      organisation: "Mahanagar Gas / Utility (Demo)",
      updatedAt: pastDate(600),
    })
  );

  // Reject escalation to SUPER_ADMIN on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "SUPER_ADMIN",
      organisation: "Unauthorized",
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isSuperBypass: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject list users
  await assertFails(aliceDb.collection("users").get());

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Tampered",
      updatedAt: pastDate(500),
    })
  );
});

test("Roads & Proposals: Kotlin-aligned payloads, updates, and invalid timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("roads").doc("ROAD-MH-001").set({
      roadCode: "ROAD-MH-001",
      name: "Dr. Annie Besant Road, Worli",
      city: "Mumbai",
      ward: "Ward G-South",
      category: "ARTERIAL",
      lengthKm: 2.4,
      startX: 0.15,
      startY: 0.25,
      endX: 0.85,
      endY: 0.25,
      startCoord: "19.0176, 72.8162",
      endCoord: "19.0021, 72.8154",
      condition: "UNDER_EXCAVATION",
      status: "PLANNED_EXCAVATION",
      excavationCount: 4,
      lastRestoredDate: "2025-11-18",
      utilities: ["WATER", "ELECTRICITY", "TELECOM", "SEWERAGE"],
      demoRecord: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("roads").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("roads").get()
  );

  // Proposal create (no 'id' key, optional jointPlanId omitted)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("proposals").doc("PROP-001").set({
      proposalCode: "PROP-2026-001",
      projectName: "Water Main Replacement - Worli Corridor",
      description: "Replacing 450mm ductile iron water main along northern carriageway.",
      utilityCategory: "WATER",
      agencyName: "Mumbai Hydraulic Dept (Demo)",
      roadId: "ROAD-MH-001",
      roadName: "Dr. Annie Besant Road, Worli",
      ward: "Ward G-South",
      startDate: "2026-12-20",
      endDate: "2027-01-12",
      durationDays: 23,
      lengthM: 650,
      widthM: 1.8,
      depthM: 2.1,
      contractorId: "CONT-01",
      contractorName: "Sahyadri Infra Works",
      estimatedCostInr: 14500000,
      status: "CONFLICT_DETECTED",
      executionStage: 2,
      reportedProgressPct: 0,
      verifiedProgressPct: 0,
      technicalSpecs: "450mm DI K9 pipe with granular bedding",
      demoRecord: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("proposals").doc("PROP-BAD").set({
      proposalCode: "PROP-2026-999",
      projectName: "Future Tamper",
      description: "Test",
      utilityCategory: "WATER",
      agencyName: "Test Agency",
      roadId: "ROAD-MH-001",
      roadName: "Worli",
      ward: "Ward G-South",
      startDate: "2026-12-20",
      endDate: "2027-01-01",
      durationDays: 12,
      lengthM: 100,
      widthM: 1.0,
      depthM: 1.5,
      contractorId: "CONT-01",
      contractorName: "Test",
      estimatedCostInr: 100000,
      status: "SUBMITTED",
      executionStage: 1,
      reportedProgressPct: 0,
      verifiedProgressPct: 0,
      technicalSpecs: "Specs",
      demoRecord: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Partial update on proposal
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("proposals").doc("PROP-001").update({
      status: "APPROVED",
      jointPlanId: "JWP-2026-01",
      updatedAt: pastDate(1000),
    })
  );
});

test("Contracts, Immutable Amendments, Financial Alerts, Inspections, Advisories & Audit Logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  // Contract create + update preserving originalAmountInr
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contracts").doc("CON-01").set({
      contractCode: "CON-2026-01",
      projectId: "PROP-001",
      projectName: "Water Main Replacement",
      roadId: "ROAD-MH-001",
      contractorId: "CONT-01",
      contractorName: "Sahyadri Infra Works",
      awardingOrg: "Mumbai Hydraulic Dept (Demo)",
      tenderRef: "TND-MH-2026-441",
      originalAmountInr: 14500000,
      revisedAmountInr: 14500000,
      billedAmountInr: 8200000,
      approvedAmountInr: 6500000,
      paidAmountInr: 5800000,
      retentionAmountInr: 725000,
      startDate: "2026-12-01",
      endDate: "2027-02-15",
      scopeSummary: "Excavation, pipe laying, hydro-testing, and bituminous resurfacing.",
      amendmentCount: 0,
      milestoneCompletionPct: 52,
      status: "ACTIVE",
      demoRecord: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject mutating originalAmountInr
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("contracts").doc("CON-01").update({
      originalAmountInr: 99999999,
      updatedAt: pastDate(1000),
    })
  );

  // Immutable amendment: create succeeds, update/delete fail
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("amendments").doc("AMD-01").set({
      contractId: "CON-01",
      contractCode: "CON-2026-01",
      versionNumber: 1,
      previousAmountInr: 14500000,
      revisedAmountInr: 16200000,
      reason: "Additional rock excavation encountered at chainage 320m.",
      approvalAuthority: "Municipal Commissioner (Demo)",
      approvalDate: "2026-12-10",
      demoRecord: true,
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("amendments").doc("AMD-01").update({
      reason: "Tampered reason",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("amendments").doc("AMD-01").delete()
  );

  // Financial Alert create + auditor status update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("financialAlerts").doc("ANOM-001").set({
      alertCode: "ANOM-001",
      contractId: "CON-01",
      contractCode: "CON-2026-01",
      roadId: "ROAD-MH-001",
      contractorName: "Sahyadri Infra Works",
      anomalyType: "PROGRESS_DISCREPANCY",
      flaggedMetric: "80% reported vs 52% verified (+28% variance)",
      reason: "Reported excavation completion exceeds verified measurement book entry by 28 percentage points; requires site inspection.",
      evidenceSummary: "MB-2026-88 records 338m completed vs 520m claimed.",
      severity: "HIGH",
      reviewStatus: "OPEN",
      auditorNotes: "Awaiting field verification.",
      demoRecord: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("financialAlerts").doc("ANOM-001").update({
      reviewStatus: "ESCALATED",
      auditorNotes: "Field measurement verified at 52%; escalated to Chief Engineer.",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable Audit Log: create succeeds, update & delete fail
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("LOG-001").set({
      actorRole: "AUDITOR",
      organisation: "Municipal Audit Directorate (Demo)",
      action: "ESCALATED_ANOMALY",
      entityRef: "ANOM-001",
      previousValue: "OPEN",
      newValue: "ESCALATED",
      reason: "28% discrepancy confirmed against measurement book",
      timestampLabel: "15 Dec 2026, 17:45 IST",
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("LOG-001").update({
      action: "TAMPERED",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("LOG-001").delete()
  );
});

test("CitizenReports & ProgressReports: optional photoBase64 stored and oversized photo rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(8000);
  const sampleBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==";

  // Citizen report with photo
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("citizenReports").doc("CIT-IMG-01").set({
      reportCode: "CIT-2026-501",
      roadId: "WL-ROAD-01",
      roadName: "S.V. Road, Bandra West",
      ward: "Ward H-W",
      category: "POOR_RESTORATION",
      description: "Uneven tarmac patch after trench refill.",
      reporterName: "Bandra Resident",
      status: "SUBMITTED",
      authorityResponse: "Queued for verification.",
      submittedDate: "2026-12-24",
      photoTag: "bandra_patch.jpg",
      photoBase64: sampleBase64,
      demoRecord: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Oversized photoBase64 (> 350000 chars) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("citizenReports").doc("CIT-IMG-BIG").set({
      reportCode: "CIT-2026-502",
      roadId: "WL-ROAD-01",
      roadName: "S.V. Road, Bandra West",
      ward: "Ward H-W",
      category: "POOR_RESTORATION",
      description: "Oversized image attempt.",
      reporterName: "Bandra Resident",
      status: "SUBMITTED",
      authorityResponse: "Queued.",
      submittedDate: "2026-12-24",
      photoTag: "huge.jpg",
      photoBase64: "A".repeat(350005),
      demoRecord: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Progress report with photo
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progressReports").doc("PRG-IMG-01").set({
      proposalId: "PROP-001",
      projectName: "Water Main Work",
      roadId: "WL-ROAD-01",
      contractorName: "Sahyadri Infra Works",
      stageIndex: 6,
      stageLabel: "6. Utility Work In Progress",
      reportedPct: 50,
      verifiedPct: 45,
      workSummary: "Trench excavation completed.",
      quantityCompleted: "200m",
      labourEquipment: "12 workers, 1 JCB",
      issuesEncountered: "None",
      gpsTag: "19.0544 N, 72.8402 E",
      reportDate: "2026-12-24",
      evidenceTag: "Site Photo",
      photoTag: "site_stage6.jpg",
      photoBase64: sampleBase64,
      demoRecord: true,
      createdAt: ts,
    })
  );
});

