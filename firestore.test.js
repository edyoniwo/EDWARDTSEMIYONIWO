const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_123";
const BOB_UID = "bob_faculty_456";
const VALID_SHA256 = "a".repeat(64);

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/students`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/invoices`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Attacker",
      email: "a@b.com",
      institutionName: "Campus",
      role: "ADMIN",
      securityPosture: "ENFORCED",
      flagSecureEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile isolation, update bounds, and anti-spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Dr. Alice",
      email: "alice@campus.edu",
      institutionName: "Pacific Tech Academy",
      role: "ADMIN",
      securityPosture: "ENFORCED",
      flagSecureEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      institutionName: "Pacific Tech University",
      flagSecureEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot list /users collection or read another user's profile
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      email: "spoofed@evil.com",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Student & Course create, list, partial update, and bounds enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/students/stu_01`).set({
      userId: ALICE_UID,
      studentCode: "STU-2026-001",
      fullName: "Elena Vance",
      department: "Computer Science",
      programLevel: "UNDERGRAD",
      gpa: 3.92,
      attendanceRate: 96,
      enrollmentStatus: "HONORS",
      advisorName: "Prof. K. Nair",
      devicePlatform: "CROSS_PLATFORM",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/students`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/students`).get());

  // Reject ghost `id` key on create & future timestamps
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/students/stu_02`).set({
      id: "stu_02",
      userId: ALICE_UID,
      studentCode: "STU-2026-002",
      fullName: "Bad Payload",
      department: "Math",
      programLevel: "UNDERGRAD",
      gpa: 3.5,
      attendanceRate: 90,
      enrollmentStatus: "ACTIVE",
      advisorName: "Dr. Lin",
      devicePlatform: "IOS",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/students/stu_03`).set({
      userId: ALICE_UID,
      studentCode: "STU-2026-003",
      fullName: "Future Time",
      department: "Math",
      programLevel: "UNDERGRAD",
      gpa: 3.5,
      attendanceRate: 90,
      enrollmentStatus: "ACTIVE",
      advisorName: "Dr. Lin",
      devicePlatform: "ANDROID",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Course bounds check: attendanceToday <= enrolledCount <= capacity
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/courses/crs_01`).set({
      userId: ALICE_UID,
      courseCode: "CS-401",
      title: "Distributed Systems Security",
      instructor: "Prof. Alan Sato",
      scheduleSlot: "Mon/Wed 10:00",
      room: "ENG-302",
      enrolledCount: 42,
      capacity: 50,
      attendanceToday: 40,
      status: "IN_SESSION",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/courses/crs_01`).update({
      attendanceToday: 49, // exceeds enrolledCount=42
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Tuition Invoice payment lifecycle & terminal PAID state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/invoices/inv_01`).set({
      userId: ALICE_UID,
      invoiceNumber: "INV-2026-1001",
      studentId: "stu_01",
      studentName: "Elena Vance",
      category: "TUITION",
      amountCents: 450000,
      paidCents: 0,
      currency: "USD",
      paymentChannel: "PORTAL_CHECKOUT",
      receiptSignature: VALID_SHA256,
      status: "PENDING",
      dueDateLabel: "2026-10-15",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial payment succeeds
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/invoices/inv_01`).update({
      paidCents: 200000,
      paymentChannel: "CARD_TOKEN",
      receiptSignature: "b".repeat(64),
      status: "PARTIAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Overpayment (> amountCents) fails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/invoices/inv_01`).update({
      paidCents: 500000,
      status: "PAID",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Full settlement succeeds
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/invoices/inv_01`).update({
      paidCents: 450000,
      paymentChannel: "ACH_EXTERNAL",
      receiptSignature: "c".repeat(64),
      status: "PAID",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: PAID invoice cannot be modified or deleted
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/invoices/inv_01`).update({
      paidCents: 0,
      status: "PENDING",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/invoices/inv_01`).delete());
});

test("API Clients terminal REVOKED lock & immutable Security Events", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/api_clients/api_01`).set({
      userId: ALICE_UID,
      name: "iOS SwiftUI Portal",
      platform: "IOS_SWIFT",
      keyPrefix: "cc_live_91f4",
      keySha256: VALID_SHA256,
      scopesCsv: "students:read,courses:read,invoices:read",
      rateLimitRpm: 600,
      status: "ACTIVE",
      lastUsedLabel: "Just now",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/api_clients/api_01`).update({
      status: "REVOKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Revoked key cannot be reactivated
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/api_clients/api_01`).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Security audit log is append-only
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/security_events/evt_01`).set({
      userId: ALICE_UID,
      eventType: "TAMPER_BLOCKED",
      severity: "CRITICAL",
      sourcePlatform: "API_GATEWAY",
      summary: "Blocked SQL injection probe on /v1/students",
      payloadDigest: VALID_SHA256,
      blocked: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/security_events/evt_01`).update({
      blocked: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/security_events/evt_01`).delete());
});
