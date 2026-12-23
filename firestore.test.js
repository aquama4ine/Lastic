const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    nickname: "SamBlaze",
    adultConfirmed: true,
    problemDuration: "1 to 2 years",
    urgeTriggers: ["Late night", "Bored"],
    goalsWanted: ["Focus", "Confidence"],
    goalDays: 30,
    streakDays: 0,
    bestStreakDays: 0,
    lastCleanDate: "2026-12-13",
    xp: 0,
    level: 1,
    dailyXpEarned: 0,
    dailyXpDate: "2026-12-13",
    weeklyXp: 0,
    urgesBeaten: 0,
    slipsCount: 0,
    stoppedEarlyCount: 0,
    honestCheckInCount: 0,
    workoutsCompleted: 0,
    timeWonMinutes: 0,
    nightOwlUnlocked: false,
    weeklyChestClaimedWeek: "",
    weeklyCleanDaysMask: 0,
    weeklyCleanWeekId: "2026-W50",
    dailyQuestDate: "2026-12-13",
    dailyQuestUrgesDone: 0,
    dailyQuestPushupsDone: 0,
    dailyQuestHonestDone: 0,
    dailyUrgeClaimed: false,
    dailyPushupsClaimed: false,
    dailyHonestClaimed: false,
    weeklyChestClaimed: false,
    proActive: false,
    proPlan: "free",
    soundPack: "ember_classic",
    insultLevel: "HARD",
    delaySeconds: 30,
    stoppedEarlyResetsStreak: true,
    leaderboardOptIn: true,
    caloriesEnabled: false,
    eatingSupportFlagged: false,
    weightKg: 70.0,
    caloriesBurnedToday: 0,
    caloriesEatenToday: 0,
    caloriesDate: "2026-12-13",
    highContrast: false,
    reduceMotion: false,
    soundVolume: 0.8,
    soundMuted: false,
    hapticsEnabled: true,
    respectSilentMode: true,
    notifyRiskHours: true,
    notifyQuietHours: true,
    neutralNotifications: true,
    pinEnabled: false,
    neutralAppIcon: false,
    lastAppealWeekId: "",
    onboardingCompleted: true,
    buddyCode: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validUrgePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    startedAtMs: Date.now() - 60000,
    localDate: "2026-12-13",
    hourOfDay: 23,
    tileChosen: "workout",
    finishedActivity: true,
    blockedPageOpened: false,
    blockedSecondsAfterDecline: 0,
    claim: "beat",
    verdict: "honest_win",
    xpDelta: 25,
    caloriesBurned: 23,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("visibleOnBoard", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("buddies").where("memberUids", "array-contains", ALICE_UID).get()
  );
});

test("Owner can create, read, update, and delete own UserProfile; underage or cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Under 18 must be blocked
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(validUserPayload(BOB_UID, { adultConfirmed: false }))
  );

  // Ghost field must be blocked
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ ghostField: "hack", updatedAt: new Date(Date.now() - 500) })
  );

  // Cross-user read/update must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ xp: 999, updatedAt: new Date(Date.now() - 500) })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ xp: 45, level: 1, updatedAt: new Date(Date.now() - 500) })
  );

  // Delete own data succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Urge sessions and meals are strictly user-scoped and enforce schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("urges")
      .doc("urge_1")
      .set(validUrgePayload(ALICE_UID))
  );

  // @DocumentId `id` field inside document body must be rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("urges")
      .doc("urge_2")
      .set(validUrgePayload(ALICE_UID, { id: "urge_2" }))
  );

  // Owner list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("urges").get()
  );

  // Cross-user read/list fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("urges").get()
  );

  // Meal log succeeds for owner, fails for cross-user
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meals")
      .doc("meal_1")
      .set({
        userId: ALICE_UID,
        label: "Oatmeal",
        calories: 320,
        localDate: "2026-12-13",
        createdAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meals").get()
  );
});

test("Leaderboard enforces owner writes and filtered visibleOnBoard queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "SamBlaze",
      rankTier: "Ember",
      weeklyXp: 340,
      streakDays: 12,
      leagueGroup: "2026-W50-Ember",
      visibleOnBoard: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      nickname: "HiddenBob",
      rankTier: "Spark",
      weeklyXp: 50,
      streakDays: 1,
      leagueGroup: "2026-W50-Spark",
      visibleOnBoard: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching rule succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboard").where("visibleOnBoard", "==", true).get()
  );

  // Unfiltered list query fails
  await assertFails(aliceDb.collection("leaderboard").get());

  // Cross-user get of opted-out user fails
  await assertFails(aliceDb.collection("leaderboard").doc(BOB_UID).get());

  // Cross-user write fails
  await assertFails(
    bobDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .update({ weeklyXp: 0, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Buddy invite requires consent to join, blocks 3rd parties, and lets either side disconnect", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("buddies").doc("EMB492").set({
      ownerUid: ALICE_UID,
      ownerNickname: "SamBlaze",
      buddyUid: "",
      buddyNickname: "",
      inviteCode: "EMB492",
      status: "pending",
      notifySlip: true,
      notifyLag: true,
      notifyMilestones: true,
      notifyWeekly: false,
      lastEventType: "none",
      lastEventText: "",
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob accepts invite
  await assertSucceeds(
    bobDb.collection("buddies").doc("EMB492").update({
      buddyUid: BOB_UID,
      buddyNickname: "AlexTrust",
      status: "active",
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot read or list
  await assertFails(charlieDb.collection("buddies").doc("EMB492").get());
  await assertFails(charlieDb.collection("buddies").get());

  // Member query succeeds
  await assertSucceeds(
    bobDb.collection("buddies").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Buddy can disconnect immediately
  await assertSucceeds(bobDb.collection("buddies").doc("EMB492").delete());
});
