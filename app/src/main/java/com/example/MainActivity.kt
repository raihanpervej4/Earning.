package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdminRepository
import com.example.data.FFRewardsRepository
import com.example.data.UiState
import com.example.data.Wallet
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.ui.components.AnimatedGamingBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralScreen
import com.example.ui.screens.RewardsStoreScreen
import com.example.ui.screens.SpinScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.FFRewardsTheme
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FFRewardsTheme {
                FFRewardsAppRoot()
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    SPIN("Spin", Icons.Filled.Casino),
    LEADERBOARD("Winners", Icons.Filled.EmojiEvents),
    REWARDS("Rewards", Icons.Filled.Redeem),
    PROFILE("Profile", Icons.Filled.Person)
}

private enum class SecondaryScreen {
    NONE, WALLET, REDEEM_HISTORY, CHECKIN, REFERRAL, TASKS, NOTIFICATIONS, ADMIN
}

@Composable
private fun FFRewardsAppRoot() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }
    if (!isFirebaseReady) {
        AnimatedGamingBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard(accentBorder = GlassBorderGold) {
                    Text(
                        text = "Firebase Config Required",
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldenYellow,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "This APK was built without app/google-services.json. Add GOOGLE_SERVICES_JSON in GitHub Actions Secrets (or download the pre-configured APK from AI Studio) to enable Sign-In and Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
        return
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        // Key composition and ViewModel by uid so signing out or switching accounts disposes listeners cleanly
        key(user.uid) {
            AuthenticatedFFRewardsShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedFFRewardsShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(FFRewardsRepository(db), currentUserId)
            }
        }
    )

    val userState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val walletState by mainViewModel.wallet.collectAsStateWithLifecycle()
    val spinConfig by mainViewModel.spinConfig.collectAsStateWithLifecycle()
    val settings by mainViewModel.adminSettings.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val transactionsState by mainViewModel.transactions.collectAsStateWithLifecycle()
    val spinHistoryState by mainViewModel.spinHistory.collectAsStateWithLifecycle()
    val checkinsState by mainViewModel.dailyCheckins.collectAsStateWithLifecycle()
    val referralsState by mainViewModel.referrals.collectAsStateWithLifecycle()
    val tasksState by mainViewModel.activeTasks.collectAsStateWithLifecycle()
    val completionsState by mainViewModel.taskCompletions.collectAsStateWithLifecycle()
    val rewardsState by mainViewModel.availableRewards.collectAsStateWithLifecycle()
    val redeemsState by mainViewModel.redeemRequests.collectAsStateWithLifecycle()
    val leaderboardState by mainViewModel.leaderboard.collectAsStateWithLifecycle()
    val selectedPeriod by mainViewModel.selectedLeaderboardPeriod.collectAsStateWithLifecycle()
    val topPreview by mainViewModel.allTimeTopPreview.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notifications.collectAsStateWithLifecycle()
    val midnightCountdown by mainViewModel.midnightCountdown.collectAsStateWithLifecycle()
    val actionBusy by mainViewModel.actionLoading.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()

    val user = (userState as? UiState.Success)?.data
    val wallet = (walletState as? UiState.Success)?.data ?: Wallet(userId = currentUserId)
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val spinHistory = (spinHistoryState as? UiState.Success)?.data.orEmpty()
    val checkins = (checkinsState as? UiState.Success)?.data.orEmpty()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val completions = (completionsState as? UiState.Success)?.data.orEmpty()
    val rewards = (rewardsState as? UiState.Success)?.data.orEmpty()
    val redeems = (redeemsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var secondaryScreen by remember { mutableStateOf(SecondaryScreen.NONE) }
    var walletInitialTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearMessage()
        }
    }

    // Handle system Back button inside secondary sub-screens
    BackHandler(enabled = secondaryScreen != SecondaryScreen.NONE) {
        secondaryScreen = SecondaryScreen.NONE
    }

    // Maintenance Mode gate (Admins bypass so they can manage settings!)
    if (settings.maintenanceMode && !isAdmin) {
        BlockingNoticeScreen(
            icon = Icons.Filled.Build,
            title = stringResource(R.string.maintenance_title),
            message = settings.maintenanceMessage,
            onSignOut = { signOutUser(credentialManager, scope) }
        )
        return
    }

    // Blocked Account gate
    if (user?.blocked == true && !isAdmin) {
        BlockingNoticeScreen(
            icon = Icons.Filled.Block,
            title = stringResource(R.string.blocked_account_title),
            message = stringResource(R.string.blocked_account_message),
            onSignOut = { signOutUser(credentialManager, scope) }
        )
        return
    }

    AnimatedGamingBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianSurface,
                        contentColor = GoldenYellow,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            },
            bottomBar = {
                if (secondaryScreen == SecondaryScreen.NONE) {
                    LiquidGlassBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                if (secondaryScreen != SecondaryScreen.NONE) {
                    when (secondaryScreen) {
                        SecondaryScreen.WALLET, SecondaryScreen.REDEEM_HISTORY -> {
                            WalletScreen(
                                wallet = wallet,
                                transactions = transactions,
                                spinHistory = spinHistory,
                                checkins = checkins,
                                referrals = referrals,
                                redeemRequests = redeems,
                                initialTab = if (secondaryScreen == SecondaryScreen.REDEEM_HISTORY) 4 else walletInitialTab,
                                onBack = { secondaryScreen = SecondaryScreen.NONE }
                            )
                        }
                        SecondaryScreen.CHECKIN -> {
                            CheckInScreen(
                                user = user,
                                settings = settings,
                                checkins = checkins,
                                isBusy = actionBusy,
                                onClaimCheckIn = { mainViewModel.claimDailyCheckin() },
                                onBack = { secondaryScreen = SecondaryScreen.NONE }
                            )
                        }
                        SecondaryScreen.REFERRAL -> {
                            ReferralScreen(
                                user = user,
                                settings = settings,
                                referrals = referrals,
                                isBusy = actionBusy,
                                onClaimCode = { mainViewModel.claimReferralCode(it) },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onBack = { secondaryScreen = SecondaryScreen.NONE }
                            )
                        }
                        SecondaryScreen.TASKS -> {
                            TasksScreen(
                                tasks = tasks,
                                completions = completions,
                                settings = settings,
                                isBusy = actionBusy,
                                onCompleteTask = { mainViewModel.completeTask(it) },
                                onBack = { secondaryScreen = SecondaryScreen.NONE }
                            )
                        }
                        SecondaryScreen.NOTIFICATIONS -> {
                            NotificationsScreen(
                                notifications = notifications,
                                onMarkRead = { mainViewModel.markNotificationRead(it) },
                                onBack = { secondaryScreen = SecondaryScreen.NONE }
                            )
                        }
                        SecondaryScreen.ADMIN -> {
                            if (isAdmin) {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_$currentUserId",
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val databaseId = app.getString(R.string.firestore_database_id)
                                            val db = FirebaseFirestore.getInstance(databaseId)
                                            AdminViewModel(AdminRepository(db))
                                        }
                                    }
                                )
                                AdminPanelScreen(
                                    adminViewModel = adminViewModel,
                                    spinConfig = spinConfig,
                                    adminSettings = settings,
                                    onBack = { secondaryScreen = SecondaryScreen.NONE }
                                )
                            } else {
                                secondaryScreen = SecondaryScreen.NONE
                            }
                        }
                        SecondaryScreen.NONE -> Unit
                    }
                } else {
                    Crossfade(targetState = currentTab, label = "main_tabs") { tab ->
                        when (tab) {
                            MainTab.HOME -> HomeScreen(
                                user = user,
                                wallet = wallet,
                                spinConfig = spinConfig,
                                settings = settings,
                                featuredRewards = rewards.filter { it.featured }.ifEmpty { rewards },
                                topWinnersPreview = topPreview,
                                notifications = notifications,
                                isAdmin = isAdmin,
                                midnightCountdown = midnightCountdown,
                                onNavigateSpin = { currentTab = MainTab.SPIN },
                                onNavigateCheckIn = { secondaryScreen = SecondaryScreen.CHECKIN },
                                onNavigateReferral = { secondaryScreen = SecondaryScreen.REFERRAL },
                                onNavigateTasks = { secondaryScreen = SecondaryScreen.TASKS },
                                onNavigateWallet = {
                                    walletInitialTab = 0
                                    secondaryScreen = SecondaryScreen.WALLET
                                },
                                onNavigateRewards = { currentTab = MainTab.REWARDS },
                                onNavigateLeaderboard = { currentTab = MainTab.LEADERBOARD },
                                onNavigateNotifications = { secondaryScreen = SecondaryScreen.NOTIFICATIONS },
                                onNavigateAdmin = { if (isAdmin) secondaryScreen = SecondaryScreen.ADMIN }
                            )
                            MainTab.SPIN -> SpinScreen(
                                user = user,
                                spinConfig = spinConfig,
                                settings = settings,
                                spinHistory = spinHistory,
                                midnightCountdown = midnightCountdown,
                                isRequestInFlight = actionBusy,
                                onExecuteSpin = { cb -> mainViewModel.executeDailySpin(cb) }
                            )
                            MainTab.LEADERBOARD -> LeaderboardScreen(
                                selectedPeriod = selectedPeriod,
                                leaderboardState = leaderboardState,
                                currentUserId = currentUserId,
                                currentUser = user,
                                wallet = wallet,
                                onSelectPeriod = { mainViewModel.selectLeaderboardPeriod(it) }
                            )
                            MainTab.REWARDS -> RewardsStoreScreen(
                                rewards = rewards,
                                wallet = wallet,
                                user = user,
                                isBusy = actionBusy,
                                onRedeem = { reward, target, onDone ->
                                    mainViewModel.submitRedeemRequest(reward, target, onDone)
                                },
                                onOpenRedeemHistory = { secondaryScreen = SecondaryScreen.REDEEM_HISTORY }
                            )
                            MainTab.PROFILE -> ProfileScreen(
                                user = user,
                                wallet = wallet,
                                settings = settings,
                                isAdmin = isAdmin,
                                isBusy = actionBusy,
                                onUpdateProfile = { name, ffUid -> mainViewModel.updateProfile(name, ffUid) },
                                onOpenWallet = {
                                    walletInitialTab = 0
                                    secondaryScreen = SecondaryScreen.WALLET
                                },
                                onOpenRedeemHistory = { secondaryScreen = SecondaryScreen.REDEEM_HISTORY },
                                onOpenCheckIn = { secondaryScreen = SecondaryScreen.CHECKIN },
                                onOpenReferral = { secondaryScreen = SecondaryScreen.REFERRAL },
                                onOpenTasks = { secondaryScreen = SecondaryScreen.TASKS },
                                onOpenNotifications = { secondaryScreen = SecondaryScreen.NOTIFICATIONS },
                                onOpenAdminPanel = { if (isAdmin) secondaryScreen = SecondaryScreen.ADMIN },
                                onSignOut = { signOutUser(credentialManager, scope) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassBottomNavBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xEB151826), Color(0xF01B1D2E), Color(0xEB151826))
                    )
                )
                .border(1.2.dp, GlassBorderGold, RoundedCornerShape(24.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val active = tab == currentTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (active) Brush.verticalGradient(listOf(NeonOrange, GoldenAmber))
                            else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 8.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (active) DeepBlack else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) DeepBlack else TextMuted,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockingNoticeScreen(
    icon: ImageVector,
    title: String,
    message: String,
    onSignOut: () -> Unit
) {
    AnimatedGamingBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(accentBorder = CrimsonError) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = null, tint = GoldenYellow, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = GoldenYellow, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    NeonGradientButton(text = "SIGN OUT", onClick = onSignOut, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
