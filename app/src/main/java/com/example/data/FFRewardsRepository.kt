package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Locale

class FFRewardsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun generateReferralCode(uid: String): String {
        val clean = uid.replace(Regex("[^A-Za-z0-9]"), "").uppercase(Locale.US)
        val prefix = clean.take(4).padEnd(4, 'X')
        val suffix = (1000 + secureRandom.nextInt(9000)).toString()
        return "FF$prefix$suffix"
    }

    /**
     * Ensures user profile, zero-balance wallet, and non-PII referral lookup exist upon sign-in.
     */
    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val walletRef = db.collection("wallets").document(uid)
            val today = IstTimeHelper.todayIst()

            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val referralCode = generateReferralCode(uid)
                val displayName = user.displayName?.trim()?.take(50).takeUnless { it.isNullOrBlank() }
                    ?: user.email?.substringBefore("@")?.take(30)
                    ?: "FF Player"
                val email = user.email?.trim().takeUnless { it.isNullOrBlank() } ?: "$uid@users.ffrewards"

                val userMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "referralCode" to referralCode,
                    "blocked" to false,
                    "spinsUsedToday" to 0,
                    "lastSpinDateIst" to today,
                    "checkinStreak" to 0,
                    "lastCheckinDateIst" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                user.photoUrl?.toString()?.take(500)?.let { userMap["photoUrl"] = it }

                val walletMap = mapOf(
                    "userId" to uid,
                    "availableCoins" to 0L,
                    "totalEarned" to 0L,
                    "totalRedeemed" to 0L,
                    "pendingCoins" to 0L,
                    "todayEarned" to 0L,
                    "todayDateIst" to today,
                    "verifiedWinCoins" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                val codeRef = db.collection("referral_codes").document(referralCode)
                val codeMap = mapOf(
                    "code" to referralCode,
                    "ownerUid" to uid,
                    "ownerName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp()
                )

                val batch = db.batch()
                batch.set(userRef, userMap)
                batch.set(walletRef, walletMap)
                batch.set(codeRef, codeMap)
                batch.commit().await()
            } else {
                val walletSnap = walletRef.get().await()
                if (!walletSnap.exists()) {
                    walletRef.set(
                        mapOf(
                            "userId" to uid,
                            "availableCoins" to 0L,
                            "totalEarned" to 0L,
                            "totalRedeemed" to 0L,
                            "pendingCoins" to 0L,
                            "todayEarned" to 0L,
                            "todayDateIst" to today,
                            "verifiedWinCoins" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            Result.failure(e)
        }
    }

    /**
     * Verifies admin status server-side against `admins/{uid}` or verified bootstrap admin email.
     */
    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        if (user.isEmailVerified && user.email.equals("raihanpervej7@gmail.com", ignoreCase = true)) {
            return true
        }
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // ------------------------------------------------------------------
    // Realtime Snapshot Observers (All queries 1:1 aligned with rules)
    // ------------------------------------------------------------------

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId).snapshots().map { snap ->
            if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            else null
        }

    fun observeWallet(userId: String): Flow<Wallet> =
        db.collection("wallets").document(userId).snapshots().map { snap ->
            if (snap.exists()) {
                snap.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: Wallet(userId = userId)
            } else {
                Wallet(userId = userId)
            }
        }

    fun observeSpinConfig(): Flow<SpinConfig> =
        db.collection("spin_config").document("default").snapshots().map { snap ->
            if (snap.exists()) {
                parseSpinConfig(snap)
            } else {
                SpinConfig(id = "default", dailySpinLimit = 3, enabled = true, segments = defaultSpinSegments())
            }
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            handleFirestoreError(firestoreError ?: error, OperationType.GET, "spin_config/default")
            emit(SpinConfig(id = "default", dailySpinLimit = 3, enabled = true, segments = defaultSpinSegments()))
        }

    @Suppress("UNCHECKED_CAST")
    private fun parseSpinConfig(snap: DocumentSnapshot): SpinConfig {
        val data = snap.data ?: return SpinConfig(id = snap.id)
        val limit = (data["dailySpinLimit"] as? Number)?.toInt() ?: 3
        val enabled = (data["enabled"] as? Boolean) ?: true
        val rawSegments = data["segments"] as? List<Map<String, Any?>>
        val segments = rawSegments?.mapNotNull { seg ->
            val label = seg["label"] as? String ?: return@mapNotNull null
            val coins = (seg["coins"] as? Number)?.toLong() ?: 0L
            val weight = (seg["weight"] as? Number)?.toInt() ?: 10
            val colorHex = seg["colorHex"] as? String ?: "#FF6A00"
            val special = (seg["special"] as? Boolean) ?: false
            SpinSegment(label = label, coins = coins, weight = weight, colorHex = colorHex, special = special)
        }?.takeIf { it.size >= 2 } ?: defaultSpinSegments()
        return SpinConfig(
            id = snap.id,
            dailySpinLimit = limit,
            enabled = enabled,
            segments = segments,
            createdAt = snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    fun observeAdminSettings(): Flow<AdminSettings> =
        db.collection("admin_settings").document("app_config").snapshots().map { snap ->
            if (snap.exists()) {
                snap.toObject(AdminSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AdminSettings(id = "app_config")
            } else {
                AdminSettings(id = "app_config")
            }
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            handleFirestoreError(firestoreError ?: error, OperationType.GET, "admin_settings/app_config")
            emit(AdminSettings(id = "app_config"))
        }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeSpinHistory(userId: String): Flow<List<SpinRecord>> =
        db.collection("spin_history")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(SpinRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeDailyCheckins(userId: String): Flow<List<DailyCheckin>> =
        db.collection("daily_checkins")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(DailyCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeReferrals(userId: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeActiveTasks(): Flow<List<TaskItem>> =
        db.collection("tasks")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.rewardCoins }
            }

    fun observeTaskCompletions(userId: String): Flow<List<TaskCompletion>> =
        db.collection("task_completions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TaskCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAvailableRewards(): Flow<List<RewardItem>> =
        db.collection("rewards")
            .whereEqualTo("available", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(RewardItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.requiredCoins }
            }

    fun observeRedeemRequests(userId: String): Flow<List<RedeemRequest>> =
        db.collection("redeem_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RedeemRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeLeaderboard(period: LeaderboardPeriod): Flow<List<LeaderboardEntry>> =
        db.collection(period.collectionName)
            .whereEqualTo("excluded", false)
            .snapshots()
            .map { snap ->
                val periodKey = period.currentPeriodKey()
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.periodKey == periodKey && it.verifiedCoinsWon > 0L }
                    .sortedByDescending { it.verifiedCoinsWon }
                    .take(100)
            }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereIn("targetUserId", listOf("ALL", userId))
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    // ------------------------------------------------------------------
    // Atomic Server-Validated Earning & Redemption Mutations
    // ------------------------------------------------------------------

    /**
     * Executes an atomic Daily Spin & Earn transaction:
     * - Enforces IST 12:00 AM daily reset & dailySpinLimit (default 3)
     * - Prevents duplicates via deterministic ID `${uid}_${dateIst}_${nextSpinIndex}`
     * - Selects weighted reward securely, updates wallet + ledger + spin_history + 4 verified leaderboards
     */
    suspend fun executeDailySpin(config: SpinConfig, settings: AdminSettings): Result<SpinOutcome> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (settings.maintenanceMode || settings.emergencyStop || !settings.spinEnabled || !config.enabled) {
            return Result.failure(IllegalStateException("Daily Spin is currently paused by the administrator."))
        }
        val segments = config.segments.ifEmpty { defaultSpinSegments() }
        val dailyLimit = config.dailySpinLimit.coerceIn(0, 20)
        if (dailyLimit <= 0) {
            return Result.failure(IllegalStateException("No daily spins are currently allocated."))
        }

        val today = IstTimeHelper.todayIst()
        val weekKey = IstTimeHelper.weekKeyIst()
        val monthKey = IstTimeHelper.monthKeyIst()

        return try {
            val outcome = db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)

                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Account wallet is initializing. Please try again.")
                }
                if (userSnap.getBoolean("blocked") == true) {
                    throw IllegalStateException("Your account is restricted from earning rewards.")
                }

                val lastDate = userSnap.getString("lastSpinDateIst") ?: ""
                val usedToday = if (lastDate == today) (userSnap.getLong("spinsUsedToday") ?: 0L).toInt() else 0
                if (usedToday >= dailyLimit) {
                    throw IllegalStateException("Daily spin limit ($dailyLimit/$dailyLimit) reached. Resets at 12:00 AM IST.")
                }

                val nextSpinIndex = usedToday + 1
                val spinDocId = "${uid}_${today}_$nextSpinIndex"
                val spinRef = db.collection("spin_history").document(spinDocId)
                if (tx.get(spinRef).exists()) {
                    throw IllegalStateException("Duplicate spin request blocked.")
                }

                // Weighted random reward selection
                val totalWeight = segments.sumOf { it.weight.coerceAtLeast(1) }
                var pick = secureRandom.nextInt(totalWeight)
                var chosenIndex = 0
                for (idx in segments.indices) {
                    pick -= segments[idx].weight.coerceAtLeast(1)
                    if (pick < 0) {
                        chosenIndex = idx
                        break
                    }
                }
                val winningSegment = segments[chosenIndex]
                val coinsWon = winningSegment.coins.coerceIn(0L, 500L)

                val displayName = userSnap.getString("displayName") ?: "FF Player"
                val photoUrl = userSnap.getString("photoUrl")

                // Pre-read all 4 leaderboard docs before writes (Firestore transaction requirement)
                val dailyLbRef = db.collection("leaderboard_daily").document("${today}_$uid")
                val weeklyLbRef = db.collection("leaderboard_weekly").document("${weekKey}_$uid")
                val monthlyLbRef = db.collection("leaderboard_monthly").document("${monthKey}_$uid")
                val allTimeLbRef = db.collection("leaderboard_all_time").document(uid)

                val dailyLbSnap = tx.get(dailyLbRef)
                val weeklyLbSnap = tx.get(weeklyLbRef)
                val monthlyLbSnap = tx.get(monthlyLbRef)
                val allTimeLbSnap = tx.get(allTimeLbRef)

                // Wallet computations
                val curAvailable = walletSnap.getLong("availableCoins") ?: 0L
                val curTotalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val curVerified = walletSnap.getLong("verifiedWinCoins") ?: 0L
                val curTodayDate = walletSnap.getString("todayDateIst") ?: ""
                val curTodayEarned = if (curTodayDate == today) (walletSnap.getLong("todayEarned") ?: 0L) else 0L

                tx.update(
                    userRef,
                    mapOf(
                        "spinsUsedToday" to nextSpinIndex,
                        "lastSpinDateIst" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (curAvailable + coinsWon),
                        "totalEarned" to (curTotalEarned + coinsWon),
                        "todayEarned" to (curTodayEarned + coinsWon),
                        "todayDateIst" to today,
                        "verifiedWinCoins" to (curVerified + coinsWon),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    spinRef,
                    mapOf(
                        "userId" to uid,
                        "dateIst" to today,
                        "spinIndex" to nextSpinIndex,
                        "rewardLabel" to winningSegment.label,
                        "coinsWon" to coinsWon,
                        "special" to winningSegment.special,
                        "verified" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = db.collection("transactions").document("tx_spin_$spinDocId")
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "SPIN",
                        "amount" to coinsWon,
                        "verifiedForLeaderboard" to true,
                        "reversed" to false,
                        "status" to "COMPLETED",
                        "referenceId" to spinDocId,
                        "description" to "Daily Spin #$nextSpinIndex: ${winningSegment.label}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (coinsWon > 0L) {
                    upsertLeaderboardInTx(tx, dailyLbRef, dailyLbSnap, uid, today, displayName, photoUrl, coinsWon)
                    upsertLeaderboardInTx(tx, weeklyLbRef, weeklyLbSnap, uid, weekKey, displayName, photoUrl, coinsWon)
                    upsertLeaderboardInTx(tx, monthlyLbRef, monthlyLbSnap, uid, monthKey, displayName, photoUrl, coinsWon)
                    upsertLeaderboardInTx(tx, allTimeLbRef, allTimeLbSnap, uid, "ALL_TIME", displayName, photoUrl, coinsWon)
                }

                SpinOutcome(
                    segmentIndex = chosenIndex,
                    segment = winningSegment,
                    spinIndex = nextSpinIndex,
                    remainingSpins = (dailyLimit - nextSpinIndex).coerceAtLeast(0)
                )
            }.await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "spin_history/$uid")
            Result.failure(e)
        }
    }

    /**
     * Claims Daily Check-In with consecutive IST day tracking and Day-7 mega bonus.
     */
    suspend fun claimDailyCheckin(settings: AdminSettings): Result<DailyCheckin> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (settings.maintenanceMode || settings.emergencyStop || !settings.checkinEnabled) {
            return Result.failure(IllegalStateException("Daily Check-In is currently disabled."))
        }

        val today = IstTimeHelper.todayIst()
        val yesterday = IstTimeHelper.yesterdayIst()
        val weekKey = IstTimeHelper.weekKeyIst()
        val monthKey = IstTimeHelper.monthKeyIst()
        val baseCoins = settings.dailyCheckinBaseCoins.coerceIn(1L, 100L)

        return try {
            val result = db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val checkinId = "${uid}_$today"
                val checkinRef = db.collection("daily_checkins").document(checkinId)

                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)
                val existingCheckin = tx.get(checkinRef)

                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Wallet is initializing. Please try again.")
                }
                if (userSnap.getBoolean("blocked") == true) {
                    throw IllegalStateException("Account is restricted.")
                }
                if (existingCheckin.exists()) {
                    throw IllegalStateException("You have already claimed today's check-in reward.")
                }

                val lastCheckin = userSnap.getString("lastCheckinDateIst") ?: ""
                val prevStreak = (userSnap.getLong("checkinStreak") ?: 0L).toInt()
                val nextStreak = when (lastCheckin) {
                    yesterday -> if (prevStreak >= 7) 1 else prevStreak + 1
                    today -> throw IllegalStateException("Already checked in today.")
                    else -> 1
                }
                val bonus = nextStreak == 7
                val coinsAwarded = (baseCoins + (nextStreak - 1) * 5L + if (bonus) 50L else 0L).coerceIn(1L, 500L)

                val displayName = userSnap.getString("displayName") ?: "FF Player"
                val photoUrl = userSnap.getString("photoUrl")

                val dailyLbRef = db.collection("leaderboard_daily").document("${today}_$uid")
                val weeklyLbRef = db.collection("leaderboard_weekly").document("${weekKey}_$uid")
                val monthlyLbRef = db.collection("leaderboard_monthly").document("${monthKey}_$uid")
                val allTimeLbRef = db.collection("leaderboard_all_time").document(uid)

                val dailyLbSnap = tx.get(dailyLbRef)
                val weeklyLbSnap = tx.get(weeklyLbRef)
                val monthlyLbSnap = tx.get(monthlyLbRef)
                val allTimeLbSnap = tx.get(allTimeLbRef)

                val curAvailable = walletSnap.getLong("availableCoins") ?: 0L
                val curTotalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val curVerified = walletSnap.getLong("verifiedWinCoins") ?: 0L
                val curTodayDate = walletSnap.getString("todayDateIst") ?: ""
                val curTodayEarned = if (curTodayDate == today) (walletSnap.getLong("todayEarned") ?: 0L) else 0L

                tx.update(
                    userRef,
                    mapOf(
                        "checkinStreak" to nextStreak,
                        "lastCheckinDateIst" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (curAvailable + coinsAwarded),
                        "totalEarned" to (curTotalEarned + coinsAwarded),
                        "todayEarned" to (curTodayEarned + coinsAwarded),
                        "todayDateIst" to today,
                        "verifiedWinCoins" to (curVerified + coinsAwarded),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    checkinRef,
                    mapOf(
                        "userId" to uid,
                        "dateIst" to today,
                        "streakDay" to nextStreak,
                        "coinsAwarded" to coinsAwarded,
                        "bonusAwarded" to bonus,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    db.collection("transactions").document("tx_checkin_$checkinId"),
                    mapOf(
                        "userId" to uid,
                        "type" to "CHECKIN",
                        "amount" to coinsAwarded,
                        "verifiedForLeaderboard" to true,
                        "reversed" to false,
                        "status" to "COMPLETED",
                        "referenceId" to checkinId,
                        "description" to "Day $nextStreak Daily Check-In${if (bonus) " + Streak Bonus" else ""}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                upsertLeaderboardInTx(tx, dailyLbRef, dailyLbSnap, uid, today, displayName, photoUrl, coinsAwarded)
                upsertLeaderboardInTx(tx, weeklyLbRef, weeklyLbSnap, uid, weekKey, displayName, photoUrl, coinsAwarded)
                upsertLeaderboardInTx(tx, monthlyLbRef, monthlyLbSnap, uid, monthKey, displayName, photoUrl, coinsAwarded)
                upsertLeaderboardInTx(tx, allTimeLbRef, allTimeLbSnap, uid, "ALL_TIME", displayName, photoUrl, coinsAwarded)

                DailyCheckin(
                    id = checkinId,
                    userId = uid,
                    dateIst = today,
                    streakDay = nextStreak,
                    coinsAwarded = coinsAwarded,
                    bonusAwarded = bonus
                )
            }.await()
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "daily_checkins/${uid}_$today")
            Result.failure(e)
        }
    }

    /**
     * Fraud-protected referral claim:
     * - Prevents self-referral (`referrerId != uid`)
     * - Prevents duplicate referral claims (`referrals/{uid}` deterministic doc)
     * - Credits both invited player and referrer atomically
     */
    suspend fun claimReferralCode(rawCode: String, settings: AdminSettings): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (settings.maintenanceMode || settings.emergencyStop || !settings.referralsEnabled) {
            return Result.failure(IllegalStateException("Referral rewards are currently paused."))
        }
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.length < 4 || code.length > 24 || !code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Please enter a valid referral code."))
        }

        val bonus = settings.referralRewardCoins.coerceIn(5L, 500L)
        val today = IstTimeHelper.todayIst()

        return try {
            val lookupSnap = db.collection("referral_codes").document(code).get().await()
            if (!lookupSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code not found."))
            }
            val referrerId = lookupSnap.getString("ownerUid")
                ?: return Result.failure(IllegalArgumentException("Invalid referral code."))
            if (referrerId == uid) {
                return Result.failure(IllegalArgumentException("You cannot use your own referral code."))
            }

            val existingRef = db.collection("referrals").document(uid).get().await()
            if (existingRef.exists()) {
                return Result.failure(IllegalStateException("You have already redeemed a referral code."))
            }

            val userSnap = db.collection("users").document(uid).get().await()
            if (userSnap.getBoolean("blocked") == true) {
                return Result.failure(IllegalStateException("Account is restricted."))
            }
            val myName = userSnap.getString("displayName") ?: "FF Player"

            val batch = db.batch()
            val referralDocRef = db.collection("referrals").document(uid)
            batch.set(
                referralDocRef,
                mapOf(
                    "referrerId" to referrerId,
                    "referredUserId" to uid,
                    "referredUserName" to myName,
                    "referralCode" to code,
                    "rewardCoins" to bonus,
                    "status" to "VERIFIED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "referredBy" to referrerId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Credit referred user
            batch.update(
                db.collection("wallets").document(uid),
                mapOf(
                    "availableCoins" to FieldValue.increment(bonus),
                    "totalEarned" to FieldValue.increment(bonus),
                    "todayEarned" to FieldValue.increment(bonus),
                    "todayDateIst" to today,
                    "verifiedWinCoins" to FieldValue.increment(bonus),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("transactions").document("tx_ref_join_$uid"),
                mapOf(
                    "userId" to uid,
                    "type" to "REFERRAL",
                    "amount" to bonus,
                    "verifiedForLeaderboard" to true,
                    "reversed" to false,
                    "status" to "COMPLETED",
                    "referenceId" to uid,
                    "description" to "Welcome Referral Bonus ($code)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            // Credit referrer atomically via FieldValue.increment (no PII read needed)
            batch.update(
                db.collection("wallets").document(referrerId),
                mapOf(
                    "availableCoins" to FieldValue.increment(bonus),
                    "totalEarned" to FieldValue.increment(bonus),
                    "verifiedWinCoins" to FieldValue.increment(bonus),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("transactions").document("tx_ref_inv_${referrerId}_$uid"),
                mapOf(
                    "userId" to referrerId,
                    "type" to "REFERRAL",
                    "amount" to bonus,
                    "verifiedForLeaderboard" to true,
                    "reversed" to false,
                    "status" to "COMPLETED",
                    "referenceId" to uid,
                    "description" to "Verified Invite Bonus: $myName joined",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "referrals/$uid")
            Result.failure(e)
        }
    }

    /**
     * Completes a Daily, Special, or Custom Admin Task with duplicate claim prevention.
     */
    suspend fun completeTask(task: TaskItem, settings: AdminSettings): Result<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (settings.maintenanceMode || settings.emergencyStop || !settings.tasksEnabled) {
            return Result.failure(IllegalStateException("Tasks are currently disabled."))
        }
        if (task.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid task."))
        }

        val today = IstTimeHelper.todayIst()
        val weekKey = IstTimeHelper.weekKeyIst()
        val monthKey = IstTimeHelper.monthKeyIst()
        val completionId = if (task.category == "DAILY") "${uid}_${task.id}_$today" else "${uid}_${task.id}"
        val reward = task.rewardCoins.coerceIn(1L, 500L)

        return try {
            db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val compRef = db.collection("task_completions").document(completionId)

                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)
                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Wallet is initializing.")
                }
                if (userSnap.getBoolean("blocked") == true) {
                    throw IllegalStateException("Account is restricted.")
                }
                if (tx.get(compRef).exists()) {
                    throw IllegalStateException("You have already completed this task.")
                }

                val displayName = userSnap.getString("displayName") ?: "FF Player"
                val photoUrl = userSnap.getString("photoUrl")

                val dailyLbRef = db.collection("leaderboard_daily").document("${today}_$uid")
                val weeklyLbRef = db.collection("leaderboard_weekly").document("${weekKey}_$uid")
                val monthlyLbRef = db.collection("leaderboard_monthly").document("${monthKey}_$uid")
                val allTimeLbRef = db.collection("leaderboard_all_time").document(uid)

                val dailyLbSnap = tx.get(dailyLbRef)
                val weeklyLbSnap = tx.get(weeklyLbRef)
                val monthlyLbSnap = tx.get(monthlyLbRef)
                val allTimeLbSnap = tx.get(allTimeLbRef)

                val curAvailable = walletSnap.getLong("availableCoins") ?: 0L
                val curTotalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val curVerified = walletSnap.getLong("verifiedWinCoins") ?: 0L
                val curTodayDate = walletSnap.getString("todayDateIst") ?: ""
                val curTodayEarned = if (curTodayDate == today) (walletSnap.getLong("todayEarned") ?: 0L) else 0L

                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (curAvailable + reward),
                        "totalEarned" to (curTotalEarned + reward),
                        "todayEarned" to (curTodayEarned + reward),
                        "todayDateIst" to today,
                        "verifiedWinCoins" to (curVerified + reward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    compRef,
                    mapOf(
                        "userId" to uid,
                        "taskId" to task.id,
                        "taskTitle" to task.title,
                        "coinsAwarded" to reward,
                        "dateIst" to today,
                        "verified" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    db.collection("transactions").document("tx_task_$completionId"),
                    mapOf(
                        "userId" to uid,
                        "type" to "TASK",
                        "amount" to reward,
                        "verifiedForLeaderboard" to true,
                        "reversed" to false,
                        "status" to "COMPLETED",
                        "referenceId" to completionId,
                        "description" to "Task Completed: ${task.title}",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                upsertLeaderboardInTx(tx, dailyLbRef, dailyLbSnap, uid, today, displayName, photoUrl, reward)
                upsertLeaderboardInTx(tx, weeklyLbRef, weeklyLbSnap, uid, weekKey, displayName, photoUrl, reward)
                upsertLeaderboardInTx(tx, monthlyLbRef, monthlyLbSnap, uid, monthKey, displayName, photoUrl, reward)
                upsertLeaderboardInTx(tx, allTimeLbRef, allTimeLbSnap, uid, "ALL_TIME", displayName, photoUrl, reward)
            }.await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "task_completions/$completionId")
            Result.failure(e)
        }
    }

    /**
     * Atomic redemption request: validates availableCoins, reserves coins (available -> pending),
     * logs REDEEM_HOLD ledger entry, and creates a PENDING redeem_requests record for Admin fulfillment.
     */
    suspend fun submitRedeemRequest(
        reward: RewardItem,
        deliveryTarget: String,
        settings: AdminSettings
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (settings.maintenanceMode || settings.emergencyStop || !settings.redeemEnabled) {
            return Result.failure(IllegalStateException("Redemptions are temporarily paused."))
        }
        val cleanTarget = deliveryTarget.trim()
        if (cleanTarget.length < 3 || cleanTarget.length > 120) {
            return Result.failure(IllegalArgumentException("Please enter a valid Free Fire UID or delivery email."))
        }

        val requestCode = "FFR-${100000 + secureRandom.nextInt(900000)}"
        val reqDocRef = db.collection("redeem_requests").document()

        return try {
            db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val rewardRef = db.collection("rewards").document(reward.id)

                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)
                val rewardSnap = tx.get(rewardRef)

                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Wallet not found.")
                }
                if (userSnap.getBoolean("blocked") == true) {
                    throw IllegalStateException("Your account is restricted from redemptions.")
                }
                if (!rewardSnap.exists() || rewardSnap.getBoolean("available") != true) {
                    throw IllegalStateException("This reward is currently unavailable.")
                }

                val requiredCoins = rewardSnap.getLong("requiredCoins") ?: reward.requiredCoins
                val curAvailable = walletSnap.getLong("availableCoins") ?: 0L
                val curPending = walletSnap.getLong("pendingCoins") ?: 0L

                if (curAvailable < requiredCoins) {
                    throw IllegalStateException("Insufficient coins. You need ${requiredCoins - curAvailable} more coins.")
                }

                val userName = userSnap.getString("displayName") ?: "FF Player"

                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (curAvailable - requiredCoins),
                        "pendingCoins" to (curPending + requiredCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    reqDocRef,
                    mapOf(
                        "requestCode" to requestCode,
                        "userId" to uid,
                        "userName" to userName,
                        "rewardId" to reward.id,
                        "rewardTitle" to reward.title,
                        "rewardCategory" to reward.category,
                        "coinsSpent" to requiredCoins,
                        "deliveryTarget" to cleanTarget,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    db.collection("transactions").document("tx_redeem_${reqDocRef.id}"),
                    mapOf(
                        "userId" to uid,
                        "type" to "REDEEM_HOLD",
                        "amount" to -requiredCoins,
                        "verifiedForLeaderboard" to false,
                        "reversed" to false,
                        "status" to "PENDING",
                        "referenceId" to reqDocRef.id,
                        "description" to "Redeem Reserved: ${reward.title} ($requestCode)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(requestCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "redeem_requests/${reqDocRef.id}")
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(displayName: String, ffUid: String?): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = displayName.trim()
        if (cleanName.isEmpty() || cleanName.length > 60) {
            return Result.failure(IllegalArgumentException("Display name must be between 1 and 60 characters."))
        }
        val cleanFfUid = ffUid?.trim()?.take(32)
        return try {
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!cleanFfUid.isNullOrEmpty()) {
                updates["ffUid"] = cleanFfUid
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val docRef = db.collection("notifications").document(notificationId)
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("targetUserId") == uid) {
                docRef.update(mapOf("read" to true)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    private fun upsertLeaderboardInTx(
        tx: com.google.firebase.firestore.Transaction,
        docRef: com.google.firebase.firestore.DocumentReference,
        snap: DocumentSnapshot,
        uid: String,
        periodKey: String,
        displayName: String,
        photoUrl: String?,
        coinsDelta: Long
    ) {
        if (snap.exists()) {
            if (snap.getBoolean("excluded") == true) return
            val existingCoins = snap.getLong("verifiedCoinsWon") ?: 0L
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName,
                "verifiedCoinsWon" to (existingCoins + coinsDelta),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                updates["photoUrl"] = photoUrl.take(500)
            }
            tx.update(docRef, updates)
        } else {
            val data = mutableMapOf<String, Any>(
                "userId" to uid,
                "periodKey" to periodKey,
                "displayName" to displayName,
                "verifiedCoinsWon" to coinsDelta,
                "excluded" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                data["photoUrl"] = photoUrl.take(500)
            }
            tx.set(docRef, data)
        }
    }
}
