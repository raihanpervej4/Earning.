package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminDashboardStats
import com.example.data.AdminRepository
import com.example.data.AdminSettings
import com.example.data.AuditLog
import com.example.data.CoinTransaction
import com.example.data.IstTimeHelper
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardPeriod
import com.example.data.OperationType
import com.example.data.RedeemRequest
import com.example.data.ReferralRecord
import com.example.data.RewardItem
import com.example.data.SpinConfig
import com.example.data.SpinRecord
import com.example.data.SpinSegment
import com.example.data.TaskItem
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.handleFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val adminRepository: AdminRepository
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _adminLeaderboardPeriod = MutableStateFlow(LeaderboardPeriod.ALL_TIME)
    val adminLeaderboardPeriod: StateFlow<LeaderboardPeriod> = _adminLeaderboardPeriod.asStateFlow()

    val users: StateFlow<List<UserProfile>> = adminRepository.observeAllUsers().safeListState("users")
    val wallets: StateFlow<List<Wallet>> = adminRepository.observeAllWallets().safeListState("wallets")
    val redeemRequests: StateFlow<List<RedeemRequest>> = adminRepository.observeAllRedeemRequests().safeListState("redeem_requests")
    val rewards: StateFlow<List<RewardItem>> = adminRepository.observeAllRewards().safeListState("rewards")
    val tasks: StateFlow<List<TaskItem>> = adminRepository.observeAllTasks().safeListState("tasks")
    val referrals: StateFlow<List<ReferralRecord>> = adminRepository.observeAllReferrals().safeListState("referrals")
    val spins: StateFlow<List<SpinRecord>> = adminRepository.observeAllSpins().safeListState("spin_history")
    val transactions: StateFlow<List<CoinTransaction>> = adminRepository.observeAllTransactions().safeListState("transactions")
    val auditLogs: StateFlow<List<AuditLog>> = adminRepository.observeAuditLogs().safeListState("audit_logs")

    val adminLeaderboard: StateFlow<List<LeaderboardEntry>> =
        _adminLeaderboardPeriod
            .flatMapLatest { period ->
                adminRepository.observeAdminLeaderboard(period)
                    .catch { err ->
                        val fErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fErr == null && err is CancellationException) throw err
                        handleFirestoreError(fErr ?: err, OperationType.LIST, period.collectionName)
                        emit(emptyList())
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val dashboardStats: StateFlow<AdminDashboardStats> = combine(
        users, wallets, spins, redeemRequests
    ) { userList, walletList, spinList, redeemList ->
        val today = IstTimeHelper.todayIst()
        val activeCount = userList.count {
            !it.blocked && (it.lastSpinDateIst == today || it.lastCheckinDateIst == today)
        }
        AdminDashboardStats(
            totalUsers = userList.size,
            activeUsers = activeCount,
            totalSpins = spinList.size,
            totalCoinsIssued = walletList.sumOf { it.totalEarned },
            totalRedeemedCoins = walletList.sumOf { it.totalRedeemed },
            pendingRedeems = redeemList.count { it.status == "PENDING" || it.status == "APPROVED" },
            completedRedeems = redeemList.count { it.status == "COMPLETED" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    fun selectAdminLeaderboardPeriod(period: LeaderboardPeriod) {
        _adminLeaderboardPeriod.value = period
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun initializeDefaultPlatformData() = runAdminAction("Default catalog, tasks, spin config & settings initialized.") {
        adminRepository.initializeDefaultPlatformData()
    }

    fun setUserBlocked(uid: String, blocked: Boolean) =
        runAdminAction(if (blocked) "User blocked." else "User unblocked.") {
            adminRepository.setUserBlocked(uid, blocked)
        }

    fun adjustUserCoins(uid: String, delta: Long, reason: String) =
        runAdminAction("Wallet adjusted by ${if (delta > 0) "+$delta" else "$delta"} coins (Audit logged).") {
            adminRepository.adjustUserCoins(uid, delta, reason)
        }

    fun updateSpinConfig(dailyLimit: Int, enabled: Boolean, segments: List<SpinSegment>) =
        runAdminAction("Spin wheel configuration saved.") {
            adminRepository.updateSpinConfig(dailyLimit, enabled, segments)
        }

    fun processRedeem(request: RedeemRequest, newStatus: String, note: String) =
        runAdminAction("Redeem ${request.requestCode} marked $newStatus.") {
            adminRepository.processRedeemRequest(request, newStatus, note)
        }

    fun saveReward(reward: RewardItem) = runAdminAction("Reward saved.") {
        adminRepository.saveReward(reward)
    }

    fun deleteReward(rewardId: String) = runAdminAction("Reward removed.") {
        adminRepository.deleteReward(rewardId)
    }

    fun saveTask(task: TaskItem) = runAdminAction("Task saved.") {
        adminRepository.saveTask(task)
    }

    fun deleteTask(taskId: String) = runAdminAction("Task deleted.") {
        adminRepository.deleteTask(taskId)
    }

    fun setLeaderboardExcluded(period: LeaderboardPeriod, entryId: String, excluded: Boolean) =
        runAdminAction(if (excluded) "User excluded from leaderboard." else "User restored to leaderboard.") {
            adminRepository.setLeaderboardExcluded(period, entryId, excluded)
        }

    fun resetPeriodicLeaderboard(period: LeaderboardPeriod) {
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepository.resetPeriodicLeaderboard(period)
            _busy.value = false
            res.onSuccess { count ->
                _statusMessage.value = "Reset ${period.label} leaderboard ($count entries cleared)."
            }.onFailure {
                _statusMessage.value = it.message ?: "Reset failed."
            }
        }
    }

    fun setReferralStatus(referralId: String, status: String) =
        runAdminAction("Referral updated to $status.") {
            adminRepository.setReferralStatus(referralId, status)
        }

    fun sendNotification(targetUserId: String, title: String, message: String, category: String) =
        runAdminAction("Notification dispatched.") {
            adminRepository.sendNotification(targetUserId, title, message, category)
        }

    fun updateAdminSettings(settings: AdminSettings) =
        runAdminAction("App settings saved.") {
            adminRepository.updateAdminSettings(settings)
        }

    private fun runAdminAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            val res = block()
            _busy.value = false
            res.onSuccess { _statusMessage.value = successMsg }
                .onFailure { _statusMessage.value = it.message ?: "Action failed." }
        }
    }

    private fun <T> Flow<List<T>>.safeListState(path: String): StateFlow<List<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
}
