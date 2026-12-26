const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const COMPANY_A = "company_a";
const COMPANY_B = "company_b";

const UIDS = {
  sysAdminA: "uid_sys_admin_a",
  gmA: "uid_gm_a",
  wmA: "uid_wm_a",
  acctA: "uid_acct_a",
  supA: "uid_sup_a",
  techA1: "uid_tech_a1",
  techA2: "uid_tech_a2",
  techA3: "uid_tech_a3",
  sysAdminB: "uid_sys_admin_b",
  techB: "uid_tech_b",
  inactiveA: "uid_inactive_a",
  pending: "uid_pending_user",
  pendingActiveNoCo: "uid_active_no_co",
  invalidRole: "uid_invalid_role",
  brandNew: "uid_brand_new",
};

const DELETABLE_MASTER_COLLECTIONS = [
  "manufacturers",
  "customers",
  "vehicleTypes",
];

const ARCHIVE_ONLY_MASTER_COLLECTIONS = [
  "technicians",
  "reportPreparers",
  "workshopManagers",
];

const MASTER_COLLECTIONS = [
  ...DELETABLE_MASTER_COLLECTIONS,
  ...ARCHIVE_ONLY_MASTER_COLLECTIONS,
];

let testEnv;

function past(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function future(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

function dbFor(uid, extraToken = {}) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@example.com`,
    email_verified: true,
    ...extraToken,
  }).firestore();
}

function makeUserDoc({ role, active, companyId, email, displayName = "User" }) {
  return {
    email: email || `${role}@example.com`,
    displayName,
    providerId: "google.com",
    role,
    active,
    companyId,
    createdAt: past(60000),
    lastLoginAt: past(5000),
  };
}

function makeMasterDoc(companyId, createdBy, overrides = {}) {
  return {
    companyId,
    nameAr: "مرسيدس اكتروس",
    nameEn: "Mercedes-Benz Actros",
    jobTitleAr: "ميكانيكي",
    jobTitleEn: "Mechanic",
    active: true,
    isDefault: false,
    signatureUrl: "https://res.cloudinary.com/demo/image/upload/v1/al-shaie/company_a/sig1.png",
    signaturePublicId: "al-shaie/company_a/signatures/technicians/sig1",
    createdBy,
    updatedBy: createdBy,
    createdAt: past(10000),
    updatedAt: past(5000),
    ...overrides,
  };
}

function makeCompanyInfoDoc(companyId, updatedBy, overrides = {}) {
  return {
    companyId,
    logoUrl: "https://res.cloudinary.com/demo/image/upload/v1/al-shaie/company_a/logo.png",
    logoPublicId: "al-shaie/company_a/branding/logo",
    nameEn: "Al Shaie Company",
    descriptionEn: "Truck Maintenance",
    crNumberEn: "1010640979",
    vatNumberEn: "31242608600003",
    nameAr: "شركة الشائع",
    descriptionAr: "صيانة الشاحنات",
    crNumberAr: "1010640979",
    vatNumberAr: "31242608600003",
    addressAr: "الرياض - السلي",
    phoneAr: "0114105551",
    mobileAr: "0550668333",
    emailAr: "info@alshaie.example.com",
    socialHandleAr: "@alshaie",
    addressEn: "Riyadh - Al Sulay",
    phoneEn: "0114105551",
    mobileEn: "0550668333",
    emailEn: "info@alshaie.example.com",
    socialHandleEn: "@alshaie",
    updatedBy,
    createdAt: past(10000),
    updatedAt: past(5000),
    ...overrides,
  };
}

function makeVehicleDoc(companyId, createdBy, overrides = {}) {
  return {
    companyId,
    manufacturerId: "mfg_1",
    makeAr: "مرسيدس",
    makeEn: "Mercedes",
    model: "Actros",
    year: "2024",
    plateNumber: "ABC 1234",
    plateNumberNormalized: "ABC 1234",
    vin: "WDB9634031L123456",
    vinNormalized: "WDB9634031L123456",
    odometerReading: "125000",
    customerId: "cust_1",
    customerNameAr: "شركة التميمي",
    customerNameEn: "Tamimi Markets",
    vehicleTypeId: "vtype_1",
    vehicleTypeNameAr: "شاحنة نقل ثقيل",
    vehicleTypeNameEn: "Heavy Truck",
    additionalNotes: "Regular fleet unit",
    createdBy,
    updatedBy: createdBy,
    createdAt: past(10000),
    updatedAt: past(5000),
    ...overrides,
  };
}

function makeReportDoc(companyId, createdBy, overrides = {}) {
  return {
    companyId,
    reportNumber: "ASC-2026-000001",
    vehicleId: "veh_1",
    manufacturerId: "mfg_1",
    makeAr: "مرسيدس",
    makeEn: "Mercedes",
    vehicleModel: "Actros",
    vehicleYear: "2024",
    plateNumber: "ABC 1234",
    vin: "WDB9634031L123456",
    odometerReading: "125000",
    customerId: "cust_1",
    customerNameAr: "شركة التميمي",
    customerNameEn: "Tamimi Markets",
    vehicleTypeId: "vtype_1",
    vehicleTypeNameAr: "شاحنة",
    vehicleTypeNameEn: "Truck",
    dateOfRepair: "2026-12-22",
    workOrderNumber: "WO-100",
    quotationNumber: "QT-100",
    customerComplaint: "Brake air pressure drop",
    initialSymptoms: "Low pressure warning",
    vehicleConditionOnArrival: "Drivable with caution",
    faultCodes: [
      { id: "fc_1", code: "SPN-100", description: "Low oil pressure sensor signal" },
    ],
    diagnosticProcedures: [
      { id: "dp_1", step: "Pressure test", result: "Found valve leak" },
    ],
    actualTestResults: "4.2 bar leak",
    measurements: "4.2 bar vs 8.5 bar spec",
    confirmedRootCause: "Defective relay valve",
    repairWorks: ["Replaced relay valve"],
    repairWorkItems: [
      { id: "rw_1", description: "Replace relay valve", completed: true },
    ],
    partsReplaced: [
      { id: "pt_1", name: "Relay Valve", partNumber: "MB-9988", quantity: "1" },
    ],
    additionalTechnicalNotes: "Retested after warm-up",
    finalInspectionResults: "Passed",
    operationalTest: "OK",
    roadTestResults: "OK",
    faultResolvedStatus: "PARTIALLY",
    technicalRecommendations: "Recheck after 5000 km",
    similarFaultRecommendations: "Inspect fleet valves",
    technicians: [
      {
        id: "ti_1",
        masterTechnicianId: "tech_m1",
        nameAr: "بلال",
        nameEn: "Bilal",
        jobTitleAr: "ميكانيكي",
        jobTitleEn: "Mechanic",
        signatureUrl: "https://res.cloudinary.com/demo/image/upload/v1/al-shaie/company_a/sig_tech.png",
        signaturePublicId: "al-shaie/company_a/signatures/technicians/sig_tech",
      },
    ],
    preparerId: "prep_1",
    preparedBy: "Preparer One",
    preparedBySignatureUrl: "https://res.cloudinary.com/demo/image/upload/v1/al-shaie/company_a/sig_prep.png",
    preparedBySignaturePublicId: "al-shaie/company_a/signatures/preparers/sig_prep",
    managerId: "mgr_1",
    technicalSupervisor: "Manager One",
    supervisorSignatureUrl: "https://res.cloudinary.com/demo/image/upload/v1/al-shaie/company_a/sig_mgr.png",
    supervisorSignaturePublicId: "al-shaie/company_a/signatures/managers/sig_mgr",
    photos: [
      {
        id: "ph_1",
        url: "https://res.cloudinary.com/demo/image/upload/v1/al-shaie/company_a/reports/p1.jpg",
        publicId: "al-shaie/company_a/reports/p1",
        caption: "Damaged valve",
        category: "DAMAGED",
        addedAt: Date.now() - 5000,
      },
    ],
    reportLanguage: "ar",
    status: "draft",
    assignedTechnicianUids: [UIDS.techA1],
    createdBy,
    updatedBy: createdBy,
    createdAt: past(10000),
    updatedAt: past(5000),
    ...overrides,
  };
}

function makeMaintenanceCardDoc(companyId, reportId, createdBy, overrides = {}) {
  return {
    companyId,
    reportId,
    reportNumber: "ASC-2026-000001",
    plateNumber: "ABC 1234",
    driverName: "Ahmed Driver",
    driverMobile: "0551234567",
    driverSignatureUrl: "https://res.cloudinary.com/demo/image/upload/v1/al-shaie/company_a/signatures/drivers/d1.png",
    driverSignaturePublicId: "al-shaie/company_a/signatures/drivers/d1",
    status: "draft",
    assignedTechnicianUids: [UIDS.techA1],
    createdBy,
    updatedBy: createdBy,
    createdAt: past(10000),
    updatedAt: past(5000),
    ...overrides,
  };
}

function makeFinancialDoc(companyId, createdBy, overrides = {}) {
  return {
    companyId,
    documentNumber: "QT-2026-0001",
    reportId: "rep_a1",
    customerId: "cust_1",
    customerNameAr: "شركة التميمي",
    customerNameEn: "Tamimi Markets",
    status: "draft",
    subtotalAmount: 1000,
    taxAmount: 150,
    totalAmount: 1150,
    currency: "SAR",
    notes: "Net 30",
    issuedDate: "2026-12-22",
    dueDate: "2027-01-21",
    createdBy,
    updatedBy: createdBy,
    createdAt: past(10000),
    updatedAt: past(5000),
    ...overrides,
  };
}

function makeMaxSizeReportDoc(companyId, createdBy) {
  const s = (ch, n) => ch.repeat(n);
  return {
    companyId,
    reportNumber: s("R", 64),
    vehicleId: s("v", 128),
    manufacturerId: s("m", 128),
    makeAr: s("م", 150),
    makeEn: s("M", 150),
    vehicleModel: s("X", 150),
    vehicleYear: s("2", 16),
    plateNumber: s("P", 40),
    vin: s("V", 40),
    odometerReading: s("9", 40),
    customerId: s("c", 128),
    customerNameAr: s("ع", 200),
    customerNameEn: s("C", 200),
    vehicleTypeId: s("t", 128),
    vehicleTypeNameAr: s("ش", 150),
    vehicleTypeNameEn: s("T", 150),
    dateOfRepair: s("2", 40),
    workOrderNumber: s("W", 64),
    quotationNumber: s("Q", 64),
    customerComplaint: s("a", 4000),
    initialSymptoms: s("b", 4000),
    vehicleConditionOnArrival: s("c", 4000),
    faultCodes: Array.from({ length: 6 }, (_, i) => ({
      id: `fc_${i}`,
      code: s("F", 64),
      description: s("d", 1000),
    })),
    diagnosticProcedures: Array.from({ length: 6 }, (_, i) => ({
      id: `dp_${i}`,
      step: s("s", 1000),
      result: s("r", 1000),
    })),
    actualTestResults: s("e", 4000),
    measurements: s("f", 4000),
    confirmedRootCause: s("g", 4000),
    repairWorks: Array.from({ length: 8 }, () => s("w", 1000)),
    repairWorkItems: Array.from({ length: 8 }, (_, i) => ({
      id: `rw_${i}`,
      description: s("x", 1000),
      completed: i % 2 === 0,
    })),
    partsReplaced: Array.from({ length: 8 }, (_, i) => ({
      id: `pt_${i}`,
      name: s("n", 300),
      partNumber: s("p", 100),
      quantity: s("1", 40),
    })),
    additionalTechnicalNotes: s("h", 4000),
    finalInspectionResults: s("i", 4000),
    operationalTest: s("j", 4000),
    roadTestResults: s("k", 4000),
    faultResolvedStatus: "PARTIALLY",
    technicalRecommendations: s("l", 4000),
    similarFaultRecommendations: s("m", 4000),
    technicians: Array.from({ length: 4 }, (_, i) => ({
      id: `ti_${i}`,
      masterTechnicianId: s("k", 128),
      nameAr: s("ف", 200),
      nameEn: s("N", 200),
      jobTitleAr: s("و", 150),
      jobTitleEn: s("J", 150),
      signatureUrl: `https://res.cloudinary.com/demo/image/upload/${s("u", 940)}.png`,
      signaturePublicId: `al-shaie/${s("p", 240)}`,
    })),
    preparerId: s("p", 128),
    preparedBy: s("P", 200),
    preparedBySignatureUrl: `https://res.cloudinary.com/demo/image/upload/${s("q", 940)}.png`,
    preparedBySignaturePublicId: `al-shaie/${s("r", 240)}`,
    managerId: s("g", 128),
    technicalSupervisor: s("S", 200),
    supervisorSignatureUrl: `https://res.cloudinary.com/demo/image/upload/${s("s", 940)}.png`,
    supervisorSignaturePublicId: `al-shaie/${s("t", 240)}`,
    photos: Array.from({ length: 6 }, (_, i) => ({
      id: `ph_${i}`,
      url: `https://res.cloudinary.com/demo/image/upload/${s("z", 940)}.jpg`,
      publicId: `al-shaie/${s("y", 240)}`,
      caption: s("z", 500),
      category: "DAMAGED",
      addedAt: Date.now() - 1000,
    })),
    reportLanguage: "ar",
    status: "draft",
    assignedTechnicianUids: Array.from({ length: 6 }, (_, i) => `uid_assigned_${i}`),
    createdBy,
    updatedBy: createdBy,
    createdAt: past(10000),
    updatedAt: past(5000),
  };
}

async function seedBaseFixtures() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const batch = db.batch();

    // Users
    batch.set(db.collection("users").doc(UIDS.sysAdminA), makeUserDoc({ role: "system_admin", active: true, companyId: COMPANY_A, email: `${UIDS.sysAdminA}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.gmA), makeUserDoc({ role: "general_manager", active: true, companyId: COMPANY_A, email: `${UIDS.gmA}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.wmA), makeUserDoc({ role: "workshop_manager", active: true, companyId: COMPANY_A, email: `${UIDS.wmA}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.acctA), makeUserDoc({ role: "accountant", active: true, companyId: COMPANY_A, email: `${UIDS.acctA}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.supA), makeUserDoc({ role: "maintenance_supervisor", active: true, companyId: COMPANY_A, email: `${UIDS.supA}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.techA1), makeUserDoc({ role: "technician", active: true, companyId: COMPANY_A, email: `${UIDS.techA1}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.techA2), makeUserDoc({ role: "technician", active: true, companyId: COMPANY_A, email: `${UIDS.techA2}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.techA3), makeUserDoc({ role: "technician", active: true, companyId: COMPANY_A, email: `${UIDS.techA3}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.sysAdminB), makeUserDoc({ role: "system_admin", active: true, companyId: COMPANY_B, email: `${UIDS.sysAdminB}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.techB), makeUserDoc({ role: "technician", active: true, companyId: COMPANY_B, email: `${UIDS.techB}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.inactiveA), makeUserDoc({ role: "technician", active: false, companyId: COMPANY_A, email: `${UIDS.inactiveA}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.pending), makeUserDoc({ role: "technician", active: false, companyId: "", email: `${UIDS.pending}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.pendingActiveNoCo), makeUserDoc({ role: "technician", active: true, companyId: "", email: `${UIDS.pendingActiveNoCo}@example.com` }));
    batch.set(db.collection("users").doc(UIDS.invalidRole), makeUserDoc({ role: "super_hacker", active: true, companyId: COMPANY_A, email: `${UIDS.invalidRole}@example.com` }));

    // Companies
    batch.set(db.collection("companies").doc(COMPANY_A), { nameAr: "الشائع", nameEn: "Al Shaie", active: true, createdAt: past(10000), updatedAt: past(5000) });
    batch.set(db.collection("companies").doc(COMPANY_B), { nameAr: "شركة ب", nameEn: "Company B", active: true, createdAt: past(10000), updatedAt: past(5000) });

    // Master Data
    for (const col of MASTER_COLLECTIONS) {
      batch.set(db.collection(col).doc("doc_a1"), makeMasterDoc(COMPANY_A, UIDS.sysAdminA));
      batch.set(db.collection(col).doc("doc_b1"), makeMasterDoc(COMPANY_B, UIDS.sysAdminB));
    }

    // Company Info
    batch.set(db.collection("companyInfo").doc(COMPANY_A), makeCompanyInfoDoc(COMPANY_A, UIDS.sysAdminA));
    batch.set(db.collection("companyInfo").doc(COMPANY_B), makeCompanyInfoDoc(COMPANY_B, UIDS.sysAdminB));

    // Vehicles
    batch.set(db.collection("vehicles").doc("veh_a1"), makeVehicleDoc(COMPANY_A, UIDS.supA));
    batch.set(db.collection("vehicles").doc("veh_b1"), makeVehicleDoc(COMPANY_B, UIDS.sysAdminB));

    // Inspection Reports
    batch.set(db.collection("inspectionReports").doc("rep_a_own_tech1"), makeReportDoc(COMPANY_A, UIDS.techA1, { assignedTechnicianUids: [] }));
    batch.set(db.collection("inspectionReports").doc("rep_a_assigned_tech1"), makeReportDoc(COMPANY_A, UIDS.supA, { assignedTechnicianUids: [UIDS.techA1] }));
    batch.set(db.collection("inspectionReports").doc("rep_a_unrelated"), makeReportDoc(COMPANY_A, UIDS.techA2, { assignedTechnicianUids: [UIDS.techA2] }));
    batch.set(db.collection("inspectionReports").doc("rep_a_pending"), makeReportDoc(COMPANY_A, UIDS.techA1, { status: "pending_approval", assignedTechnicianUids: [UIDS.techA1] }));
    batch.set(db.collection("inspectionReports").doc("rep_a_approved"), makeReportDoc(COMPANY_A, UIDS.supA, { status: "approved", assignedTechnicianUids: [UIDS.techA1] }));
    batch.set(db.collection("inspectionReports").doc("rep_a_closed"), makeReportDoc(COMPANY_A, UIDS.wmA, { status: "closed", assignedTechnicianUids: [UIDS.techA1] }));
    batch.set(db.collection("inspectionReports").doc("rep_b1"), makeReportDoc(COMPANY_B, UIDS.sysAdminB, { assignedTechnicianUids: [UIDS.techB] }));

    // Maintenance Cards (1-to-1 keyed by reportId)
    batch.set(db.collection("maintenanceCards").doc("rep_a_assigned_tech1"), makeMaintenanceCardDoc(COMPANY_A, "rep_a_assigned_tech1", UIDS.supA, { assignedTechnicianUids: [UIDS.techA1] }));
    batch.set(db.collection("maintenanceCards").doc("rep_a_unrelated"), makeMaintenanceCardDoc(COMPANY_A, "rep_a_unrelated", UIDS.supA, { assignedTechnicianUids: [UIDS.techA2] }));
    batch.set(db.collection("maintenanceCards").doc("rep_a_closed"), makeMaintenanceCardDoc(COMPANY_A, "rep_a_closed", UIDS.wmA, { status: "closed", assignedTechnicianUids: [UIDS.techA1] }));
    batch.set(db.collection("maintenanceCards").doc("rep_b1"), makeMaintenanceCardDoc(COMPANY_B, "rep_b1", UIDS.sysAdminB, { assignedTechnicianUids: [UIDS.techB] }));

    // Quotations & Invoices
    batch.set(db.collection("quotations").doc("qt_a_draft"), makeFinancialDoc(COMPANY_A, UIDS.acctA));
    batch.set(db.collection("quotations").doc("qt_a_paid"), makeFinancialDoc(COMPANY_A, UIDS.acctA, { status: "paid" }));
    batch.set(db.collection("quotations").doc("qt_b1"), makeFinancialDoc(COMPANY_B, UIDS.sysAdminB));
    batch.set(db.collection("invoices").doc("inv_a_draft"), makeFinancialDoc(COMPANY_A, UIDS.acctA, { documentNumber: "INV-2026-0001" }));
    batch.set(db.collection("invoices").doc("inv_a_locked"), makeFinancialDoc(COMPANY_A, UIDS.acctA, { documentNumber: "INV-2026-0002", status: "locked" }));
    batch.set(db.collection("invoices").doc("inv_b1"), makeFinancialDoc(COMPANY_B, UIDS.sysAdminB, { documentNumber: "INV-2026-0009" }));

    // Audit Logs
    batch.set(db.collection("auditLogs").doc("log_a1"), {
      companyId: COMPANY_A,
      actorUid: UIDS.sysAdminA,
      action: "ACTIVATE_USER",
      targetCollection: "users",
      targetId: UIDS.techA1,
      summary: "Activated techA1",
      createdAt: past(10000),
    });
    batch.set(db.collection("auditLogs").doc("log_b1"), {
      companyId: COMPANY_B,
      actorUid: UIDS.sysAdminB,
      action: "ACTIVATE_USER",
      targetCollection: "users",
      targetId: UIDS.techB,
      summary: "Activated techB",
      createdAt: past(10000),
    });

    await batch.commit();
  });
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
  await seedBaseFixtures();
});

// =============================================================================
// 1. Unauthenticated, Inactive, Missing CompanyId, Invalid Role, Unknown Path
// =============================================================================
test("Unauthenticated user denied on all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const cols = [
    "users", "companies", "counters", ...MASTER_COLLECTIONS,
    "companyInfo", "vehicles", "inspectionReports", "maintenanceCards",
    "quotations", "invoices", "auditLogs", "unknownCol",
  ];
  for (const col of cols) {
    await assertFails(db.collection(col).get());
    await assertFails(db.collection(col).doc("doc_a1").get());
  }
  await assertFails(db.collection("inspectionReports").doc("x1").set(makeReportDoc(COMPANY_A, UIDS.techA1)));
});

test("Inactive, missing-companyId, invalid-role, and profile-less users denied", async () => {
  for (const uid of [UIDS.inactiveA, UIDS.pending, UIDS.pendingActiveNoCo, UIDS.invalidRole, UIDS.brandNew]) {
    const db = dbFor(uid);
    await assertFails(db.collection("manufacturers").where("companyId", "==", COMPANY_A).get());
    await assertFails(db.collection("vehicles").where("companyId", "==", COMPANY_A).get());
    await assertFails(db.collection("inspectionReports").where("companyId", "==", COMPANY_A).get());
    await assertFails(db.collection("companyInfo").doc(COMPANY_A).get());
    await assertFails(db.collection("counters").doc(COMPANY_A).get());
    await assertFails(db.collection("maintenanceCards").doc("rep_a_assigned_tech1").get());
    await assertFails(db.collection("quotations").where("companyId", "==", COMPANY_A).get());
    await assertFails(db.collection("auditLogs").where("companyId", "==", COMPANY_A).get());
  }
});

test("Unknown path denied even for system_admin", async () => {
  const db = dbFor(UIDS.sysAdminA);
  await assertFails(db.collection("secretBackdoor").doc("d1").set({ x: 1 }));
  await assertFails(db.collection("secretBackdoor").doc("d1").get());
});

// =============================================================================
// 2. Users & Explicit UID-Based Pending User Onboarding
// =============================================================================
test("Self-registration forces inactive unassigned technician and blocks escalation", async () => {
  const db = dbFor(UIDS.brandNew, { email: "new@example.com", email_verified: false });

  // Escalation / active / assigned company / spoofed email must fail
  await assertFails(db.collection("users").doc(UIDS.brandNew).set(makeUserDoc({ role: "system_admin", active: false, companyId: "", email: "new@example.com" })));
  await assertFails(db.collection("users").doc(UIDS.brandNew).set(makeUserDoc({ role: "technician", active: true, companyId: "", email: "new@example.com" })));
  await assertFails(db.collection("users").doc(UIDS.brandNew).set(makeUserDoc({ role: "technician", active: false, companyId: COMPANY_A, email: "new@example.com" })));
  await assertFails(db.collection("users").doc(UIDS.brandNew).set(makeUserDoc({ role: "technician", active: false, companyId: "", email: "spoof@example.com" })));
  await assertFails(db.collection("users").doc(UIDS.brandNew).set({ ...makeUserDoc({ role: "technician", active: false, companyId: "", email: "new@example.com" }), lastLoginAt: future() }));

  // Valid self-registration succeeds
  await assertSucceeds(db.collection("users").doc(UIDS.brandNew).set(makeUserDoc({ role: "technician", active: false, companyId: "", email: "new@example.com" })));

  // Owner cannot self-escalate role/active/companyId
  await assertFails(db.collection("users").doc(UIDS.brandNew).update({ role: "system_admin" }));
  await assertFails(db.collection("users").doc(UIDS.brandNew).update({ active: true }));
  await assertFails(db.collection("users").doc(UIDS.brandNew).update({ companyId: COMPANY_A }));
  // Owner cannot change email when email_verified == false
  await assertFails(db.collection("users").doc(UIDS.brandNew).update({ email: "other@example.com", lastLoginAt: past(1000) }));
  // Owner can update displayName & lastLoginAt
  await assertSucceeds(db.collection("users").doc(UIDS.brandNew).update({ displayName: "New Tech", lastLoginAt: past(1000) }));
});

test("Pending user onboarding: system_admin cannot read other companies or list unassigned users", async () => {
  const adminA = dbFor(UIDS.sysAdminA);

  // Same-company get/list works
  await assertSucceeds(adminA.collection("users").doc(UIDS.techA1).get());
  await assertSucceeds(adminA.collection("users").where("companyId", "==", COMPANY_A).get());

  // Cross-company get/list & global list fail
  await assertFails(adminA.collection("users").doc(UIDS.techB).get());
  await assertFails(adminA.collection("users").doc(UIDS.pending).get());
  await assertFails(adminA.collection("users").where("companyId", "==", COMPANY_B).get());
  await assertFails(adminA.collection("users").where("companyId", "==", "").get());
  await assertFails(adminA.collection("users").get());

  // Blind UID activation works ONLY for valid unassigned inactive pending user
  await assertSucceeds(adminA.collection("users").doc(UIDS.pending).update({
    displayName: "Onboarded Tech",
    role: "technician",
    active: true,
    companyId: COMPANY_A,
  }));

  // Cannot hijack active unassigned user or company_b user
  await assertFails(adminA.collection("users").doc(UIDS.pendingActiveNoCo).update({
    displayName: "Hijack",
    role: "technician",
    active: true,
    companyId: COMPANY_A,
  }));
  await assertFails(adminA.collection("users").doc(UIDS.techB).update({
    displayName: "Hijack B",
    role: "technician",
    active: true,
    companyId: COMPANY_A,
  }));

  // Admin cannot assign a user to another company or demote/deactivate self
  await assertFails(adminA.collection("users").doc(UIDS.techA1).update({
    displayName: "Move",
    role: "technician",
    active: true,
    companyId: COMPANY_B,
  }));
  await assertFails(adminA.collection("users").doc(UIDS.sysAdminA).update({
    displayName: "Self Demote",
    role: "technician",
    active: true,
    companyId: COMPANY_A,
  }));
  await assertFails(adminA.collection("users").doc(UIDS.sysAdminA).update({
    displayName: "Self Disable",
    role: "system_admin",
    active: false,
    companyId: COMPANY_A,
  }));

  // Non-admins cannot activate users; nobody can delete users
  await assertFails(dbFor(UIDS.gmA).collection("users").doc(UIDS.techA1).update({ role: "workshop_manager" }));
  await assertFails(adminA.collection("users").doc(UIDS.techA1).delete());
});

// =============================================================================
// 3. Companies Collection
// =============================================================================
test("Companies: member read, system_admin name update only, no list/create/delete", async () => {
  await assertSucceeds(dbFor(UIDS.techA1).collection("companies").doc(COMPANY_A).get());
  await assertFails(dbFor(UIDS.techA1).collection("companies").doc(COMPANY_B).get());
  await assertFails(dbFor(UIDS.sysAdminA).collection("companies").get());
  await assertFails(dbFor(UIDS.sysAdminA).collection("companies").doc("company_c").set({ nameAr: "ج", nameEn: "C", active: true, createdAt: past(), updatedAt: past() }));
  await assertSucceeds(dbFor(UIDS.sysAdminA).collection("companies").doc(COMPANY_A).update({ nameAr: "الشائع 2", updatedAt: past(1000) }));
  await assertFails(dbFor(UIDS.sysAdminA).collection("companies").doc(COMPANY_A).update({ active: false, updatedAt: past(1000) }));
  await assertFails(dbFor(UIDS.gmA).collection("companies").doc(COMPANY_A).update({ nameEn: "GM Edit", updatedAt: past(1000) }));
  await assertFails(dbFor(UIDS.sysAdminA).collection("companies").doc(COMPANY_A).delete());
});

// =============================================================================
// 4. Master Data (all 6 collections)
// =============================================================================
test("All 6 master collections enforce RBAC, company isolation, and media rules", async () => {
  for (const col of MASTER_COLLECTIONS) {
    // All 6 company_a roles can read & list own company
    for (const uid of [UIDS.sysAdminA, UIDS.gmA, UIDS.wmA, UIDS.acctA, UIDS.supA, UIDS.techA1]) {
      await assertSucceeds(dbFor(uid).collection(col).doc("doc_a1").get());
      await assertSucceeds(dbFor(uid).collection(col).where("companyId", "==", COMPANY_A).get());
      await assertFails(dbFor(uid).collection(col).doc("doc_b1").get());
      await assertFails(dbFor(uid).collection(col).get());
    }

    // Create/update allowed ONLY for sysAdmin, GM, workshopManager
    for (const uid of [UIDS.sysAdminA, UIDS.gmA, UIDS.wmA]) {
      await assertSucceeds(dbFor(uid).collection(col).doc(`new_${uid}`).set(makeMasterDoc(COMPANY_A, uid)));
      await assertSucceeds(dbFor(uid).collection(col).doc("doc_a1").update({ nameEn: "Updated", updatedBy: uid, updatedAt: past(1000) }));
    }
    for (const uid of [UIDS.acctA, UIDS.supA, UIDS.techA1]) {
      await assertFails(dbFor(uid).collection(col).doc(`bad_${uid}`).set(makeMasterDoc(COMPANY_A, uid)));
      await assertFails(dbFor(uid).collection(col).doc("doc_a1").update({ nameEn: "Nope", updatedBy: uid, updatedAt: past(1000) }));
    }

    // Immutable isDefault & media validation
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({ isDefault: true, updatedBy: UIDS.sysAdminA, updatedAt: past(1000) }));
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("bad_b64").set(makeMasterDoc(COMPANY_A, UIDS.sysAdminA, { signatureUrl: "data:image/png;base64,AAAA" })));
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("bad_pid").set(makeMasterDoc(COMPANY_A, UIDS.sysAdminA, { signaturePublicId: "al-shaie/../evil" })));

    // Delete rules:
    // - deletable master collections allow ONLY system_admin & general_manager
    // - archive-only master collections deny hard delete for EVERY role
    await assertFails(dbFor(UIDS.wmA).collection(col).doc("doc_a1").delete());
    await assertFails(dbFor(UIDS.supA).collection(col).doc("doc_a1").delete());
    await assertFails(dbFor(UIDS.acctA).collection(col).doc("doc_a1").delete());
    await assertFails(dbFor(UIDS.techA1).collection(col).doc("doc_a1").delete());
    await assertFails(dbFor(UIDS.sysAdminB).collection(col).doc("doc_a1").delete());
    if (DELETABLE_MASTER_COLLECTIONS.includes(col)) {
      await assertSucceeds(dbFor(UIDS.gmA).collection(col).doc("doc_a1").delete());
      await assertSucceeds(dbFor(UIDS.sysAdminA).collection(col).doc(`new_${UIDS.sysAdminA}`).delete());
    } else {
      await assertFails(dbFor(UIDS.gmA).collection(col).doc("doc_a1").delete());
      await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").delete());
    }
  }
});

test("Archive-only master collections enforce soft archive, reactivation, read retention, and signature updates", async () => {
  const archiveAllowedUids = [UIDS.sysAdminA, UIDS.gmA, UIDS.wmA];
  const archiveDeniedUids = [
    UIDS.acctA,
    UIDS.supA,
    UIDS.techA1,
    UIDS.inactiveA,
    UIDS.pending,
    UIDS.pendingActiveNoCo,
    UIDS.invalidRole,
    UIDS.brandNew,
    UIDS.sysAdminB,
    UIDS.techB,
  ];
  const allDeleteDeniedUids = [...archiveAllowedUids, ...archiveDeniedUids];
  const allActiveCompanyReaders = [
    UIDS.sysAdminA,
    UIDS.gmA,
    UIDS.wmA,
    UIDS.acctA,
    UIDS.supA,
    UIDS.techA1,
  ];

  for (const col of ARCHIVE_ONLY_MASTER_COLLECTIONS) {
    // 1. Hard delete denied for EVERY role, inactive, invalid, and cross-company user
    for (const uid of allDeleteDeniedUids) {
      await assertFails(dbFor(uid).collection(col).doc("doc_a1").delete());
    }

    // Read original snapshot (with rules disabled) to verify partial updates preserve fields
    let baseline;
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const snap = await ctx.firestore().collection(col).doc("doc_a1").get();
      baseline = snap.data();
    });

    // 2. Archive (active=false) and reactivate (active=true) allowed ONLY for sysAdmin, GM, workshopManager
    for (const uid of archiveAllowedUids) {
      await assertSucceeds(dbFor(uid).collection(col).doc("doc_a1").update({
        active: false,
        updatedBy: uid,
        updatedAt: past(2000),
      }));

      await testEnv.withSecurityRulesDisabled(async (ctx) => {
        const afterArchive = (await ctx.firestore().collection(col).doc("doc_a1").get()).data();
        assert.equal(afterArchive.active, false);
        assert.equal(afterArchive.updatedBy, uid);
        assert.equal(afterArchive.nameAr, baseline.nameAr);
        assert.equal(afterArchive.nameEn, baseline.nameEn);
        assert.equal(afterArchive.jobTitleAr, baseline.jobTitleAr);
        assert.equal(afterArchive.jobTitleEn, baseline.jobTitleEn);
        assert.equal(afterArchive.signatureUrl, baseline.signatureUrl);
        assert.equal(afterArchive.signaturePublicId, baseline.signaturePublicId);
        assert.equal(afterArchive.companyId, baseline.companyId);
        assert.equal(afterArchive.createdBy, baseline.createdBy);
        assert.equal(afterArchive.isDefault, baseline.isDefault);
      });

      await assertSucceeds(dbFor(uid).collection(col).doc("doc_a1").update({
        active: true,
        updatedBy: uid,
        updatedAt: past(1500),
      }));
    }

    // 3. Archive and reactivate denied for other roles, inactive/invalid users, and cross-company users
    for (const uid of archiveDeniedUids) {
      await assertFails(dbFor(uid).collection(col).doc("doc_a1").update({
        active: false,
        updatedBy: uid,
        updatedAt: past(1200),
      }));
      await assertFails(dbFor(uid).collection(col).doc("doc_a1").update({
        active: true,
        updatedBy: uid,
        updatedAt: past(1200),
      }));
    }

    // 4. Non-boolean active and isDefault mutation denied
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({
      active: "false",
      updatedBy: UIDS.sysAdminA,
      updatedAt: past(1000),
    }));
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({
      active: 0,
      updatedBy: UIDS.sysAdminA,
      updatedAt: past(1000),
    }));
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({
      active: null,
      updatedBy: UIDS.sysAdminA,
      updatedAt: past(1000),
    }));
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({
      active: false,
      isDefault: true,
      updatedBy: UIDS.sysAdminA,
      updatedAt: past(1000),
    }));

    // 5. Archive record, then verify read retention for all active company roles (and denial for others)
    await assertSucceeds(dbFor(UIDS.wmA).collection(col).doc("doc_a1").update({
      active: false,
      updatedBy: UIDS.wmA,
      updatedAt: past(1000),
    }));

    for (const uid of allActiveCompanyReaders) {
      const snap = await assertSucceeds(dbFor(uid).collection(col).doc("doc_a1").get());
      assert.equal(snap.data().active, false);
      const listSnap = await assertSucceeds(dbFor(uid).collection(col).where("companyId", "==", COMPANY_A).get());
      assert.ok(listSnap.docs.some((d) => d.id === "doc_a1" && d.data().active === false));
    }
    for (const uid of [UIDS.sysAdminB, UIDS.techB, UIDS.inactiveA]) {
      await assertFails(dbFor(uid).collection(col).doc("doc_a1").get());
      await assertFails(dbFor(uid).collection(col).where("companyId", "==", COMPANY_A).get());
    }

    // 6. Partial signature update & clear on archived record preserve active=false, name, and job title
    const newSigUrl = "https://res.cloudinary.com/demo/image/upload/v2/al-shaie/company_a/doc_a1_sig2.png";
    const newSigPid = "al-shaie/company_a/signatures/doc_a1_sig2";
    await assertSucceeds(dbFor(UIDS.gmA).collection(col).doc("doc_a1").update({
      signatureUrl: newSigUrl,
      signaturePublicId: newSigPid,
      updatedBy: UIDS.gmA,
      updatedAt: past(900),
    }));
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const afterSig = (await ctx.firestore().collection(col).doc("doc_a1").get()).data();
      assert.equal(afterSig.active, false);
      assert.equal(afterSig.nameAr, baseline.nameAr);
      assert.equal(afterSig.nameEn, baseline.nameEn);
      assert.equal(afterSig.jobTitleAr, baseline.jobTitleAr);
      assert.equal(afterSig.jobTitleEn, baseline.jobTitleEn);
      assert.equal(afterSig.signatureUrl, newSigUrl);
      assert.equal(afterSig.signaturePublicId, newSigPid);
    });

    // Clear signature on archived record
    await assertSucceeds(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({
      signatureUrl: "",
      signaturePublicId: "",
      updatedBy: UIDS.sysAdminA,
      updatedAt: past(800),
    }));
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const afterClear = (await ctx.firestore().collection(col).doc("doc_a1").get()).data();
      assert.equal(afterClear.active, false);
      assert.equal(afterClear.nameAr, baseline.nameAr);
      assert.equal(afterClear.nameEn, baseline.nameEn);
      assert.equal(afterClear.jobTitleAr, baseline.jobTitleAr);
      assert.equal(afterClear.jobTitleEn, baseline.jobTitleEn);
      assert.equal(afterClear.signatureUrl, "");
      assert.equal(afterClear.signaturePublicId, "");
    });

    // Invalid media & unauthorized signature update on archived record still denied
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({
      signatureUrl: "http://insecure.example.com/sig.png",
      signaturePublicId: newSigPid,
      updatedBy: UIDS.sysAdminA,
      updatedAt: past(700),
    }));
    await assertFails(dbFor(UIDS.sysAdminA).collection(col).doc("doc_a1").update({
      signatureUrl: newSigUrl,
      signaturePublicId: "al-shaie/../evil",
      updatedBy: UIDS.sysAdminA,
      updatedAt: past(700),
    }));
    await assertFails(dbFor(UIDS.techA1).collection(col).doc("doc_a1").update({
      signatureUrl: newSigUrl,
      signaturePublicId: newSigPid,
      updatedBy: UIDS.techA1,
      updatedAt: past(700),
    }));

    // 7. Hard delete remains denied even after archiving
    for (const uid of allDeleteDeniedUids) {
      await assertFails(dbFor(uid).collection(col).doc("doc_a1").delete());
    }
  }
});

test("Deletable master collections continue allowing hard delete for GM and system_admin only", async () => {
  for (const col of DELETABLE_MASTER_COLLECTIONS) {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      await ctx.firestore().collection(col).doc("doc_del_admin").set(makeMasterDoc(COMPANY_A, UIDS.sysAdminA));
    });
    for (const uid of [UIDS.wmA, UIDS.supA, UIDS.acctA, UIDS.techA1, UIDS.inactiveA, UIDS.sysAdminB, UIDS.techB]) {
      await assertFails(dbFor(uid).collection(col).doc("doc_a1").delete());
    }
    await assertSucceeds(dbFor(UIDS.gmA).collection(col).doc("doc_a1").delete());
    await assertSucceeds(dbFor(UIDS.sysAdminA).collection(col).doc("doc_del_admin").delete());
  }
});

// =============================================================================
// 5. Company Info (all 20 bilingual fields, no localLogoPath, no delete)
// =============================================================================
test("CompanyInfo enforces full bilingual schema, admin/GM writes, and blocks localLogoPath", async () => {
  for (const uid of [UIDS.sysAdminA, UIDS.gmA, UIDS.wmA, UIDS.acctA, UIDS.supA, UIDS.techA1]) {
    await assertSucceeds(dbFor(uid).collection("companyInfo").doc(COMPANY_A).get());
    await assertFails(dbFor(uid).collection("companyInfo").doc(COMPANY_B).get());
  }
  await assertSucceeds(dbFor(UIDS.sysAdminA).collection("companyInfo").doc(COMPANY_A).update({
    descriptionAr: "وصف محدث",
    mobileEn: "0559999999",
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(1000),
  }));
  await assertSucceeds(dbFor(UIDS.gmA).collection("companyInfo").doc(COMPANY_A).update({
    socialHandleEn: "@updated",
    updatedBy: UIDS.gmA,
    updatedAt: past(1000),
  }));
  for (const uid of [UIDS.wmA, UIDS.acctA, UIDS.supA, UIDS.techA1]) {
    await assertFails(dbFor(uid).collection("companyInfo").doc(COMPANY_A).update({
      phoneEn: "000",
      updatedBy: uid,
      updatedAt: past(1000),
    }));
  }
  await assertFails(dbFor(UIDS.sysAdminA).collection("companyInfo").doc("ci_bad").set({
    ...makeCompanyInfoDoc(COMPANY_A, UIDS.sysAdminA),
    localLogoPath: "/data/user/0/logo.png",
  }));
  await assertFails(dbFor(UIDS.sysAdminA).collection("companyInfo").doc(COMPANY_A).delete());
});

// =============================================================================
// 6. Vehicles
// =============================================================================
test("Vehicles enforce RBAC, company isolation, and duplicate-check queries", async () => {
  await assertSucceeds(dbFor(UIDS.techA1).collection("vehicles").where("companyId", "==", COMPANY_A).where("plateNumberNormalized", "==", "ABC 1234").limit(2).get());
  await assertSucceeds(dbFor(UIDS.techA1).collection("vehicles").where("companyId", "==", COMPANY_A).where("vinNormalized", "==", "WDB9634031L123456").limit(2).get());
  await assertFails(dbFor(UIDS.techA1).collection("vehicles").doc("veh_b1").get());

  for (const uid of [UIDS.sysAdminA, UIDS.gmA, UIDS.wmA, UIDS.supA]) {
    await assertSucceeds(dbFor(uid).collection("vehicles").doc(`veh_${uid}`).set(makeVehicleDoc(COMPANY_A, uid)));
  }
  for (const uid of [UIDS.acctA, UIDS.techA1]) {
    await assertFails(dbFor(uid).collection("vehicles").doc(`veh_bad_${uid}`).set(makeVehicleDoc(COMPANY_A, uid)));
    await assertFails(dbFor(uid).collection("vehicles").doc("veh_a1").update({ odometerReading: "999", updatedBy: uid, updatedAt: past(1000) }));
  }
  await assertFails(dbFor(UIDS.wmA).collection("vehicles").doc("veh_a1").delete());
  await assertFails(dbFor(UIDS.supA).collection("vehicles").doc("veh_a1").delete());
  await assertSucceeds(dbFor(UIDS.gmA).collection("vehicles").doc("veh_a1").delete());
});

// =============================================================================
// 7. Counters & Report Numbering (CRITICAL AUDIT PROBE)
// =============================================================================
test("Counters enforce monotonic +1 sequence and year rollover per company", async () => {
  const techDb = dbFor(UIDS.techA1);
  const acctDb = dbFor(UIDS.acctA);
  const counterRef = techDb.collection("counters").doc(COMPANY_A);

  await assertFails(acctDb.collection("counters").doc(COMPANY_A).get());
  await assertFails(techDb.collection("counters").get());
  await assertFails(techDb.collection("counters").doc(COMPANY_B).set({
    companyId: COMPANY_B, currentYear: 2026, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(1000),
  }));
  // Initial must be 1
  await assertFails(counterRef.set({
    companyId: COMPANY_A, currentYear: 2026, lastReportSequence: 5, updatedBy: UIDS.techA1, updatedAt: past(1000),
  }));
  await assertSucceeds(counterRef.set({
    companyId: COMPANY_A, currentYear: 2026, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(1000),
  }));
  // Skip / decrement / replay fail
  await assertFails(counterRef.update({ currentYear: 2026, lastReportSequence: 3, updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(counterRef.update({ currentYear: 2026, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(counterRef.update({ currentYear: 2025, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(500) }));
  // Valid +1 increment and year rollover to 1 succeed
  await assertSucceeds(counterRef.update({ currentYear: 2026, lastReportSequence: 2, updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertSucceeds(counterRef.update({ currentYear: 2027, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(400) }));
  // Year-jump attack to 2100 must fail
  await assertFails(counterRef.update({ currentYear: 2100, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(300) }));
  await assertFails(dbFor(UIDS.sysAdminA).collection("counters").doc(COMPANY_A).delete());
});

test("CRITICAL PROBE: Malicious client fabricated/duplicate/mismatched reportNumber & role create guards", async () => {
  const techDb = dbFor(UIDS.techA1);
  const year = new Date().getUTCFullYear();
  const fmt = (y, seq) => `ASC-${y}-${String(seq).padStart(6, "0")}`;
  const emptyArrays = {
    faultCodes: [],
    diagnosticProcedures: [],
    repairWorks: [],
    repairWorkItems: [],
    partsReplaced: [],
    technicians: [],
    photos: [],
  };
  const techCleanOverrides = {
    ...emptyArrays,
    workOrderNumber: "", quotationNumber: "",
    preparerId: "", preparedBy: "", preparedBySignatureUrl: "", preparedBySignaturePublicId: "",
    managerId: "", technicalSupervisor: "", supervisorSignatureUrl: "", supervisorSignaturePublicId: "",
    assignedTechnicianUids: [],
  };

  // 1) Standalone report create WITHOUT touching counter/reportNumbers MUST fail
  await assertFails(techDb.collection("inspectionReports").doc("rep_forged_num").set(
    makeReportDoc(COMPANY_A, UIDS.techA1, {
      reportNumber: fmt(year, 1),
      ...techCleanOverrides,
    })
  ));

  // 2) Counter increment + mismatched reportNumber MUST fail
  await assertFails(techDb.runTransaction(async (tx) => {
    const cRef = techDb.collection("counters").doc(COMPANY_A);
    const badNum = fmt(year, 999);
    const lRef = techDb.collection("reportNumbers").doc(`${COMPANY_A}_${badNum}`);
    const rRef = techDb.collection("inspectionReports").doc("rep_mismatch_num");
    tx.set(cRef, { companyId: COMPANY_A, currentYear: year, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(1000) });
    tx.set(lRef, { companyId: COMPANY_A, reportNumber: badNum, reportId: "rep_mismatch_num", year, sequence: 1, createdBy: UIDS.techA1, createdAt: past(1000) });
    tx.set(rRef, makeReportDoc(COMPANY_A, UIDS.techA1, {
      reportNumber: badNum,
      ...techCleanOverrides,
    }));
  }));

  // 3) Technician attempting to set protected manager approval signature on create MUST fail
  await assertFails(techDb.runTransaction(async (tx) => {
    const cRef = techDb.collection("counters").doc(COMPANY_A);
    const num = fmt(year, 1);
    const lRef = techDb.collection("reportNumbers").doc(`${COMPANY_A}_${num}`);
    const rRef = techDb.collection("inspectionReports").doc("rep_tech_spoof_sig");
    tx.set(cRef, { companyId: COMPANY_A, currentYear: year, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(1000) });
    tx.set(lRef, { companyId: COMPANY_A, reportNumber: num, reportId: "rep_tech_spoof_sig", year, sequence: 1, createdBy: UIDS.techA1, createdAt: past(1000) });
    tx.set(rRef, makeReportDoc(COMPANY_A, UIDS.techA1, { reportNumber: num, ...emptyArrays })); // has supervisorSignatureUrl & managerId
  }));

  // 4) Non-empty photos array on create (potential Base64 smuggling bypass) MUST fail
  await assertFails(techDb.runTransaction(async (tx) => {
    const cRef = techDb.collection("counters").doc(COMPANY_A);
    const num = fmt(year, 1);
    const lRef = techDb.collection("reportNumbers").doc(`${COMPANY_A}_${num}`);
    const rRef = techDb.collection("inspectionReports").doc("rep_nonempty_photos_create");
    tx.set(cRef, { companyId: COMPANY_A, currentYear: year, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(1000) });
    tx.set(lRef, { companyId: COMPANY_A, reportNumber: num, reportId: "rep_nonempty_photos_create", year, sequence: 1, createdBy: UIDS.techA1, createdAt: past(1000) });
    tx.set(rRef, makeReportDoc(COMPANY_A, UIDS.techA1, {
      ...techCleanOverrides,
      reportNumber: num,
      photos: [{ id: "p1", url: "data:image/jpeg;base64,/9j/4AAQ", publicId: "a/b", caption: "", category: "DAMAGED", addedAt: 1 }],
    }));
  }));

  // 5) Duplicate reportNumber even WITH valid counter increment MUST fail when lock exists
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const num1 = fmt(year, 1);
    await ctx.firestore().collection("counters").doc(COMPANY_A).set({
      companyId: COMPANY_A, currentYear: year, lastReportSequence: 1, updatedBy: UIDS.sysAdminA, updatedAt: past(5000),
    });
    await ctx.firestore().collection("reportNumbers").doc(`${COMPANY_A}_${num1}`).set({
      companyId: COMPANY_A, reportNumber: num1, reportId: "rep_a_own_tech1", year, sequence: 1, createdBy: UIDS.sysAdminA, createdAt: past(5000),
    });
  });
  const adminDb = dbFor(UIDS.sysAdminA);
  await assertFails(adminDb.runTransaction(async (tx) => {
    const num1 = fmt(year, 1);
    const cRef = adminDb.collection("counters").doc(COMPANY_A);
    const lRef = adminDb.collection("reportNumbers").doc(`${COMPANY_A}_${num1}`);
    const rRef = adminDb.collection("inspectionReports").doc("rep_dup_num");
    tx.update(cRef, { currentYear: year, lastReportSequence: 2, updatedBy: UIDS.sysAdminA, updatedAt: past(500) });
    tx.set(lRef, { companyId: COMPANY_A, reportNumber: num1, reportId: "rep_dup_num", year, sequence: 1, createdBy: UIDS.sysAdminA, createdAt: past(500) });
    tx.set(rRef, makeReportDoc(COMPANY_A, UIDS.sysAdminA, { reportNumber: num1, ...emptyArrays }));
  }));

  // 6) reportNumber is immutable on update even for system_admin
  await assertFails(adminDb.collection("inspectionReports").doc("rep_a_own_tech1").update({
    reportNumber: fmt(year, 77), updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
});

test("Atomic transaction: counter increment + reportNumbers lock + report creation succeed together", async () => {
  const year = new Date().getUTCFullYear();
  const fmt = (y, seq) => `ASC-${y}-${String(seq).padStart(6, "0")}`;
  const emptyArrays = {
    faultCodes: [],
    diagnosticProcedures: [],
    repairWorks: [],
    repairWorkItems: [],
    partsReplaced: [],
    technicians: [],
    photos: [],
  };
  const techDb = dbFor(UIDS.techA1);
  const counterRef = techDb.collection("counters").doc(COMPANY_A);
  const num1 = fmt(year, 1);
  const lockRef1 = techDb.collection("reportNumbers").doc(`${COMPANY_A}_${num1}`);
  const repRef1 = techDb.collection("inspectionReports").doc("rep_tx_1");

  await assertSucceeds(
    techDb.runTransaction(async (tx) => {
      const cSnap = await tx.get(counterRef);
      assert.equal(cSnap.exists, false);
      tx.set(counterRef, { companyId: COMPANY_A, currentYear: year, lastReportSequence: 1, updatedBy: UIDS.techA1, updatedAt: past(1000) });
      tx.set(lockRef1, { companyId: COMPANY_A, reportNumber: num1, reportId: "rep_tx_1", year, sequence: 1, createdBy: UIDS.techA1, createdAt: past(1000) });
      tx.set(repRef1, makeReportDoc(COMPANY_A, UIDS.techA1, {
        ...emptyArrays,
        reportNumber: num1,
        workOrderNumber: "", quotationNumber: "",
        preparerId: "", preparedBy: "", preparedBySignatureUrl: "", preparedBySignaturePublicId: "",
        managerId: "", technicalSupervisor: "", supervisorSignatureUrl: "", supervisorSignaturePublicId: "",
        assignedTechnicianUids: [UIDS.techA1],
      }));
    })
  );

  // Second atomic transaction by sysAdmin increments counter to 2 with full header scalars
  const adminDb = dbFor(UIDS.sysAdminA);
  const num2 = fmt(year, 2);
  await assertSucceeds(
    adminDb.runTransaction(async (tx) => {
      const cRef = adminDb.collection("counters").doc(COMPANY_A);
      const cSnap = await tx.get(cRef);
      const nextSeq = cSnap.data().lastReportSequence + 1;
      tx.update(cRef, { currentYear: year, lastReportSequence: nextSeq, updatedBy: UIDS.sysAdminA, updatedAt: past(500) });
      tx.set(adminDb.collection("reportNumbers").doc(`${COMPANY_A}_${num2}`), {
        companyId: COMPANY_A, reportNumber: num2, reportId: "rep_tx_2", year, sequence: nextSeq, createdBy: UIDS.sysAdminA, createdAt: past(500),
      });
      tx.set(adminDb.collection("inspectionReports").doc("rep_tx_2"), makeReportDoc(COMPANY_A, UIDS.sysAdminA, {
        ...emptyArrays,
        reportNumber: num2,
      }));
    })
  );

  // Lock documents are immutable & cannot be deleted or listed
  await assertFails(adminDb.collection("reportNumbers").get());
  await assertFails(adminDb.collection("reportNumbers").doc(`${COMPANY_A}_${num1}`).update({ reportId: "hack" }));
  await assertFails(adminDb.collection("reportNumbers").doc(`${COMPANY_A}_${num1}`).delete());
});

// =============================================================================
// 8. Inspection Reports: 6 Roles, Technician Scoping & Protected Fields
// =============================================================================
test("InspectionReports: ops readers vs technician dual-query scoping", async () => {
  for (const uid of [UIDS.sysAdminA, UIDS.gmA, UIDS.wmA, UIDS.supA, UIDS.acctA]) {
    await assertSucceeds(dbFor(uid).collection("inspectionReports").where("companyId", "==", COMPANY_A).get());
    await assertSucceeds(dbFor(uid).collection("inspectionReports").doc("rep_a_unrelated").get());
    await assertFails(dbFor(uid).collection("inspectionReports").doc("rep_b1").get());
    await assertFails(dbFor(uid).collection("inspectionReports").get());
  }

  const tech1 = dbFor(UIDS.techA1);
  await assertSucceeds(tech1.collection("inspectionReports").doc("rep_a_own_tech1").get());
  await assertSucceeds(tech1.collection("inspectionReports").doc("rep_a_assigned_tech1").get());
  await assertSucceeds(tech1.collection("inspectionReports").where("companyId", "==", COMPANY_A).where("createdBy", "==", UIDS.techA1).get());
  await assertSucceeds(tech1.collection("inspectionReports").where("companyId", "==", COMPANY_A).where("assignedTechnicianUids", "array-contains", UIDS.techA1).get());
  await assertFails(tech1.collection("inspectionReports").doc("rep_a_unrelated").get());
  await assertFails(tech1.collection("inspectionReports").where("companyId", "==", COMPANY_A).get());
});

test("InspectionReports: technician ownership, field restrictions, and status locks", async () => {
  const tech1 = dbFor(UIDS.techA1);

  // Can update technical work + photos + technicians + submit to pending_approval
  await assertSucceeds(tech1.collection("inspectionReports").doc("rep_a_assigned_tech1").update({
    confirmedRootCause: "Verified leak",
    faultResolvedStatus: "PARTIALLY",
    status: "pending_approval",
    updatedBy: UIDS.techA1,
    updatedAt: past(500),
  }));

  // Cannot edit own report once pending_approval / approved / closed
  await assertFails(tech1.collection("inspectionReports").doc("rep_a_pending").update({ confirmedRootCause: "Late edit", updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(tech1.collection("inspectionReports").doc("rep_a_approved").update({ confirmedRootCause: "Late edit", updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(tech1.collection("inspectionReports").doc("rep_a_closed").update({ confirmedRootCause: "Late edit", updatedBy: UIDS.techA1, updatedAt: past(500) }));

  // Cannot edit unrelated report
  await assertFails(tech1.collection("inspectionReports").doc("rep_a_unrelated").update({ confirmedRootCause: "Hijack", updatedBy: UIDS.techA1, updatedAt: past(500) }));

  // Cannot tamper protected fields or approve/close
  const blockedUpdates = [
    { createdBy: UIDS.supA },
    { companyId: COMPANY_B },
    { assignedTechnicianUids: [UIDS.techA1, UIDS.techA2] },
    { reportNumber: "ASC-2026-999999" },
    { preparerId: "evil_prep" },
    { managerId: "evil_mgr" },
    { supervisorSignatureUrl: "https://res.cloudinary.com/demo/image/upload/fake.png" },
    { workOrderNumber: "WO-EVIL" },
    { quotationNumber: "QT-EVIL" },
    { reportLanguage: "en" },
    { status: "approved" },
    { status: "closed" },
  ];
  for (const patch of blockedUpdates) {
    await assertFails(tech1.collection("inspectionReports").doc("rep_a_own_tech1").update({
      ...patch,
      updatedBy: UIDS.techA1,
      updatedAt: past(500),
    }));
  }

  // Delete denied for tech
  await assertFails(tech1.collection("inspectionReports").doc("rep_a_own_tech1").delete());
});

test("InspectionReports: supervisor, workshop_manager, accountant, GM, sysAdmin tiers", async () => {
  const sup = dbFor(UIDS.supA);
  await assertSucceeds(sup.collection("inspectionReports").doc("rep_a_own_tech1").update({
    assignedTechnicianUids: [UIDS.techA1, UIDS.techA2],
    updatedBy: UIDS.supA,
    updatedAt: past(600),
  }));
  await assertSucceeds(sup.collection("inspectionReports").doc("rep_a_own_tech1").update({
    status: "pending_approval",
    updatedBy: UIDS.supA,
    updatedAt: past(500),
  }));
  await assertFails(sup.collection("inspectionReports").doc("rep_a_pending").update({ status: "approved", updatedBy: UIDS.supA, updatedAt: past(500) }));
  await assertFails(sup.collection("inspectionReports").doc("rep_a_pending").update({ managerId: "m1", updatedBy: UIDS.supA, updatedAt: past(500) }));
  await assertFails(sup.collection("inspectionReports").doc("rep_a_approved").update({ confirmedRootCause: "Edit approved", updatedBy: UIDS.supA, updatedAt: past(500) }));
  await assertFails(sup.collection("inspectionReports").doc("rep_a_own_tech1").delete());

  const wm = dbFor(UIDS.wmA);
  await assertSucceeds(wm.collection("inspectionReports").doc("rep_a_pending").update({ status: "approved", updatedBy: UIDS.wmA, updatedAt: past(500) }));
  await assertFails(wm.collection("inspectionReports").doc("rep_a_closed").update({ status: "open", updatedBy: UIDS.wmA, updatedAt: past(500) }));
  await assertFails(wm.collection("inspectionReports").doc("rep_a_own_tech1").delete());

  const acct = dbFor(UIDS.acctA);
  await assertFails(acct.collection("inspectionReports").doc("rep_acct").set(makeReportDoc(COMPANY_A, UIDS.acctA)));
  await assertFails(acct.collection("inspectionReports").doc("rep_a_own_tech1").update({ confirmedRootCause: "No", updatedBy: UIDS.acctA, updatedAt: past(500) }));
  await assertFails(acct.collection("inspectionReports").doc("rep_a_own_tech1").delete());

  // GM can reopen closed report and delete
  const gm = dbFor(UIDS.gmA);
  await assertSucceeds(gm.collection("inspectionReports").doc("rep_a_closed").update({ status: "open", updatedBy: UIDS.gmA, updatedAt: past(500) }));
  await assertSucceeds(gm.collection("inspectionReports").doc("rep_a_unrelated").delete());
});

test("InspectionReports: enum PARTIAL rejected, PARTIALLY accepted, media/schema guards", async () => {
  const admin = dbFor(UIDS.sysAdminA);
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({ faultResolvedStatus: "PARTIAL", updatedBy: UIDS.sysAdminA, updatedAt: past(500) }));
  await assertSucceeds(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({ faultResolvedStatus: "PARTIALLY", updatedBy: UIDS.sysAdminA, updatedAt: past(500) }));

  // Photo negative tests
  const badPhotoCases = [
    [{ id: "p1", url: "data:image/jpeg;base64,/9j/4AAQ", publicId: "a/b", caption: "", category: "DAMAGED", addedAt: 1 }],
    [{ id: "p1", url: "file:///data/user/0/photo.jpg", publicId: "a/b", caption: "", category: "DAMAGED", addedAt: 1 }],
    [{ id: "p1", url: "http://insecure.example.com/a.jpg", publicId: "a/b", caption: "", category: "DAMAGED", addedAt: 1 }],
    [{ id: "p1", url: "https://res.cloudinary.com/demo/a.jpg", publicId: "../secret", caption: "", category: "DAMAGED", addedAt: 1 }],
    [{ id: "p1", url: "https://res.cloudinary.com/demo/a.jpg", publicId: "/leading", caption: "", category: "DAMAGED", addedAt: 1 }],
    [{ id: "p1", url: "https://res.cloudinary.com/demo/a.jpg", publicId: "trailing/", caption: "", category: "DAMAGED", addedAt: 1 }],
    [{ id: "p1", url: "https://res.cloudinary.com/demo/a.jpg", publicId: "a/b", caption: "", category: "INVALID", addedAt: 1 }],
    [{ id: "p1", url: "https://res.cloudinary.com/demo/a.jpg", publicId: "a/b", caption: "", category: "DAMAGED", addedAt: -1 }],
    [{ id: "p1", url: "https://res.cloudinary.com/demo/a.jpg", publicId: "a/b", caption: "", category: "DAMAGED", addedAt: 1, extraGhost: true }],
  ];
  for (const photos of badPhotoCases) {
    await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({ photos, updatedBy: UIDS.sysAdminA, updatedAt: past(500) }));
  }

  // Overflow each bounded array by +1
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({
    faultCodes: Array.from({ length: 7 }, (_, i) => ({ id: `f${i}`, code: "C", description: "D" })),
    updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({
    diagnosticProcedures: Array.from({ length: 7 }, (_, i) => ({ id: `d${i}`, step: "S", result: "R" })),
    updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({
    repairWorkItems: Array.from({ length: 9 }, (_, i) => ({ id: `r${i}`, description: "W", completed: true })),
    updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({
    partsReplaced: Array.from({ length: 9 }, (_, i) => ({ id: `p${i}`, name: "N", partNumber: "P", quantity: "1" })),
    updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({
    technicians: Array.from({ length: 5 }, (_, i) => ({ id: `t${i}`, masterTechnicianId: "", nameAr: "ا", nameEn: "A", jobTitleAr: "و", jobTitleEn: "J", signatureUrl: "", signaturePublicId: "" })),
    updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({
    photos: Array.from({ length: 7 }, (_, i) => ({ id: `p${i}`, url: "https://res.cloudinary.com/demo/a.jpg", publicId: `a/p${i}`, caption: "", category: "GENERAL", addedAt: 1 })),
    updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
  await assertFails(admin.collection("inspectionReports").doc("rep_a_own_tech1").update({
    assignedTechnicianUids: Array.from({ length: 7 }, (_, i) => `u_${i}`),
    updatedBy: UIDS.sysAdminA, updatedAt: past(500),
  }));
});

// =============================================================================
// 9. CRITICAL: Maximum-Size Nested Report Payload (Expression & Size Limits)
// =============================================================================
test("CRITICAL: Max-size nested report payload size & Firestore expression limit check", async () => {
  const year = new Date().getUTCFullYear();
  const num1 = `ASC-${year}-000001`;
  const admin = dbFor(UIDS.sysAdminA);
  const maxDoc = { ...makeMaxSizeReportDoc(COMPANY_A, UIDS.sysAdminA), reportNumber: num1 };
  const approxBytes = Buffer.byteLength(JSON.stringify(maxDoc), "utf8");
  console.log(`[MAX PAYLOAD] Approx UTF-8 JSON bytes: ${approxBytes} / 1048576 (${((approxBytes / 1048576) * 100).toFixed(1)}%)`);
  assert.ok(approxBytes < 1048576, `Document exceeds 1 MiB limit: ${approxBytes} bytes`);

  const counterRef = admin.collection("counters").doc(COMPANY_A);
  const lockRef = admin.collection("reportNumbers").doc(`${COMPANY_A}_${num1}`);
  const repRef = admin.collection("inspectionReports").doc("rep_max_payload");
  const headerOnlyDoc = {
    ...maxDoc,
    faultCodes: [],
    diagnosticProcedures: [],
    repairWorks: [],
    repairWorkItems: [],
    partsReplaced: [],
    technicians: [],
    photos: [],
  };

  // 1) Atomic 3-doc create with max-length scalar fields & empty repeating arrays MUST succeed
  await assertSucceeds(
    admin.runTransaction(async (tx) => {
      tx.set(counterRef, {
        companyId: COMPANY_A,
        currentYear: year,
        lastReportSequence: 1,
        updatedBy: UIDS.sysAdminA,
        updatedAt: past(1000),
      });
      tx.set(lockRef, {
        companyId: COMPANY_A,
        reportNumber: num1,
        reportId: "rep_max_payload",
        year,
        sequence: 1,
        createdBy: UIDS.sysAdminA,
        createdAt: past(1000),
      });
      tx.set(repRef, headerOnlyDoc);
    })
  );

  // 2) Populating EVERY section array to its exact maximum cap via per-section updates MUST succeed
  await assertSucceeds(repRef.update({
    faultCodes: maxDoc.faultCodes,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(950),
  }));
  await assertSucceeds(repRef.update({
    diagnosticProcedures: maxDoc.diagnosticProcedures,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(900),
  }));
  await assertSucceeds(repRef.update({
    repairWorks: maxDoc.repairWorks,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(800),
  }));
  await assertSucceeds(repRef.update({
    repairWorkItems: maxDoc.repairWorkItems,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(700),
  }));
  await assertSucceeds(repRef.update({
    partsReplaced: maxDoc.partsReplaced,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(600),
  }));
  await assertSucceeds(repRef.update({
    technicians: maxDoc.technicians,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(500),
  }));
  await assertSucceeds(repRef.update({
    photos: maxDoc.photos,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(400),
  }));
  await assertSucceeds(repRef.update({
    assignedTechnicianUids: maxDoc.assignedTechnicianUids,
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(300),
  }));

  // 3) Single unsplit update mutating ALL 8 arrays at once MUST be rejected (no unvalidated bulk bypass)
  await assertFails(repRef.update({
    faultCodes: maxDoc.faultCodes.map((x, i) => i === 0 ? { ...x, code: "P9999" } : x),
    diagnosticProcedures: maxDoc.diagnosticProcedures.map((x, i) => i === 0 ? { ...x, step: "changed" } : x),
    repairWorks: maxDoc.repairWorks.map((x, i) => i === 0 ? "changed" : x),
    repairWorkItems: maxDoc.repairWorkItems.map((x, i) => i === 0 ? { ...x, description: "changed" } : x),
    partsReplaced: maxDoc.partsReplaced.map((x, i) => i === 0 ? { ...x, name: "changed" } : x),
    technicians: maxDoc.technicians.map((x, i) => i === 0 ? { ...x, nameEn: "changed" } : x),
    photos: maxDoc.photos.map((x, i) => i === 0 ? { ...x, caption: "changed" } : x),
    assignedTechnicianUids: ["uid_changed_0"],
    updatedBy: UIDS.sysAdminA,
    updatedAt: past(200),
  }));
});

// =============================================================================
// 10. Maintenance Cards (1-to-1 keyed by reportId)
// =============================================================================
test("MaintenanceCards enforce unique reportId key, parent company gate, and 4-tier RBAC", async () => {
  const sup = dbFor(UIDS.supA);

  // Valid create for existing same-company report without card
  await assertSucceeds(sup.collection("maintenanceCards").doc("rep_a_own_tech1").set(makeMaintenanceCardDoc(COMPANY_A, "rep_a_own_tech1", UIDS.supA)));

  // Mismatched docId != reportId fails
  await assertFails(sup.collection("maintenanceCards").doc("wrong_doc_id").set(makeMaintenanceCardDoc(COMPANY_A, "rep_a_own_tech1", UIDS.supA)));
  // Non-existent parent report fails
  await assertFails(sup.collection("maintenanceCards").doc("nonexistent_rep").set(makeMaintenanceCardDoc(COMPANY_A, "nonexistent_rep", UIDS.supA)));
  // Cross-company parent report fails
  await assertFails(sup.collection("maintenanceCards").doc("rep_b1").set(makeMaintenanceCardDoc(COMPANY_A, "rep_b1", UIDS.supA)));
  // Unrelated legacy standalone scheduling fields rejected
  await assertFails(sup.collection("maintenanceCards").doc("rep_a_pending").set({ ...makeMaintenanceCardDoc(COMPANY_A, "rep_a_pending", UIDS.supA), cardNumber: "MC-1" }));
  await assertFails(sup.collection("maintenanceCards").doc("rep_a_pending").set({ ...makeMaintenanceCardDoc(COMPANY_A, "rep_a_pending", UIDS.supA), nextServiceDate: "2027-01-01" }));

  // Technician cannot create or delete, can only read/update own or assigned non-locked
  const tech1 = dbFor(UIDS.techA1);
  await assertFails(tech1.collection("maintenanceCards").doc("rep_a_pending").set(makeMaintenanceCardDoc(COMPANY_A, "rep_a_pending", UIDS.techA1)));
  await assertSucceeds(tech1.collection("maintenanceCards").doc("rep_a_assigned_tech1").get());
  await assertFails(tech1.collection("maintenanceCards").doc("rep_a_unrelated").get());
  await assertSucceeds(tech1.collection("maintenanceCards").where("companyId", "==", COMPANY_A).where("assignedTechnicianUids", "array-contains", UIDS.techA1).get());
  await assertSucceeds(tech1.collection("maintenanceCards").doc("rep_a_assigned_tech1").update({ driverName: "Driver Updated", updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(tech1.collection("maintenanceCards").doc("rep_a_assigned_tech1").update({ reportId: "rep_a_unrelated", updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(tech1.collection("maintenanceCards").doc("rep_a_assigned_tech1").update({ status: "approved", updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(tech1.collection("maintenanceCards").doc("rep_a_closed").update({ driverName: "Nope", updatedBy: UIDS.techA1, updatedAt: past(500) }));
  await assertFails(tech1.collection("maintenanceCards").doc("rep_a_assigned_tech1").delete());

  // Accountant read-only
  await assertSucceeds(dbFor(UIDS.acctA).collection("maintenanceCards").doc("rep_a_assigned_tech1").get());
  await assertFails(dbFor(UIDS.acctA).collection("maintenanceCards").doc("rep_a_assigned_tech1").update({ driverName: "No", updatedBy: UIDS.acctA, updatedAt: past(500) }));

  // Delete allowed only for admin/GM
  await assertFails(dbFor(UIDS.wmA).collection("maintenanceCards").doc("rep_a_assigned_tech1").delete());
  await assertSucceeds(dbFor(UIDS.gmA).collection("maintenanceCards").doc("rep_a_assigned_tech1").delete());
});

// =============================================================================
// 11. Financial Docs (Quotations & Invoices)
// =============================================================================
test("Quotations and Invoices deny tech/supervisor, restrict writes to accountant/admin/GM", async () => {
  for (const col of ["quotations", "invoices"]) {
    const docDraft = col === "quotations" ? "qt_a_draft" : "inv_a_draft";
    const docTerminal = col === "quotations" ? "qt_a_paid" : "inv_a_locked";
    const docB = col === "quotations" ? "qt_b1" : "inv_b1";

    for (const uid of [UIDS.supA, UIDS.techA1]) {
      await assertFails(dbFor(uid).collection(col).doc(docDraft).get());
      await assertFails(dbFor(uid).collection(col).where("companyId", "==", COMPANY_A).get());
      await assertFails(dbFor(uid).collection(col).doc("new_bad").set(makeFinancialDoc(COMPANY_A, uid)));
    }

    // Workshop manager read-only
    await assertSucceeds(dbFor(UIDS.wmA).collection(col).doc(docDraft).get());
    await assertFails(dbFor(UIDS.wmA).collection(col).doc("wm_bad").set(makeFinancialDoc(COMPANY_A, UIDS.wmA)));
    await assertFails(dbFor(UIDS.wmA).collection(col).doc(docDraft).update({ totalAmount: 1, updatedBy: UIDS.wmA, updatedAt: past(500) }));

    // Accountant can create/update non-terminal, blocked on terminal and cross-company
    const acct = dbFor(UIDS.acctA);
    await assertSucceeds(acct.collection(col).doc("acct_new").set(makeFinancialDoc(COMPANY_A, UIDS.acctA)));
    await assertSucceeds(acct.collection(col).doc(docDraft).update({ totalAmount: 2000, updatedBy: UIDS.acctA, updatedAt: past(500) }));
    await assertFails(acct.collection(col).doc(docTerminal).update({ totalAmount: 1, updatedBy: UIDS.acctA, updatedAt: past(500) }));
    await assertFails(acct.collection(col).doc(docB).get());
    await assertFails(acct.collection(col).doc(docDraft).delete());

    // Only system_admin can delete (not even GM)
    await assertFails(dbFor(UIDS.gmA).collection(col).doc(docDraft).delete());
    await assertSucceeds(dbFor(UIDS.sysAdminA).collection(col).doc(docDraft).delete());
  }
});

// =============================================================================
// 12. Audit Logs Immutability
// =============================================================================
test("AuditLogs are append-only: read admin/GM only, update/delete denied for all", async () => {
  await assertSucceeds(dbFor(UIDS.techA1).collection("auditLogs").doc("log_new").set({
    companyId: COMPANY_A,
    actorUid: UIDS.techA1,
    action: "CREATE_REPORT",
    targetCollection: "inspectionReports",
    targetId: "rep_a_own_tech1",
    summary: "Created report",
    createdAt: past(1000),
  }));
  // Actor spoofing & cross-company denied
  await assertFails(dbFor(UIDS.techA1).collection("auditLogs").doc("log_spoof").set({
    companyId: COMPANY_A,
    actorUid: UIDS.sysAdminA,
    action: "FAKE",
    targetCollection: "users",
    targetId: UIDS.techA1,
    createdAt: past(1000),
  }));
  await assertFails(dbFor(UIDS.techA1).collection("auditLogs").doc("log_xco").set({
    companyId: COMPANY_B,
    actorUid: UIDS.techA1,
    action: "CROSS",
    targetCollection: "users",
    targetId: UIDS.techB,
    createdAt: past(1000),
  }));

  // Only system_admin & GM can read
  await assertSucceeds(dbFor(UIDS.sysAdminA).collection("auditLogs").where("companyId", "==", COMPANY_A).get());
  await assertSucceeds(dbFor(UIDS.gmA).collection("auditLogs").doc("log_a1").get());
  await assertFails(dbFor(UIDS.sysAdminA).collection("auditLogs").doc("log_b1").get());
  for (const uid of [UIDS.wmA, UIDS.acctA, UIDS.supA, UIDS.techA1]) {
    await assertFails(dbFor(uid).collection("auditLogs").doc("log_a1").get());
    await assertFails(dbFor(uid).collection("auditLogs").where("companyId", "==", COMPANY_A).get());
  }

  // Update & delete denied for EVERY role including system_admin
  for (const uid of [UIDS.sysAdminA, UIDS.gmA, UIDS.wmA, UIDS.acctA, UIDS.supA, UIDS.techA1]) {
    await assertFails(dbFor(uid).collection("auditLogs").doc("log_a1").update({ summary: "tampered" }));
    await assertFails(dbFor(uid).collection("auditLogs").doc("log_a1").delete());
  }
});

// =============================================================================
// 13. Legacy Dry-Run 7-Collection Read Matrix & Isolation
// =============================================================================
test("Dry-Run 7 collections allow company-scoped reads for system_admin/GM and deny inactive, cross-company, and unauthorized callers", async () => {
  const dryRunCols = [
    "vehicleTypes",
    "manufacturers",
    "customers",
    "technicians",
    "reportPreparers",
    "workshopManagers",
    "vehicles",
  ];

  // system_admin and general_manager can list/get own company across all 7 collections
  // including vehicles ordered by updatedAt DESCENDING (matches CloudFirestoreRepository).
  for (const uid of [UIDS.sysAdminA, UIDS.gmA]) {
    const db = dbFor(uid);
    for (const col of dryRunCols) {
      await assertSucceeds(db.collection(col).where("companyId", "==", COMPANY_A).get());
      await assertFails(db.collection(col).get()); // unfiltered list denied
      await assertFails(db.collection(col).where("companyId", "==", COMPANY_B).get()); // cross-company denied
      const docB = col === "vehicles" ? "veh_b1" : "doc_b1";
      await assertFails(db.collection(col).doc(docB).get()); // cross-company get denied
    }
    await assertSucceeds(
      db.collection("vehicles")
        .where("companyId", "==", COMPANY_A)
        .orderBy("updatedAt", "desc")
        .get()
    );
  }

  // Inactive, pending (no companyId), active-without-companyId, invalid-role, profile-less, and unauthenticated denied on all 7
  const deniedUids = [
    UIDS.inactiveA,
    UIDS.pending,
    UIDS.pendingActiveNoCo,
    UIDS.invalidRole,
    "uid_no_profile_dryrun",
  ];
  for (const col of dryRunCols) {
    const docA = col === "vehicles" ? "veh_a1" : "doc_a1";
    for (const uid of deniedUids) {
      const db = dbFor(uid);
      await assertFails(db.collection(col).where("companyId", "==", COMPANY_A).get());
      await assertFails(db.collection(col).doc(docA).get());
    }
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(anonDb.collection(col).where("companyId", "==", COMPANY_A).get());
    await assertFails(anonDb.collection(col).doc(docA).get());
  }

  // Cross-company active system_admin cannot read Company A on any of the 7 collections
  const adminBDb = dbFor(UIDS.sysAdminB);
  for (const col of dryRunCols) {
    const docA = col === "vehicles" ? "veh_a1" : "doc_a1";
    await assertFails(adminBDb.collection(col).where("companyId", "==", COMPANY_A).get());
    await assertFails(adminBDb.collection(col).doc(docA).get());
  }
});

