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

test("Unauthenticated user: cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("campaigns").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Rogue task",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile: owner can create and update without mutating createdAt or userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Nadia",
      email: "nadia@example.com",
      roleTitle: "Brand Strategist",
      remindersEnabled: true,
      reminderHoursBefore: 24,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Nadia Putri",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Campaigns: owner CRUD succeeds and shadow fields or cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1").set({
      userId: ALICE_UID,
      name: "Autumn Product Launch",
      description: "Multi-channel launch",
      objectives: "Drive brand awareness",
      platforms: ["Instagram", "TikTok"],
      startDate: "2026-04-01",
      endDate: "2026-04-30",
      budget: "$2,500",
      kpiReachTarget: 50000,
      kpiEngagementTarget: 8000,
      kpiGrowthTarget: 15,
      status: "ACTIVE",
      needsKol: true,
      assignedKolIds: ["kol_1"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' leak
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_2").set({
      id: "camp_2",
      userId: ALICE_UID,
      name: "Ghost Field Test",
      objectives: "Awareness",
      platforms: ["Instagram"],
      startDate: "2026-04-01",
      endDate: "2026-04-30",
      kpiReachTarget: 1000,
      kpiEngagementTarget: 200,
      kpiGrowthTarget: 5,
      status: "PLANNING",
      needsKol: false,
      assignedKolIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_3").set({
      userId: ALICE_UID,
      name: "Future Timestamp",
      objectives: "Awareness",
      platforms: ["Instagram"],
      startDate: "2026-04-01",
      endDate: "2026-04-30",
      kpiReachTarget: 1000,
      kpiEngagementTarget: 200,
      kpiGrowthTarget: 5,
      status: "PLANNING",
      needsKol: false,
      assignedKolIds: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("campaigns").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1").delete());
});

test("AudienceSegments, KOLs, Contents, and Tasks: owner operations succeed and Bob is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("audienceSegments").doc("seg_1").set({
      userId: ALICE_UID,
      name: "Urban Creatives",
      ageRange: "22-34",
      location: "Jakarta & Singapore",
      interests: "Design, Lifestyle, Coffee",
      socialBehavior: "Active on Reels and TikTok evenings",
      personaSummary: "Young professionals seeking curated lifestyle inspiration.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kols").doc("kol_1").set({
      userId: ALICE_UID,
      name: "Rina Kusuma",
      handle: "@rinakusuma",
      platform: "Instagram",
      category: "Lifestyle",
      followersCount: 185000,
      engagementRate: 4.8,
      collaborationStatus: "IN_PROGRESS",
      assignedCampaignIds: ["camp_1"],
      sourceLabel: "MANUAL",
      estimatedReach: 32000,
      estimatedEngagement: 2400,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contents").doc("cnt_1").set({
      userId: ALICE_UID,
      campaignId: "camp_1",
      campaignTitle: "Autumn Product Launch",
      title: "New Campaign Launch",
      description: "Hero carousel post",
      platform: "Instagram",
      format: "Instagram Post",
      publishDate: "2026-04-16",
      publishTime: "10:00",
      status: "SCHEDULED",
      reach: 0,
      impressions: 0,
      likes: 0,
      comments: 0,
      shares: 0,
      saves: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Review KOL proposal",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("kols").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contents").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());
});
