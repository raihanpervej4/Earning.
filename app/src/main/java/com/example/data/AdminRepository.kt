package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Complete Administrator Repository for FF Rewards.
 * Every mutation requires server-verified Admin privilege in Firestore rules and writes an immutable audit log.
 */
class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireAdminActor(): Pair<String, String> {
        val user = auth.currentUser
            ?: throw IllegalStateException("Administrator must be signed in.")
        return user.uid to (user.email ?: "admin@ffrewards")
    }

    private suspend fun writeAuditLog(action: String, targetType: String, targetId: String, details: String) {
        val (uid, email) = requireAdminActor()
        db.collection("audit_logs").document().set(
            mapOf(
                "actorUid" to uid,
                "actorEmail" to email,
                "action" to action.take(80),
                "targetType" to targetType.take(60),
                "targetId" to targetId.take(128),
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ------------------------------------------------------------------
    // Realtime Admin Streams
    // ------------------------------------------------------------------
    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users").snapshots().map { snap ->
            snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllWallets(): Flow<List<Wallet>> =
        db.collection("wallets").snapshots().map { snap ->
            snap.toObjects(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAllRedeemRequests(): Flow<List<RedeemRequest>> =
        db.collection("redeem_requests").snapshots().map { snap ->
            snap.toObjects(RedeemRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllRewards(): Flow<List<RewardItem>> =
        db.collection("rewards").snapshots().map { snap ->
            snap.toObjects(RewardItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.requiredCoins }
        }

    fun observeAllTasks(): Flow<List<TaskItem>> =
        db.collection("tasks").snapshots().map { snap ->
            snap.toObjects(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> =
        db.collection("referrals").snapshots().map { snap ->
            snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllSpins(): Flow<List<SpinRecord>> =
        db.collection("spin_history").snapshots().map { snap ->
            snap.toObjects(SpinRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllTransactions(): Flow<List<CoinTransaction>> =
        db.collection("transactions").snapshots().map { snap ->
            snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots().map { snap ->
            snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                .take(100)
        }

    fun observeAdminLeaderboard(period: LeaderboardPeriod): Flow<List<LeaderboardEntry>> =
        db.collection(period.collectionName).snapshots().map { snap ->
            val key = period.currentPeriodKey()
            snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.periodKey == key }
                .sortedByDescending { it.verifiedCoinsWon }
        }

    // ------------------------------------------------------------------
    // Initialize Default Platform Config, Store Catalog & Starter Tasks
    // ------------------------------------------------------------------
    suspend fun initializeDefaultPlatformData(): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminActor()
            val batch = db.batch()

            // Register admin doc for current admin
            batch.set(
                db.collection("admins").document(adminUid),
                mapOf(
                    "userId" to adminUid,
                    "email" to adminEmail,
                    "grantedBy" to "bootstrap",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            // Default Spin Config
            val spinSegments = defaultSpinSegments().map { seg ->
                mapOf(
                    "label" to seg.label,
                    "coins" to seg.coins,
                    "weight" to seg.weight,
                    "colorHex" to seg.colorHex,
                    "special" to seg.special
                )
            }
            batch.set(
                db.collection("spin_config").document("default"),
                mapOf(
                    "dailySpinLimit" to 3,
                    "enabled" to true,
                    "segments" to spinSegments,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Default App Settings
            batch.set(
                db.collection("admin_settings").document("app_config"),
                mapOf(
                    "maintenanceMode" to false,
                    "maintenanceMessage" to "FF Rewards is undergoing scheduled maintenance. Please check back shortly.",
                    "spinEnabled" to true,
                    "checkinEnabled" to true,
                    "referralsEnabled" to true,
                    "tasksEnabled" to true,
                    "redeemEnabled" to true,
                    "referralRewardCoins" to 50L,
                    "dailyCheckinBaseCoins" to 10L,
                    "appVersion" to "1.0.0",
                    "announcementBanner" to "Daily Spin & Earn resets at 12:00 AM IST. Climb the Top Winners leaderboard!",
                    "emergencyStop" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Legitimate Redeem Store Rewards (Manually Fulfilled by Admin)
            val defaultRewards = listOf(
                Triple("ff_100_diamonds", "100 Free Fire Diamonds", mapOf(
                    "title" to "100 Free Fire Diamonds",
                    "subtitle" to "Direct Player UID Top-Up (Admin Verified)",
                    "category" to "FREE_FIRE",
                    "subcategory" to "DIAMONDS",
                    "requiredCoins" to 1200L,
                    "imageKey" to "diamonds",
                    "available" to true,
                    "stockCount" to 100,
                    "featured" to true
                )),
                Triple("ff_310_diamonds", "310 Free Fire Diamonds", mapOf(
                    "title" to "310 Free Fire Diamonds",
                    "subtitle" to "Fast UID Top-Up Pack",
                    "category" to "FREE_FIRE",
                    "subcategory" to "DIAMONDS",
                    "requiredCoins" to 3500L,
                    "imageKey" to "diamonds",
                    "available" to true,
                    "stockCount" to 50,
                    "featured" to true
                )),
                Triple("ff_weekly_pass", "FF Weekly Membership", mapOf(
                    "title" to "FF Weekly Membership",
                    "subtitle" to "7-Day VIP Diamond Pass",
                    "category" to "FREE_FIRE",
                    "subcategory" to "WEEKLY_MEMBERSHIP",
                    "requiredCoins" to 2200L,
                    "imageKey" to "membership",
                    "available" to true,
                    "stockCount" to 40,
                    "featured" to true
                )),
                Triple("ff_monthly_pass", "FF Monthly Membership", mapOf(
                    "title" to "FF Monthly Membership",
                    "subtitle" to "30-Day Elite VIP Diamond Pass",
                    "category" to "FREE_FIRE",
                    "subcategory" to "MONTHLY_MEMBERSHIP",
                    "requiredCoins" to 8500L,
                    "imageKey" to "membership",
                    "available" to true,
                    "stockCount" to 25,
                    "featured" to false
                )),
                Triple("gplay_100_gift", "Google Play ₹100 Gift Card", mapOf(
                    "title" to "Google Play ₹100 Gift Card",
                    "subtitle" to "Official Digital Redeem Code via Email",
                    "category" to "GIFT_CARDS",
                    "subcategory" to "GOOGLE_PLAY",
                    "requiredCoins" to 1500L,
                    "imageKey" to "giftcard",
                    "available" to true,
                    "stockCount" to 60,
                    "featured" to true
                )),
                Triple("gplay_500_gift", "Google Play ₹500 Gift Card", mapOf(
                    "title" to "Google Play ₹500 Gift Card",
                    "subtitle" to "Official Digital Redeem Code via Email",
                    "category" to "GIFT_CARDS",
                    "subcategory" to "GOOGLE_PLAY",
                    "requiredCoins" to 7000L,
                    "imageKey" to "giftcard",
                    "available" to true,
                    "stockCount" to 20,
                    "featured" to false
                ))
            )
            defaultRewards.forEach { (id, _, fields) ->
                val full = fields.toMutableMap<String, Any>().apply {
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(db.collection("rewards").document(id), full)
            }

            // Starter Daily & Special Tasks
            val defaultTasks = listOf(
                "task_daily_arena" to mapOf(
                    "title" to "Daily Squad Check-In",
                    "description" to "Open FF Rewards daily and claim your verified activity reward.",
                    "category" to "DAILY",
                    "rewardCoins" to 15L,
                    "actionLabel" to "Claim +15",
                    "active" to true,
                    "maxCompletionsPerUser" to 1
                ),
                "task_special_profile" to mapOf(
                    "title" to "Link Free Fire UID",
                    "description" to "Set your Free Fire Player UID in Profile for fast diamond top-ups.",
                    "category" to "SPECIAL",
                    "rewardCoins" to 40L,
                    "actionLabel" to "Verify & Claim",
                    "active" to true,
                    "maxCompletionsPerUser" to 1
                ),
                "task_custom_community" to mapOf(
                    "title" to "Weekend Booyah Bonus",
                    "description" to "Special event bonus reward configured by Raihan Sir.",
                    "category" to "CUSTOM",
                    "rewardCoins" to 50L,
                    "actionLabel" to "Claim Bonus",
                    "active" to true,
                    "maxCompletionsPerUser" to 1
                )
            )
            defaultTasks.forEach { (id, fields) ->
                val full = fields.toMutableMap<String, Any>().apply {
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(db.collection("tasks").document(id), full)
            }

            // Welcome Announcement Notification
            batch.set(
                db.collection("notifications").document("welcome_launch"),
                mapOf(
                    "targetUserId" to "ALL",
                    "title" to "Welcome to FF Rewards!",
                    "message" to "Enjoy 3 free daily spins, 7-day check-in streaks, and verified Top Winners leaderboards. Created by Raihan Sir.",
                    "category" to "ANNOUNCEMENT",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            writeAuditLog("INIT_PLATFORM", "system", "defaults", "Initialized spin config, store catalog, tasks, and settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_settings/app_config")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 1. User Management
    // ------------------------------------------------------------------
    suspend fun setUserBlocked(targetUid: String, blocked: Boolean): Result<Unit> {
        return try {
            db.collection("users").document(targetUid).update(
                mapOf(
                    "blocked" to blocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                if (blocked) "BLOCK_USER" else "UNBLOCK_USER",
                "user",
                targetUid,
                "Set blocked=$blocked"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 2. Coin Management (Promo coins NEVER count toward leaderboard)
    // ------------------------------------------------------------------
    suspend fun adjustUserCoins(targetUid: String, delta: Long, reason: String): Result<Unit> {
        if (delta == 0L) return Result.failure(IllegalArgumentException("Coin amount cannot be zero."))
        val cleanReason = reason.trim().ifBlank { if (delta > 0) "Admin promotional credit" else "Admin balance deduction" }
        val txRef = db.collection("transactions").document()
        return try {
            db.runTransaction { tx ->
                val walletRef = db.collection("wallets").document(targetUid)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) throw IllegalStateException("User wallet not found.")

                val curAvail = walletSnap.getLong("availableCoins") ?: 0L
                val curTotalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val newAvail = (curAvail + delta).coerceAtLeast(0L)
                val newEarned = if (delta > 0L) curTotalEarned + delta else curTotalEarned

                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to newAvail,
                        "totalEarned" to newEarned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // CRITICAL: verifiedForLeaderboard = false so admin promo coins NEVER manipulate Top Winners!
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUid,
                        "type" to if (delta > 0L) "ADMIN_PROMO" else "ADMIN_DEDUCT",
                        "amount" to delta,
                        "verifiedForLeaderboard" to false,
                        "reversed" to false,
                        "status" to "COMPLETED",
                        "referenceId" to txRef.id,
                        "description" to cleanReason.take(240),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            writeAuditLog(
                if (delta > 0) "ADD_PROMO_COINS" else "DEDUCT_COINS",
                "wallet",
                targetUid,
                "Delta=$delta | Reason=$cleanReason"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "wallets/$targetUid")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 3. Spin Management
    // ------------------------------------------------------------------
    suspend fun updateSpinConfig(dailyLimit: Int, enabled: Boolean, segments: List<SpinSegment>): Result<Unit> {
        if (segments.size < 2 || segments.size > 12) {
            return Result.failure(IllegalArgumentException("Wheel must have between 2 and 12 segments."))
        }
        val docRef = db.collection("spin_config").document("default")
        return try {
            val segMaps = segments.map {
                mapOf(
                    "label" to it.label.take(40),
                    "coins" to it.coins.coerceIn(0L, 500L),
                    "weight" to it.weight.coerceIn(1, 1000),
                    "colorHex" to it.colorHex,
                    "special" to it.special
                )
            }
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "dailySpinLimit" to dailyLimit.coerceIn(0, 20),
                        "enabled" to enabled,
                        "segments" to segMaps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "dailySpinLimit" to dailyLimit.coerceIn(0, 20),
                        "enabled" to enabled,
                        "segments" to segMaps,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("UPDATE_SPIN_CONFIG", "spin_config", "default", "Limit=$dailyLimit, enabled=$enabled, segments=${segments.size}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "spin_config/default")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 4. Redeem Management (Atomic Fulfillment & Secure Refund)
    // ------------------------------------------------------------------
    suspend fun processRedeemRequest(request: RedeemRequest, newStatus: String, adminNote: String): Result<Unit> {
        val cleanNote = adminNote.trim().take(300)
        return try {
            db.runTransaction { tx ->
                val reqRef = db.collection("redeem_requests").document(request.id)
                val walletRef = db.collection("wallets").document(request.userId)
                val reqSnap = tx.get(reqRef)
                val walletSnap = tx.get(walletRef)

                if (!reqSnap.exists()) throw IllegalStateException("Redeem request not found.")
                val oldStatus = reqSnap.getString("status") ?: "PENDING"
                if (oldStatus == newStatus) return@runTransaction

                val coins = reqSnap.getLong("coinsSpent") ?: request.coinsSpent
                val curAvail = walletSnap.getLong("availableCoins") ?: 0L
                val curPending = walletSnap.getLong("pendingCoins") ?: 0L
                val curRedeemed = walletSnap.getLong("totalRedeemed") ?: 0L

                val reqUpdate = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) reqUpdate["adminNote"] = cleanNote
                tx.update(reqRef, reqUpdate)

                when (newStatus) {
                    "COMPLETED" -> {
                        if (oldStatus == "PENDING" || oldStatus == "APPROVED") {
                            tx.update(
                                walletRef,
                                mapOf(
                                    "pendingCoins" to (curPending - coins).coerceAtLeast(0L),
                                    "totalRedeemed" to (curRedeemed + coins),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                    "REJECTED" -> {
                        if (oldStatus == "PENDING" || oldStatus == "APPROVED") {
                            tx.update(
                                walletRef,
                                mapOf(
                                    "availableCoins" to (curAvail + coins),
                                    "pendingCoins" to (curPending - coins).coerceAtLeast(0L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            val refundTx = db.collection("transactions").document("tx_refund_${request.id}")
                            tx.set(
                                refundTx,
                                mapOf(
                                    "userId" to request.userId,
                                    "type" to "REDEEM_REFUND",
                                    "amount" to coins,
                                    "verifiedForLeaderboard" to false,
                                    "reversed" to false,
                                    "status" to "COMPLETED",
                                    "referenceId" to request.id,
                                    "description" to "Refund for Rejected Redeem (${request.requestCode})",
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }.await()

            // Notify user of reward status update
            db.collection("notifications").document().set(
                mapOf(
                    "targetUserId" to request.userId,
                    "title" to "Redeem ${newStatus.lowercase().replaceFirstChar { it.uppercase() }}",
                    "message" to "Your request ${request.requestCode} for ${request.rewardTitle} is now $newStatus.${if (cleanNote.isNotEmpty()) " Note: $cleanNote" else ""}",
                    "category" to "REWARD_UPDATE",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeAuditLog("PROCESS_REDEEM", "redeem_request", request.id, "Status=$newStatus | Code=${request.requestCode}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "redeem_requests/${request.id}")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 5. Reward Catalog Management
    // ------------------------------------------------------------------
    suspend fun saveReward(reward: RewardItem): Result<Unit> {
        return try {
            val isNew = reward.id.isBlank()
            val docRef = if (isNew) db.collection("rewards").document() else db.collection("rewards").document(reward.id)
            val fields = mutableMapOf<String, Any>(
                "title" to reward.title.trim().take(100),
                "subtitle" to reward.subtitle.trim().take(200),
                "category" to reward.category,
                "subcategory" to reward.subcategory,
                "requiredCoins" to reward.requiredCoins.coerceAtLeast(10L),
                "imageKey" to reward.imageKey,
                "available" to reward.available,
                "stockCount" to reward.stockCount.coerceAtLeast(0),
                "featured" to reward.featured,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                docRef.update(fields).await()
            }
            writeAuditLog(if (isNew) "CREATE_REWARD" else "UPDATE_REWARD", "reward", docRef.id, reward.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "rewards/${reward.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteReward(rewardId: String): Result<Unit> {
        return try {
            db.collection("rewards").document(rewardId).delete().await()
            writeAuditLog("DELETE_REWARD", "reward", rewardId, "Deleted reward item")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "rewards/$rewardId")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 6. Task Management
    // ------------------------------------------------------------------
    suspend fun saveTask(task: TaskItem): Result<Unit> {
        return try {
            val isNew = task.id.isBlank()
            val docRef = if (isNew) db.collection("tasks").document() else db.collection("tasks").document(task.id)
            val fields = mutableMapOf<String, Any>(
                "title" to task.title.trim().take(100),
                "description" to task.description.trim().take(300),
                "category" to task.category,
                "rewardCoins" to task.rewardCoins.coerceIn(1L, 500L),
                "actionLabel" to task.actionLabel.trim().ifBlank { "Claim" }.take(40),
                "active" to task.active,
                "maxCompletionsPerUser" to task.maxCompletionsPerUser.coerceIn(1, 100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                docRef.update(fields).await()
            }
            writeAuditLog(if (isNew) "CREATE_TASK" else "UPDATE_TASK", "task", docRef.id, task.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tasks/${task.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        return try {
            db.collection("tasks").document(taskId).delete().await()
            writeAuditLog("DELETE_TASK", "task", taskId, "Deleted task")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tasks/$taskId")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 7. Leaderboard Management (Exclude / Reset / Fraud Mitigation)
    // ------------------------------------------------------------------
    suspend fun setLeaderboardExcluded(period: LeaderboardPeriod, entryId: String, excluded: Boolean): Result<Unit> {
        return try {
            db.collection(period.collectionName).document(entryId).update(
                mapOf(
                    "excluded" to excluded,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                if (excluded) "EXCLUDE_LEADERBOARD" else "RESTORE_LEADERBOARD",
                period.collectionName,
                entryId,
                "Set excluded=$excluded"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${period.collectionName}/$entryId")
            Result.failure(e)
        }
    }

    suspend fun resetPeriodicLeaderboard(period: LeaderboardPeriod): Result<Int> {
        return try {
            val key = period.currentPeriodKey()
            val snap = db.collection(period.collectionName).whereEqualTo("periodKey", key).get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            writeAuditLog("RESET_LEADERBOARD", period.collectionName, key, "Cleared ${snap.size()} entries")
            Result.success(snap.size())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, period.collectionName)
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 8. Referral Fraud Flagging
    // ------------------------------------------------------------------
    suspend fun setReferralStatus(referralId: String, status: String): Result<Unit> {
        return try {
            db.collection("referrals").document(referralId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("UPDATE_REFERRAL", "referral", referralId, "Status=$status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "referrals/$referralId")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 9. Notification & Announcement Management
    // ------------------------------------------------------------------
    suspend fun sendNotification(targetUserId: String, title: String, message: String, category: String): Result<Unit> {
        val cleanTarget = targetUserId.trim().ifBlank { "ALL" }
        val cleanTitle = title.trim().take(100)
        val cleanMsg = message.trim().take(500)
        if (cleanTitle.isEmpty() || cleanMsg.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title and message cannot be empty."))
        }
        return try {
            val docRef = db.collection("notifications").document()
            docRef.set(
                mapOf(
                    "targetUserId" to cleanTarget,
                    "title" to cleanTitle,
                    "message" to cleanMsg,
                    "category" to category,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("SEND_NOTIFICATION", "notification", docRef.id, "Target=$cleanTarget | $cleanTitle")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // 10. Global App Settings & Emergency Controls
    // ------------------------------------------------------------------
    suspend fun updateAdminSettings(settings: AdminSettings): Result<Unit> {
        val docRef = db.collection("admin_settings").document("app_config")
        return try {
            val fields = mutableMapOf<String, Any>(
                "maintenanceMode" to settings.maintenanceMode,
                "maintenanceMessage" to settings.maintenanceMessage.take(300),
                "spinEnabled" to settings.spinEnabled,
                "checkinEnabled" to settings.checkinEnabled,
                "referralsEnabled" to settings.referralsEnabled,
                "tasksEnabled" to settings.tasksEnabled,
                "redeemEnabled" to settings.redeemEnabled,
                "referralRewardCoins" to settings.referralRewardCoins.coerceIn(0L, 500L),
                "dailyCheckinBaseCoins" to settings.dailyCheckinBaseCoins.coerceIn(1L, 200L),
                "appVersion" to settings.appVersion.ifBlank { "1.0.0" }.take(24),
                "announcementBanner" to settings.announcementBanner.take(300),
                "emergencyStop" to settings.emergencyStop,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (docRef.get().await().exists()) {
                docRef.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            writeAuditLog(
                "UPDATE_APP_SETTINGS",
                "admin_settings",
                "app_config",
                "maintenance=${settings.maintenanceMode}, emergencyStop=${settings.emergencyStop}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_settings/app_config")
            Result.failure(e)
        }
    }
}
