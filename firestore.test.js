const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_player_1";
const BOB_UID = "bob_player_2";
const ADMIN_UID = "admin_raihan_1";
const ADMIN_EMAIL = "raihanpervej7@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 2000) => new Date(Date.now() - offsetMs);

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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("wallets").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard_all_time").where("excluded", "==", false).get());
  await assertFails(unauthDb.collection("rewards").where("available", "==", true).get());
  await assertFails(unauthDb.collection("spin_config").doc("default").get());
});

test("User profile & wallet creation, PII isolation, and shadow-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceFF",
      email: "alice@example.com",
      referralCode: "FFALICE1",
      blocked: false,
      spinsUsedToday: 0,
      lastSpinDateIst: "2026-12-08",
      checkinStreak: 0,
      lastCheckinDateIst: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableCoins: 0,
      totalEarned: 0,
      totalRedeemed: 0,
      pendingCoins: 0,
      todayEarned: 0,
      todayDateIst: "2026-12-08",
      verifiedWinCoins: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read MUST fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());

  // Shadow update with ghost field MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "AlicePro",
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Non-admin cannot forge initial balance > 0
  await assertFails(
    bobDb.collection("wallets").doc(BOB_UID).set({
      userId: BOB_UID,
      availableCoins: 99999,
      totalEarned: 99999,
      totalRedeemed: 0,
      pendingCoins: 0,
      todayEarned: 0,
      todayDateIst: "2026-12-08",
      verifiedWinCoins: 99999,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ffUid: "1234567890",
      updatedAt: pastDate(1000),
    })
  );
});

test("Email spoofing (unverified admin email) is rejected", async () => {
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = pastDate(3000);

  await assertFails(
    spoofAdminDb.collection("spin_config").doc("default").set({
      dailySpinLimit: 99,
      enabled: true,
      segments: [{ label: "100", coins: 100, weight: 100, colorHex: "#FF6D00", special: false }, { label: "50", coins: 50, weight: 100, colorHex: "#FFD600", special: false }],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofAdminDb.collection("users").get());
});

test("Verified Admin can configure spin_config, rewards, tasks, settings, and notifications", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate(4000);

  await assertSucceeds(
    adminDb.collection("spin_config").doc("default").set({
      dailySpinLimit: 3,
      enabled: true,
      segments: [
        { label: "5 Coins", coins: 5, weight: 30, colorHex: "#232530", special: false },
        { label: "10 Coins", coins: 10, weight: 25, colorHex: "#FF6D00", special: false },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("rewards").doc("ff_100_diamonds").set({
      title: "100 Free Fire Diamonds",
      subtitle: "Direct UID Top-Up",
      category: "FREE_FIRE",
      subcategory: "DIAMONDS",
      requiredCoins: 1000,
      imageKey: "diamonds",
      available: true,
      stockCount: 50,
      featured: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("tasks").doc("task_daily_visit").set({
      title: "Daily Arena Check",
      description: "Verify your Free Fire UID in Profile",
      category: "DAILY",
      rewardCoins: 25,
      actionLabel: "Claim 25",
      active: true,
      maxCompletionsPerUser: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_1").set({
      targetUserId: "ALL",
      title: "Season Launch",
      message: "Daily Spin & Earn is live!",
      category: "ANNOUNCEMENT",
      read: false,
      createdAt: now,
    })
  );

  // Player aligned queries succeed
  await assertSucceeds(aliceDb.collection("spin_config").doc("default").get());
  await assertSucceeds(aliceDb.collection("rewards").where("available", "==", true).get());
  await assertSucceeds(aliceDb.collection("tasks").where("active", "==", true).get());
  await assertSucceeds(
    aliceDb.collection("notifications").where("targetUserId", "in", ["ALL", ALICE_UID]).get()
  );

  // Unfiltered player queries on restricted collections fail
  await assertFails(aliceDb.collection("rewards").get());
  await assertFails(aliceDb.collection("tasks").get());
  await assertFails(aliceDb.collection("notifications").get());
});

test("Spin, Check-in, Leaderboard, and Redeem flows enforce bounds and ownership", async () => {
  const now = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceFF",
      email: "alice@example.com",
      referralCode: "FFALICE1",
      blocked: false,
      spinsUsedToday: 0,
      lastSpinDateIst: "2026-12-08",
      checkinStreak: 0,
      lastCheckinDateIst: "",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableCoins: 1200,
      totalEarned: 1200,
      totalRedeemed: 0,
      pendingCoins: 0,
      todayEarned: 0,
      todayDateIst: "2026-12-08",
      verifiedWinCoins: 1200,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("rewards").doc("ff_100_diamonds").set({
      title: "100 Diamonds",
      subtitle: "UID Top-Up",
      category: "FREE_FIRE",
      subcategory: "DIAMONDS",
      requiredCoins: 1000,
      imageKey: "diamonds",
      available: true,
      stockCount: 10,
      featured: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Valid bounded spin wallet update succeeds (+50 coins)
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      availableCoins: 1250,
      totalEarned: 1250,
      todayEarned: 50,
      todayDateIst: "2026-12-08",
      verifiedWinCoins: 1250,
      updatedAt: pastDate(1000),
    })
  );

  // Excessive coin minting (+5000) MUST fail
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      availableCoins: 6250,
      totalEarned: 6250,
      todayEarned: 5050,
      todayDateIst: "2026-12-08",
      verifiedWinCoins: 6250,
      updatedAt: pastDate(1000),
    })
  );

  // Valid spin history & leaderboard entry succeed
  await assertSucceeds(
    aliceDb.collection("spin_history").doc(`${ALICE_UID}_2026-12-08_1`).set({
      userId: ALICE_UID,
      dateIst: "2026-12-08",
      spinIndex: 1,
      rewardLabel: "50 Coins",
      coinsWon: 50,
      special: false,
      verified: true,
      createdAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_all_time").doc(ALICE_UID).set({
      userId: ALICE_UID,
      periodKey: "ALL_TIME",
      displayName: "AliceFF",
      verifiedCoinsWon: 50,
      excluded: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Aligned leaderboard query succeeds; unfiltered fails
  await assertSucceeds(aliceDb.collection("leaderboard_all_time").where("excluded", "==", false).get());
  await assertFails(aliceDb.collection("leaderboard_all_time").get());

  // Valid redeem reservation + request creation
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      availableCoins: 250,
      pendingCoins: 1000,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("redeem_requests").doc("req_001").set({
      requestCode: "FFR-100001",
      userId: ALICE_UID,
      userName: "AliceFF",
      rewardId: "ff_100_diamonds",
      rewardTitle: "100 Diamonds",
      rewardCategory: "FREE_FIRE",
      coinsSpent: 1000,
      deliveryTarget: "198273645",
      status: "PENDING",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Player CANNOT self-approve redeem request
  await assertFails(
    aliceDb.collection("redeem_requests").doc("req_001").update({
      status: "APPROVED",
      updatedAt: pastDate(200),
    })
  );

  // Tampered future timestamp MUST fail
  await assertFails(
    aliceDb.collection("daily_checkins").doc(`${ALICE_UID}_2026-12-08`).set({
      userId: ALICE_UID,
      dateIst: "2026-12-08",
      streakDay: 1,
      coinsAwarded: 15,
      bonusAwarded: false,
      createdAt: new Date(Date.now() + 60000),
    })
  );
});
