const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write any user workspace", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("groups").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("groups").doc("g1").set({
      userId: ALICE_UID,
      name: "Unauthorized Group",
      platform: "TELEGRAM",
      groupUrl: "https://t.me/testgroup",
      category: "General",
      connectionStatus: "LINK_ADDED",
      publishingCapability: "Requires Telegram Bot",
      botVerified: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create profile with EDITOR/FREE only; self-elevation fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Owner",
      email: "alice@example.com",
      role: "EDITOR",
      plan: "FREE",
      timezone: "UTC",
      queuePaused: false,
      twoFactorEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-assigning SUPER_ADMIN must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Attacker",
      email: "bob@example.com",
      role: "SUPER_ADMIN",
      plan: "ENTERPRISE",
      timezone: "UTC",
      queuePaused: false,
      twoFactorEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot escalate own role/plan on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      queuePaused: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner CRUD works for groups, posts, jobs; rejects forged Facebook API_VERIFIED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid Telegram group create (no `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("groups").doc("grp_1").set({
      userId: ALICE_UID,
      name: "Product Launch Telegram",
      platform: "TELEGRAM",
      groupUrl: "https://t.me/productlaunch",
      category: "Marketing",
      connectionStatus: "CONNECTION_REQUIRED",
      publishingCapability: "Official Telegram Bot API supported after setup",
      botVerified: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra `id` field matching @DocumentId trap
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("groups").doc("grp_2").set({
      id: "grp_2",
      userId: ALICE_UID,
      name: "Bad Group",
      platform: "FACEBOOK",
      groupUrl: "https://facebook.com/groups/123",
      category: "Community",
      connectionStatus: "API_UNSUPPORTED",
      publishingCapability: "Manual publishing only",
      botVerified: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Facebook manual job succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("publishing_jobs").doc("job_fb").set({
      userId: ALICE_UID,
      postId: "post_1",
      postContentPreview: "Hello community!",
      mediaType: "NONE",
      platform: "FACEBOOK",
      groupId: "grp_fb",
      groupName: "FB Creators",
      groupUrl: "https://facebook.com/groups/creators",
      queuePosition: 1,
      scheduledAtMillis: Date.now() + 3600000,
      timezone: "UTC",
      recurrence: "ONCE",
      status: "MANUAL_ACTION_REQUIRED",
      publishingSource: "NONE",
      retryCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Forged API_VERIFIED on Facebook MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("publishing_jobs").doc("job_fb_forge").set({
      userId: ALICE_UID,
      postId: "post_1",
      postContentPreview: "Forged post",
      mediaType: "NONE",
      platform: "FACEBOOK",
      groupId: "grp_fb",
      groupName: "FB Creators",
      groupUrl: "https://facebook.com/groups/creators",
      queuePosition: 1,
      scheduledAtMillis: Date.now() + 3600000,
      timezone: "UTC",
      recurrence: "ONCE",
      status: "PUBLISHED_API",
      publishingSource: "API_VERIFIED",
      retryCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation and append-only audit logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      actorEmail: "alice@example.com",
      action: "GROUP_CREATED",
      resourceType: "GROUP",
      resourceId: "grp_1",
      details: "Added Telegram group",
      createdAt: now,
    })
  );

  // Append-only: owner cannot modify or delete audit log
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").update({
      action: "TAMPERED",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").delete()
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("groups").get()
  );
});
