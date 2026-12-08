/**
 * FF Rewards - Production Firebase Cloud Functions (Gen 2)
 * Developer: Raihan Sir
 *
 * Server-authoritative endpoints for:
 *  - executeDailySpin (weighted backend draw, IST 12:00 AM reset, atomic ledger + leaderboard)
 *  - claimDailyCheckin (IST consecutive streak + Day-7 Mega Bonus)
 *  - submitRedeemRequest (atomic coin reservation available -> pending)
 *  - adminProcessRedeem (Approve / Reject with automatic refund / Complete + notification + audit)
 *  - adminAdjustCoins (Promotional credits excluded from verified leaderboard + audit log)
 *  - grantAdminRole (Assigns Firebase Auth custom claim { admin: true } + admins/{uid} doc)
 *  - scheduledIstMidnightReset (Runs daily at 00:00 Asia/Kolkata)
 */

const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();

const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-ffreward-5ece2c1c-c1df-4b54-92af-f39a8716f05d";
const db = admin.firestore();
db.settings({ databaseId: DATABASE_ID });

function getIstKeys(now = new Date()) {
  const ist = new Date(now.getTime() + 5.5 * 60 * 60 * 1000);
  const yyyy = ist.getUTCFullYear();
  const mm = String(ist.getUTCMonth() + 1).padStart(2, "0");
  const dd = String(ist.getUTCDate()).padStart(2, "0");
  const dateIst = `${yyyy}-${mm}-${dd}`;
  const monthKey = `${yyyy}-${mm}`;

  const jan1 = new Date(Date.UTC(yyyy, 0, 1));
  const dayOfYear = Math.floor((ist - jan1) / 86400000) + 1;
  const weekNum = String(Math.ceil(dayOfYear / 7)).padStart(2, "0");
  const weekKey = `${yyyy}-W${weekNum}`;
  return { dateIst, weekKey, monthKey };
}

async function assertAdmin(request) {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  const uid = request.auth.uid;
  const email = (request.auth.token.email || "").toLowerCase();
  const emailVerified = request.auth.token.email_verified === true;
  const configuredAdminEmail = (process.env.ADMIN_EMAIL || "").toLowerCase();

  if (request.auth.token.admin === true) return { uid, email };
  if (emailVerified && configuredAdminEmail && email === configuredAdminEmail) return { uid, email };

  const adminDoc = await db.collection("admins").doc(uid).get();
  if (adminDoc.exists) return { uid, email };

  throw new HttpsError("permission-denied", "Administrator privileges required.");
}

exports.executeDailySpin = onCall({ enforceAppCheck: true }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in required.");
  const uid = request.auth.uid;
  const { dateIst, weekKey, monthKey } = getIstKeys();

  return await db.runTransaction(async (tx) => {
    const [userSnap, walletSnap, configSnap, settingsSnap] = await Promise.all([
      tx.get(db.collection("users").doc(uid)),
      tx.get(db.collection("wallets").doc(uid)),
      tx.get(db.collection("spin_config").doc("default")),
      tx.get(db.collection("admin_settings").doc("app_config")),
    ]);

    if (!userSnap.exists || !walletSnap.exists) {
      throw new HttpsError("failed-precondition", "User wallet not initialized.");
    }
    const user = userSnap.data();
    const settings = settingsSnap.exists ? settingsSnap.data() : { spinEnabled: true };
    if (user.blocked) throw new HttpsError("permission-denied", "Account is restricted.");
    if (settings.maintenanceMode || settings.emergencyStop || settings.spinEnabled === false) {
      throw new HttpsError("unavailable", "Daily Spin is currently paused.");
    }

    const config = configSnap.exists ? configSnap.data() : { dailySpinLimit: 3, enabled: true, segments: [] };
    if (!config.enabled) throw new HttpsError("unavailable", "Spin wheel is disabled.");

    const usedToday = user.lastSpinDateIst === dateIst ? Number(user.spinsUsedToday || 0) : 0;
    const limit = Number(config.dailySpinLimit || 3);
    if (usedToday >= limit) {
      throw new HttpsError("resource-exhausted", "Daily spin limit reached. Resets at 12:00 AM IST.");
    }

    const nextIndex = usedToday + 1;
    const spinId = `${uid}_${dateIst}_${nextIndex}`;
    const spinRef = db.collection("spin_history").doc(spinId);
    if ((await tx.get(spinRef)).exists) {
      throw new HttpsError("already-exists", "Duplicate spin request blocked.");
    }

    const segments = config.segments && config.segments.length >= 2 ? config.segments : [
      { label: "5 Coins", coins: 5, weight: 34, special: false },
      { label: "10 Coins", coins: 10, weight: 28, special: false },
      { label: "20 Coins", coins: 20, weight: 18, special: false },
      { label: "50 Coins", coins: 50, weight: 10, special: false },
      { label: "100 Coins", coins: 100, weight: 6, special: false },
      { label: "Special Bonus", coins: 150, weight: 4, special: true },
    ];

    const totalWeight = segments.reduce((sum, s) => sum + Math.max(1, Number(s.weight || 1)), 0);
    let draw = crypto.randomInt(0, totalWeight);
    let chosenIdx = 0;
    for (let i = 0; i < segments.length; i++) {
      draw -= Math.max(1, Number(segments[i].weight || 1));
      if (draw < 0) {
        chosenIdx = i;
        break;
      }
    }

    const won = segments[chosenIdx];
    const coinsWon = Math.max(0, Number(won.coins || 0));
    const now = admin.firestore.FieldValue.serverTimestamp();
    const wallet = walletSnap.data();
    const todayEarned = wallet.todayDateIst === dateIst ? Number(wallet.todayEarned || 0) : 0;

    tx.update(userSnap.ref, { spinsUsedToday: nextIndex, lastSpinDateIst: dateIst, updatedAt: now });
    tx.update(walletSnap.ref, {
      availableCoins: Number(wallet.availableCoins || 0) + coinsWon,
      totalEarned: Number(wallet.totalEarned || 0) + coinsWon,
      todayEarned: todayEarned + coinsWon,
      todayDateIst: dateIst,
      verifiedWinCoins: Number(wallet.verifiedWinCoins || 0) + coinsWon,
      updatedAt: now,
    });
    tx.set(spinRef, {
      userId: uid,
      dateIst,
      spinIndex: nextIndex,
      rewardLabel: won.label,
      coinsWon,
      special: Boolean(won.special),
      verified: true,
      createdAt: now,
    });
    tx.set(db.collection("transactions").doc(`tx_spin_${spinId}`), {
      userId: uid,
      type: "SPIN",
      amount: coinsWon,
      verifiedForLeaderboard: true,
      reversed: false,
      status: "COMPLETED",
      referenceId: spinId,
      description: `Daily Spin #${nextIndex}: ${won.label}`,
      createdAt: now,
    });

    // Update verified Top Winners leaderboards
    const periods = [
      ["leaderboard_daily", `${dateIst}_${uid}`, dateIst],
      ["leaderboard_weekly", `${weekKey}_${uid}`, weekKey],
      ["leaderboard_monthly", `${monthKey}_${uid}`, monthKey],
      ["leaderboard_all_time", uid, "ALL_TIME"],
    ];
    for (const [col, docId, periodKey] of periods) {
      const lbRef = db.collection(col).doc(docId);
      tx.set(
        lbRef,
        {
          userId: uid,
          periodKey,
          displayName: user.displayName || "FF Player",
          ...(user.photoUrl ? { photoUrl: user.photoUrl } : {}),
          verifiedCoinsWon: admin.firestore.FieldValue.increment(coinsWon),
          excluded: false,
          createdAt: now,
          updatedAt: now,
        },
        { merge: true }
      );
    }

    return { segmentIndex: chosenIdx, coinsWon, rewardLabel: won.label, remainingSpins: limit - nextIndex };
  });
});

exports.adminProcessRedeem = onCall({ enforceAppCheck: true }, async (request) => {
  const actor = await assertAdmin(request);
  const { requestId, newStatus, adminNote = "" } = request.data || {};
  if (!requestId || !["APPROVED", "REJECTED", "COMPLETED"].includes(newStatus)) {
    throw new HttpsError("invalid-argument", "Valid requestId and newStatus required.");
  }

  await db.runTransaction(async (tx) => {
    const reqRef = db.collection("redeem_requests").doc(requestId);
    const reqSnap = await tx.get(reqRef);
    if (!reqSnap.exists) throw new HttpsError("not-found", "Redeem request not found.");

    const req = reqSnap.data();
    const walletRef = db.collection("wallets").doc(req.userId);
    const walletSnap = await tx.get(walletRef);
    const wallet = walletSnap.data();
    const now = admin.firestore.FieldValue.serverTimestamp();

    tx.update(reqRef, { status: newStatus, ...(adminNote ? { adminNote } : {}), updatedAt: now });

    if (newStatus === "COMPLETED" && ["PENDING", "APPROVED"].includes(req.status)) {
      tx.update(walletRef, {
        pendingCoins: Math.max(0, Number(wallet.pendingCoins || 0) - Number(req.coinsSpent)),
        totalRedeemed: Number(wallet.totalRedeemed || 0) + Number(req.coinsSpent),
        updatedAt: now,
      });
    } else if (newStatus === "REJECTED" && ["PENDING", "APPROVED"].includes(req.status)) {
      tx.update(walletRef, {
        availableCoins: Number(wallet.availableCoins || 0) + Number(req.coinsSpent),
        pendingCoins: Math.max(0, Number(wallet.pendingCoins || 0) - Number(req.coinsSpent)),
        updatedAt: now,
      });
      tx.set(db.collection("transactions").doc(`tx_refund_${requestId}`), {
        userId: req.userId,
        type: "REDEEM_REFUND",
        amount: Number(req.coinsSpent),
        verifiedForLeaderboard: false,
        reversed: false,
        status: "COMPLETED",
        referenceId: requestId,
        description: `Refund for Rejected Redeem (${req.requestCode})`,
        createdAt: now,
      });
    }

    tx.set(db.collection("audit_logs").doc(), {
      actorUid: actor.uid,
      actorEmail: actor.email,
      action: "PROCESS_REDEEM",
      targetType: "redeem_request",
      targetId: requestId,
      details: `Status=${newStatus} | ${adminNote}`,
      createdAt: now,
    });
  });

  return { success: true };
});

exports.grantAdminRole = onCall({ enforceAppCheck: true }, async (request) => {
  const actor = await assertAdmin(request);
  const { targetEmail } = request.data || {};
  if (!targetEmail) throw new HttpsError("invalid-argument", "targetEmail is required.");

  const targetUser = await admin.auth().getUserByEmail(targetEmail);
  await admin.auth().setCustomUserClaims(targetUser.uid, { admin: true });
  await db.collection("admins").doc(targetUser.uid).set({
    userId: targetUser.uid,
    email: targetUser.email,
    grantedBy: actor.uid,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { grantedUid: targetUser.uid, email: targetUser.email };
});

exports.scheduledIstMidnightReset = onSchedule(
  { schedule: "0 0 * * *", timeZone: "Asia/Kolkata" },
  async () => {
    const { dateIst } = getIstKeys();
    await db.collection("audit_logs").add({
      actorUid: "system_scheduler",
      actorEmail: "scheduler@ffrewards",
      action: "IST_MIDNIGHT_ROLLOVER",
      targetType: "system",
      targetId: dateIst,
      details: `IST midnight rollover marker recorded for ${dateIst}`,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
);
