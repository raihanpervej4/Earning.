package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminSettings
import com.example.data.CoinTransaction
import com.example.data.DailyCheckin
import com.example.data.FFRewardsRepository
import com.example.data.IstTimeHelper
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardPeriod
import com.example.data.NotificationItem
import com.example.data.RedeemRequest
import com.example.data.ReferralRecord
import com.example.data.RewardItem
import com.example.data.SpinConfig
import com.example.data.SpinOutcome
import com.example.data.SpinRecord
import com.example.data.TaskCompletion
import com.example.data.TaskItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.handleFirestoreError
import com.example.data.OperationType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: FFRewardsRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _selectedLeaderboardPeriod = MutableStateFlow(LeaderboardPeriod.DAILY)
    val selectedLeaderboardPeriod: StateFlow<LeaderboardPeriod> = _selectedLeaderboardPeriod.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _actionLoading = MutableStateFlow(false)
    val actionLoading: StateFlow<Boolean> = _actionLoading.asStateFlow()

    private val _midnightCountdown = MutableStateFlow(
        IstTimeHelper.formatCountdown(IstTimeHelper.millisUntilMidnightIst())
    )
    val midnightCountdown: StateFlow<String> = _midnightCountdown.asStateFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .asUiState("users/$currentUserId")

    val wallet: StateFlow<UiState<Wallet>> =
        repository.observeWallet(currentUserId)
            .asUiState("wallets/$currentUserId")

    val spinConfig: StateFlow<SpinConfig> =
        repository.observeSpinConfig()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SpinConfig())

    val adminSettings: StateFlow<AdminSettings> =
        repository.observeAdminSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminSettings())

    val transactions: StateFlow<UiState<List<CoinTransaction>>> =
        repository.observeTransactions(currentUserId)
            .asUiState("transactions")

    val spinHistory: StateFlow<UiState<List<SpinRecord>>> =
        repository.observeSpinHistory(currentUserId)
            .asUiState("spin_history")

    val dailyCheckins: StateFlow<UiState<List<DailyCheckin>>> =
        repository.observeDailyCheckins(currentUserId)
            .asUiState("daily_checkins")

    val referrals: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeReferrals(currentUserId)
            .asUiState("referrals")

    val activeTasks: StateFlow<UiState<List<TaskItem>>> =
        repository.observeActiveTasks()
            .asUiState("tasks")

    val taskCompletions: StateFlow<UiState<List<TaskCompletion>>> =
        repository.observeTaskCompletions(currentUserId)
            .asUiState("task_completions")

    val availableRewards: StateFlow<UiState<List<RewardItem>>> =
        repository.observeAvailableRewards()
            .asUiState("rewards")

    val redeemRequests: StateFlow<UiState<List<RedeemRequest>>> =
        repository.observeRedeemRequests(currentUserId)
            .asUiState("redeem_requests")

    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> =
        _selectedLeaderboardPeriod
            .flatMapLatest { period ->
                repository.observeLeaderboard(period)
                    .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        handleFirestoreError(rootError, OperationType.LIST, period.collectionName)
                        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load leaderboard"))
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allTimeTopPreview: StateFlow<List<LeaderboardEntry>> =
        repository.observeLeaderboard(LeaderboardPeriod.ALL_TIME)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId)
            .asUiState("notifications")

    init {
        initializeUserAndAdminRole()
        startIstMidnightClock()
    }

    private fun initializeUserAndAdminRole() {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser ?: return@launch
            if (user.uid != currentUserId) return@launch
            repository.ensureUserInitialized(user).onFailure { err ->
                Log.w(TAG, "Profile init issue: ${err.message}")
            }
            _isAdmin.value = repository.checkIsAdmin(user)
        }
    }

    private fun startIstMidnightClock() {
        viewModelScope.launch {
            while (true) {
                _midnightCountdown.value = IstTimeHelper.formatCountdown(IstTimeHelper.millisUntilMidnightIst())
                delay(1000L)
            }
        }
    }

    fun selectLeaderboardPeriod(period: LeaderboardPeriod) {
        _selectedLeaderboardPeriod.value = period
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun executeDailySpin(onResult: (Result<SpinOutcome>) -> Unit) {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.executeDailySpin(spinConfig.value, adminSettings.value)
            _actionLoading.value = false
            result.onFailure { _actionMessage.value = it.message ?: "Unable to complete spin." }
            onResult(result)
        }
    }

    fun claimDailyCheckin() {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.claimDailyCheckin(adminSettings.value)
            _actionLoading.value = false
            result.onSuccess { checkin ->
                _actionMessage.value = "Day ${checkin.streakDay} Check-In Claimed! +${checkin.coinsAwarded} Verified Coins"
            }.onFailure {
                _actionMessage.value = it.message ?: "Check-in failed."
            }
        }
    }

    fun claimReferralCode(code: String) {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.claimReferralCode(code, adminSettings.value)
            _actionLoading.value = false
            result.onSuccess { bonus ->
                _actionMessage.value = "Referral verified! +$bonus Coins credited to your wallet."
            }.onFailure {
                _actionMessage.value = it.message ?: "Could not apply referral code."
            }
        }
    }

    fun completeTask(task: TaskItem) {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.completeTask(task, adminSettings.value)
            _actionLoading.value = false
            result.onSuccess { coins ->
                _actionMessage.value = "Task verified! +$coins Coins earned."
            }.onFailure {
                _actionMessage.value = it.message ?: "Task could not be completed."
            }
        }
    }

    fun submitRedeemRequest(reward: RewardItem, deliveryTarget: String, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.submitRedeemRequest(reward, deliveryTarget, adminSettings.value)
            _actionLoading.value = false
            result.onSuccess { code ->
                _actionMessage.value = "Redeem Request $code submitted! Coins reserved pending admin fulfillment."
                onSuccess(code)
            }.onFailure {
                _actionMessage.value = it.message ?: "Redemption failed."
            }
        }
    }

    fun updateProfile(displayName: String, ffUid: String?) {
        viewModelScope.launch {
            _actionLoading.value = true
            val result = repository.updateUserProfile(displayName, ffUid)
            _actionLoading.value = false
            result.onSuccess {
                _actionMessage.value = "Profile saved successfully."
            }.onFailure {
                _actionMessage.value = it.message ?: "Failed to update profile."
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    private fun <T> Flow<T>.asUiState(path: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                if (Firebase.auth.currentUser?.uid == currentUserId) {
                    handleFirestoreError(rootError, OperationType.LIST, path)
                }
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "MainViewModel"
    }
}
