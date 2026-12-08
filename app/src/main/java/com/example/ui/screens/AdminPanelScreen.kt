package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminSettings
import com.example.data.IstTimeHelper
import com.example.data.RedeemRequest
import com.example.data.SpinConfig
import com.example.data.SpinSegment
import com.example.data.UserProfile
import com.example.data.defaultSpinSegments
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusChip
import com.example.ui.components.formatNumber
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AdminViewModel

@Composable
fun AdminPanelScreen(
    adminViewModel: AdminViewModel,
    spinConfig: SpinConfig,
    adminSettings: AdminSettings,
    onBack: () -> Unit
) {
    val stats by adminViewModel.dashboardStats.collectAsStateWithLifecycle()
    val users by adminViewModel.users.collectAsStateWithLifecycle()
    val wallets by adminViewModel.wallets.collectAsStateWithLifecycle()
    val redeems by adminViewModel.redeemRequests.collectAsStateWithLifecycle()
    val rewards by adminViewModel.rewards.collectAsStateWithLifecycle()
    val tasks by adminViewModel.tasks.collectAsStateWithLifecycle()
    val referrals by adminViewModel.referrals.collectAsStateWithLifecycle()
    val leaderboard by adminViewModel.adminLeaderboard.collectAsStateWithLifecycle()
    val selectedLbPeriod by adminViewModel.adminLeaderboardPeriod.collectAsStateWithLifecycle()
    val auditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val busy by adminViewModel.busy.collectAsStateWithLifecycle()
    val statusMsg by adminViewModel.statusMessage.collectAsStateWithLifecycle()

    val sections = listOf(
        "Overview", "Users & Coins", "Spins", "Redeems",
        "Rewards", "Tasks", "Leaderboard", "Referrals", "Notify", "Settings"
    )
    var selectedSection by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Admin Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("ADMIN COMMAND CENTER", style = MaterialTheme.typography.headlineSmall, color = GoldenYellow)
                Text("Verified Firebase Admin Authorization", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
            }
            StatusChip(status = "LIVE")
        }

        if (statusMsg != null) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                cornerRadius = 14.dp,
                accentBorder = GoldenYellow,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = { adminViewModel.clearMessage() }
            ) {
                Text(statusMsg ?: "", style = MaterialTheme.typography.bodySmall, color = GoldenYellow)
            }
        }

        // Scrollable Admin Module Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sections.indices.toList()) { idx ->
                val active = selectedSection == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(NeonOrange, GoldenAmber))
                            else Brush.horizontalGradient(listOf(ObsidianCard, ObsidianCard))
                        )
                        .border(1.dp, if (active) GlassBorderGold else GlassBorderLight, RoundedCornerShape(12.dp))
                        .clickable { selectedSection = idx }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("admin_tab_$idx")
                ) {
                    Text(
                        text = sections[idx],
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) DeepBlack else TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Active Admin Section Content
        when (selectedSection) {
            0 -> AdminOverviewTab(
                stats = stats,
                topWinners = leaderboard.take(5),
                busy = busy,
                onInitializeDefaults = { adminViewModel.initializeDefaultPlatformData() }
            )
            1 -> AdminUsersAndCoinsTab(
                users = users,
                walletsByUid = wallets.associateBy { it.userId },
                busy = busy,
                onToggleBlock = { uid, block -> adminViewModel.setUserBlocked(uid, block) },
                onAdjustCoins = { uid, delta, reason -> adminViewModel.adjustUserCoins(uid, delta, reason) }
            )
            2 -> AdminSpinConfigTab(
                config = spinConfig,
                busy = busy,
                onSave = { limit, enabled, segments -> adminViewModel.updateSpinConfig(limit, enabled, segments) }
            )
            3 -> AdminRedeemManagementTab(
                requests = redeems,
                busy = busy,
                onProcess = { req, status, note -> adminViewModel.processRedeem(req, status, note) }
            )
            4 -> AdminRewardsTab(
                rewards = rewards,
                busy = busy,
                onSaveReward = { adminViewModel.saveReward(it) },
                onDeleteReward = { adminViewModel.deleteReward(it) }
            )
            5 -> AdminTasksTab(
                tasks = tasks,
                busy = busy,
                onSaveTask = { adminViewModel.saveTask(it) },
                onDeleteTask = { adminViewModel.deleteTask(it) }
            )
            6 -> AdminLeaderboardTab(
                selectedPeriod = selectedLbPeriod,
                entries = leaderboard,
                busy = busy,
                onSelectPeriod = { adminViewModel.selectAdminLeaderboardPeriod(it) },
                onToggleExclude = { entryId, ex -> adminViewModel.setLeaderboardExcluded(selectedLbPeriod, entryId, ex) },
                onResetPeriod = { adminViewModel.resetPeriodicLeaderboard(selectedLbPeriod) }
            )
            7 -> AdminReferralsTab(
                referrals = referrals,
                settings = adminSettings,
                busy = busy,
                onSetStatus = { id, status -> adminViewModel.setReferralStatus(id, status) },
                onUpdateRewardCoins = { coins ->
                    adminViewModel.updateAdminSettings(adminSettings.copy(referralRewardCoins = coins))
                }
            )
            8 -> AdminNotifyTab(
                busy = busy,
                onSend = { target, title, msg, cat -> adminViewModel.sendNotification(target, title, msg, cat) }
            )
            9 -> AdminSettingsAndAuditTab(
                settings = adminSettings,
                auditLogs = auditLogs,
                busy = busy,
                onSaveSettings = { adminViewModel.updateAdminSettings(it) }
            )
        }
    }
}

@Composable
private fun AdminOverviewTab(
    stats: com.example.data.AdminDashboardStats,
    topWinners: List<com.example.data.LeaderboardEntry>,
    busy: Boolean,
    onInitializeDefaults: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(accentBorder = GoldenYellow) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("QUICK LAUNCH SETUP", style = MaterialTheme.typography.labelLarge, color = GoldenYellow)
                    Text(
                        "Seed default Spin Wheel (3 spins/day), Free Fire Diamonds & Google Play Gift Cards catalog, starter Tasks, and App Settings into Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    NeonGradientButton(
                        text = "INITIALIZE DEFAULT CATALOG & CONFIG",
                        icon = Icons.Filled.RocketLaunch,
                        goldStyle = true,
                        loading = busy,
                        enabled = !busy,
                        onClick = onInitializeDefaults,
                        modifier = Modifier.fillMaxWidth().testTag("admin_init_defaults_button")
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile("Total Users", stats.totalUsers.toLong(), GoldenYellow, Modifier.weight(1f))
                AdminKpiTile("Active Today", stats.activeUsers.toLong(), EmeraldSuccess, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile("Total Spins", stats.totalSpins.toLong(), NeonOrange, Modifier.weight(1f))
                AdminKpiTile("Coins Issued", stats.totalCoinsIssued, DiamondCyan, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiTile("Redeemed Coins", stats.totalRedeemedCoins, GoldenYellow, Modifier.weight(1f))
                AdminKpiTile("Pending Redeems", stats.pendingRedeems.toLong(), CrimsonError, Modifier.weight(1f))
            }
        }
        item {
            AdminKpiTile("Completed Redeems", stats.completedRedeems.toLong(), EmeraldSuccess, Modifier.fillMaxWidth())
        }
        item {
            LiquidGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TOP VERIFIED WINNERS", style = MaterialTheme.typography.labelLarge, color = GoldenYellow)
                    if (topWinners.isEmpty()) {
                        Text("No verified leaderboard entries yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        topWinners.forEachIndexed { i, entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("#${i + 1} ${entry.displayName}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("${formatNumber(entry.verifiedCoinsWon)} Coins", style = MaterialTheme.typography.labelLarge, color = GoldenYellow)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiTile(label: String, value: Long, accent: Color, modifier: Modifier = Modifier) {
    LiquidGlassCard(modifier = modifier, cornerRadius = 18.dp, accentBorder = accent.copy(alpha = 0.5f)) {
        Column {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(Modifier.height(4.dp))
            Text(formatNumber(value), style = MaterialTheme.typography.headlineMedium, color = accent)
        }
    }
}

@Composable
private fun AdminUsersAndCoinsTab(
    users: List<UserProfile>,
    walletsByUid: Map<String, com.example.data.Wallet>,
    busy: Boolean,
    onToggleBlock: (String, Boolean) -> Unit,
    onAdjustCoins: (String, Long, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var coinDialogUser by remember { mutableStateOf<UserProfile?>(null) }
    var coinDeltaStr by remember { mutableStateOf("") }
    var coinReason by remember { mutableStateOf("") }

    val filtered = remember(users, search) {
        if (search.isBlank()) users
        else users.filter {
            it.displayName.contains(search, true) ||
                it.email.contains(search, true) ||
                it.referralCode.contains(search, true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search users by name, email, or code") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldenYellow,
                    unfocusedBorderColor = GlassBorderLight,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.id }) { u ->
            val w = walletsByUid[u.userId]
            LiquidGlassCard(accentBorder = if (u.blocked) CrimsonError else null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                "FF UID: ${u.ffUid ?: "None"} • Spins Today: ${u.spinsUsedToday}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        if (u.blocked) StatusChip("BLOCKED") else CoinPillBadge(w?.availableCoins ?: 0L, compact = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        NeonGradientButton(
                            text = "COINS",
                            icon = Icons.Filled.MonetizationOn,
                            goldStyle = true,
                            enabled = !busy,
                            onClick = {
                                coinDeltaStr = ""
                                coinReason = ""
                                coinDialogUser = u
                            },
                            modifier = Modifier.weight(1f)
                        )
                        NeonGradientButton(
                            text = if (u.blocked) "UNBLOCK" else "BLOCK",
                            icon = if (u.blocked) Icons.Filled.CheckCircle else Icons.Filled.Block,
                            enabled = !busy,
                            onClick = { onToggleBlock(u.userId, !u.blocked) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    coinDialogUser?.let { target ->
        AlertDialog(
            onDismissRequest = { coinDialogUser = null },
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Adjust Coins: ${target.displayName}", color = GoldenYellow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter positive amount to add Promotional Coins (excluded from Leaderboard) or negative amount to deduct coins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = coinDeltaStr,
                        onValueChange = { coinDeltaStr = it },
                        label = { Text("Amount (e.g. 100 or -50)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = coinReason,
                        onValueChange = { coinReason = it },
                        label = { Text("Audit Log Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val parsed = coinDeltaStr.trim().toLongOrNull()
                NeonGradientButton(
                    text = "APPLY",
                    goldStyle = true,
                    enabled = parsed != null && parsed != 0L && !busy,
                    onClick = {
                        if (parsed != null) {
                            onAdjustCoins(target.userId, parsed, coinReason)
                            coinDialogUser = null
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { coinDialogUser = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun AdminSpinConfigTab(
    config: SpinConfig,
    busy: Boolean,
    onSave: (Int, Boolean, List<SpinSegment>) -> Unit
) {
    var limitStr by remember(config.dailySpinLimit) { mutableStateOf(config.dailySpinLimit.toString()) }
    var enabled by remember(config.enabled) { mutableStateOf(config.enabled) }
    var segments by remember(config.segments) { mutableStateOf(config.segments.ifEmpty { defaultSpinSegments() }) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(accentBorder = NeonOrange) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Daily Spin & Earn", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(
                        value = limitStr,
                        onValueChange = { limitStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Daily Spin Limit per User (0–20)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        items(segments.indices.toList()) { idx ->
            val seg = segments[idx]
            LiquidGlassCard(cornerRadius = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Segment #${idx + 1}: ${seg.label}", style = MaterialTheme.typography.titleSmall, color = GoldenYellow)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = seg.coins.toString(),
                            onValueChange = { v ->
                                val parsed = v.filter { it.isDigit() }.toLongOrNull() ?: 0L
                                segments = segments.toMutableList().also { list ->
                                    list[idx] = seg.copy(
                                        coins = parsed,
                                        label = if (seg.special) "Special Bonus" else "$parsed Coins"
                                    )
                                }
                            },
                            label = { Text("Coins") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = seg.weight.toString(),
                            onValueChange = { v ->
                                val parsed = v.filter { it.isDigit() }.toIntOrNull() ?: 1
                                segments = segments.toMutableList().also { list ->
                                    list[idx] = seg.copy(weight = parsed)
                                }
                            },
                            label = { Text("Weight") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        item {
            NeonGradientButton(
                text = "SAVE SPIN CONFIGURATION",
                goldStyle = true,
                loading = busy,
                enabled = !busy,
                onClick = {
                    val limit = limitStr.toIntOrNull()?.coerceIn(0, 20) ?: 3
                    onSave(limit, enabled, segments)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AdminRedeemManagementTab(
    requests: List<RedeemRequest>,
    busy: Boolean,
    onProcess: (RedeemRequest, String, String) -> Unit
) {
    var noteDialogTarget by remember { mutableStateOf<Pair<RedeemRequest, String>?>(null) }
    var noteInput by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (requests.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = "No Redeem Requests",
                    subtitle = "Incoming user reward redemptions will appear here for manual verification."
                )
            }
        } else {
            items(requests, key = { it.id }) { req ->
                LiquidGlassCard(accentBorder = if (req.status == "PENDING") GoldenYellow else null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.rewardTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "${req.requestCode} • ${req.userName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldenYellow
                                )
                            }
                            StatusChip(req.status)
                        }
                        Text(
                            "Target: ${req.deliveryTarget} • ${formatNumber(req.coinsSpent)} Coins\nSubmitted: ${IstTimeHelper.formatDateTime(req.createdAt?.toDate())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (req.status == "PENDING" || req.status == "APPROVED") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (req.status == "PENDING") {
                                    NeonGradientButton(
                                        text = "APPROVE",
                                        enabled = !busy,
                                        onClick = { noteInput = ""; noteDialogTarget = req to "APPROVED" },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                NeonGradientButton(
                                    text = "COMPLETE",
                                    goldStyle = true,
                                    enabled = !busy,
                                    onClick = { noteInput = ""; noteDialogTarget = req to "COMPLETED" },
                                    modifier = Modifier.weight(1f)
                                )
                                NeonGradientButton(
                                    text = "REJECT",
                                    enabled = !busy,
                                    onClick = { noteInput = ""; noteDialogTarget = req to "REJECTED" },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    noteDialogTarget?.let { (req, newStatus) ->
        AlertDialog(
            onDismissRequest = { noteDialogTarget = null },
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Mark ${req.requestCode} as $newStatus", color = GoldenYellow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (newStatus == "REJECTED") "Rejecting will automatically refund ${formatNumber(req.coinsSpent)} reserved coins to the user's wallet."
                        else if (newStatus == "COMPLETED") "Completing finalizes the ${formatNumber(req.coinsSpent)} coin redemption and notifies the player."
                        else "Approving marks the request verified and queued for reward delivery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Admin Note / Gift Code / Tx Ref (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                NeonGradientButton(
                    text = "CONFIRM",
                    goldStyle = true,
                    loading = busy,
                    onClick = {
                        onProcess(req, newStatus, noteInput)
                        noteDialogTarget = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { noteDialogTarget = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
