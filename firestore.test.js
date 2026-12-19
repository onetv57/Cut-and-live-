const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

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

test("Unauthenticated user cannot read or write user profiles or cloudProjects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      accountTier: "CREATOR",
      projectCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cloudProjects").get());
});

test("Authenticated owner can create and partially update UserProfile but cannot escalate accountTier or mutate createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ahmad Studio",
      email: "ahmad@example.com",
      accountTier: "CREATOR",
      projectCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      projectCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Privilege escalation attempt (accountTier -> PRO) must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountTier: "PRO",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // CreatedAt tampering must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      accountTier: "CREATOR",
      projectCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access to profiles and cloudProjects is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Streamer",
      accountTier: "CREATOR",
      projectCount: 1,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("cloudProjects").doc("proj_1").set({
      userId: BOB_UID,
      localProjectId: 1,
      title: "Bob Reel",
      aspectRatioId: "9:16",
      filterPresetId: "prism_neon",
      clipCount: 2,
      totalDurationMs: 10000,
      linkedPrismScene: "PRISM Main Live",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("cloudProjects").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("cloudProjects").doc("proj_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create, list, update, and reject @DocumentId injection in cloudProjects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list must succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cloudProjects").get());

  // Valid Kotlin-aligned create payload (no 'id' field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloudProjects").doc("proj_10").set({
      userId: ALICE_UID,
      localProjectId: 10,
      title: "PRISM Montage",
      aspectRatioId: "16:9",
      filterPresetId: "cinema",
      clipCount: 3,
      totalDurationMs: 15000,
      linkedPrismScene: "InShot Reel Showcase",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloudProjects").doc("proj_10").update({
      title: "PRISM Montage Final",
      clipCount: 4,
      totalDurationMs: 20000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost 'id' field (@DocumentId parity)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloudProjects").doc("proj_11").set({
      id: "proj_11",
      userId: ALICE_UID,
      localProjectId: 11,
      title: "Bad Id",
      aspectRatioId: "16:9",
      filterPresetId: "original",
      clipCount: 1,
      totalDurationMs: 5000,
      linkedPrismScene: "PRISM Main Live",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid aspectRatioId enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloudProjects").doc("proj_12").set({
      userId: ALICE_UID,
      localProjectId: 12,
      title: "Bad Ratio",
      aspectRatioId: "21:9",
      filterPresetId: "original",
      clipCount: 1,
      totalDurationMs: 5000,
      linkedPrismScene: "PRISM Main Live",
      createdAt: created,
      updatedAt: created,
    })
  );
});
