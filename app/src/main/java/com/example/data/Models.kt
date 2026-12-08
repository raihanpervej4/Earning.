package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val referralCode: String = "",
    val referredBy: String? = null,
    val ffUid: String? = null,
    val blocked: Boolean = false,
    val spinsUsedToday: Int = 0,
    val lastSpinDateIst: String = "",
    val checkinStreak: Int = 0,
    val lastCheckinDateIst: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val availableCoins: Long = 0L,
    val totalEarned: Long = 0L,
    val totalRedeemed: Long = 0L,
    val pendingCoins: Long = 0L,
    val todayEarned: Long = 0L,
    val todayDateIst: String = "",
    val verifiedWinCoins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "SPIN",
    val amount: Long = 0L,
    val verifiedForLeaderboard: Boolean = false,
    val reversed: Boolean = false,
    val status: String = "COMPLETED",
    val referenceId: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpinSegment(
    val label: String = "",
    val coins: Long = 0L,
    val weight: Int = 10,
    val colorHex: String = "#FF6A00",
    val special: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class SpinConfig(
    @DocumentId val id: String = "",
    val dailySpinLimit: Int = 3,
    val enabled: Boolean = true,
    val segments: List<SpinSegment> = defaultSpinSegments(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun defaultSpinSegments(): List<SpinSegment> = listOf(
    SpinSegment(label = "5 Coins", coins = 5L, weight = 34, colorHex = "#1E2235", special = false),
    SpinSegment(label = "10 Coins", coins = 10L, weight = 28, colorHex = "#FF6A00", special = false),
    SpinSegment(label = "20 Coins", coins = 20L, weight = 18, colorHex = "#191C2C", special = false),
    SpinSegment(label = "50 Coins", coins = 50L, weight = 10, colorHex = "#D94A00", special = false),
    SpinSegment(label = "100 Coins", coins = 100L, weight = 6, colorHex = "#252940", special = false),
    SpinSegment(label = "Special Bonus", coins = 150L, weight = 4, colorHex = "#FFB300", special = true)
)

@Keep
@IgnoreExtraProperties
data class SpinRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIst: String = "",
    val spinIndex: Int = 1,
    val rewardLabel: String = "",
    val coinsWon: Long = 0L,
    val special: Boolean = false,
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyCheckin(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIst: String = "",
    val streakDay: Int = 1,
    val coinsAwarded: Long = 0L,
    val bonusAwarded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerId: String = "",
    val referredUserId: String = "",
    val referredUserName: String = "",
    val referralCode: String = "",
    val rewardCoins: Long = 0L,
    val status: String = "VERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "DAILY",
    val rewardCoins: Long = 0L,
    val actionLabel: String = "Claim",
    val active: Boolean = true,
    val maxCompletionsPerUser: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val coinsAwarded: Long = 0L,
    val dateIst: String = "",
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = "FREE_FIRE",
    val subcategory: String = "DIAMONDS",
    val requiredCoins: Long = 1000L,
    val imageKey: String = "diamonds",
    val available: Boolean = true,
    val stockCount: Int = 50,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RedeemRequest(
    @DocumentId val id: String = "",
    val requestCode: String = "",
    val userId: String = "",
    val userName: String = "",
    val rewardId: String = "",
    val rewardTitle: String = "",
    val rewardCategory: String = "FREE_FIRE",
    val coinsSpent: Long = 0L,
    val deliveryTarget: String = "",
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodKey: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val verifiedCoinsWon: Long = 0L,
    val excluded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class LeaderboardPeriod(val label: String, val collectionName: String) {
    DAILY("Daily", "leaderboard_daily"),
    WEEKLY("Weekly", "leaderboard_weekly"),
    MONTHLY("Monthly", "leaderboard_monthly"),
    ALL_TIME("All-Time", "leaderboard_all_time");

    fun currentPeriodKey(): String = when (this) {
        DAILY -> IstTimeHelper.todayIst()
        WEEKLY -> IstTimeHelper.weekKeyIst()
        MONTHLY -> IstTimeHelper.monthKeyIst()
        ALL_TIME -> "ALL_TIME"
    }
}

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "FF Rewards is undergoing scheduled maintenance. Please check back shortly.",
    val spinEnabled: Boolean = true,
    val checkinEnabled: Boolean = true,
    val referralsEnabled: Boolean = true,
    val tasksEnabled: Boolean = true,
    val redeemEnabled: Boolean = true,
    val referralRewardCoins: Long = 50L,
    val dailyCheckinBaseCoins: Long = 10L,
    val appVersion: String = "1.0.0",
    val announcementBanner: String = "Welcome to FF Rewards! Complete daily spins, check-ins & tasks to climb Top Winners.",
    val emergencyStop: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val targetUserId: String = "ALL",
    val title: String = "",
    val message: String = "",
    val category: String = "ANNOUNCEMENT",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SpinOutcome(
    val segmentIndex: Int,
    val segment: SpinSegment,
    val spinIndex: Int,
    val remainingSpins: Int
)

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val totalSpins: Int = 0,
    val totalCoinsIssued: Long = 0L,
    val totalRedeemedCoins: Long = 0L,
    val pendingRedeems: Int = 0,
    val completedRedeems: Int = 0
)
