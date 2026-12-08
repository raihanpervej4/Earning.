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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminSettings
import com.example.data.AuditLog
import com.example.data.IstTimeHelper
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardPeriod
import com.example.data.ReferralRecord
import com.example.data.RewardItem
import com.example.data.TaskItem
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusChip
import com.example.ui.components.formatNumber
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminRewardsTab(
    rewards: List<RewardItem>,
    busy: Boolean,
    onSaveReward: (RewardItem) -> Unit,
    onDeleteReward: (String) -> Unit
) {
    var editingReward by remember { mutableStateOf<RewardItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeonGradientButton(
                text = "ADD NEW REWARD ITEM",
                icon = Icons.Filled.Add,
                goldStyle = true,
                onClick = { editingReward = RewardItem() },
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(rewards, key = { it.id }) { reward ->
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reward.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "${reward.category} • ${formatNumber(reward.requiredCoins)} Coins • Stock: ${reward.stockCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = reward.available,
                            onCheckedChange = { onSaveReward(reward.copy(available = it)) }
                        )
                        IconButton(onClick = { onDeleteReward(reward.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Reward", tint = CrimsonError)
                        }
                    }
                }
            }
        }
    }

    editingReward?.let { draft ->
        var title by remember { mutableStateOf(draft.title) }
        var subtitle by remember { mutableStateOf(draft.subtitle) }
        var coinsStr by remember { mutableStateOf(draft.requiredCoins.toString()) }
        var stockStr by remember { mutableStateOf(draft.stockCount.toString()) }
        var isGiftCard by remember { mutableStateOf(draft.category == "GIFT_CARDS") }

        AlertDialog(
            onDismissRequest = { editingReward = null },
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Create Reward Item", color = GoldenYellow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reward Title") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, singleLine = true)
                    OutlinedTextField(value = coinsStr, onValueChange = { coinsStr = it.filter(Char::isDigit) }, label = { Text("Required Coins") }, singleLine = true)
                    OutlinedTextField(value = stockStr, onValueChange = { stockStr = it.filter(Char::isDigit) }, label = { Text("Stock Count") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Category: ${if (isGiftCard) "Gift Card" else "Free Fire"}", color = TextPrimary)
                        Switch(checked = isGiftCard, onCheckedChange = { isGiftCard = it })
                    }
                }
            },
            confirmButton = {
                NeonGradientButton(
                    text = "SAVE",
                    goldStyle = true,
                    enabled = title.trim().length >= 2 && !busy,
                    onClick = {
                        onSaveReward(
                            draft.copy(
                                title = title.trim(),
                                subtitle = subtitle.trim().ifBlank { "Admin Verified Reward" },
                                category = if (isGiftCard) "GIFT_CARDS" else "FREE_FIRE",
                                subcategory = if (isGiftCard) "GOOGLE_PLAY" else "DIAMONDS",
                                imageKey = if (isGiftCard) "giftcard" else "diamonds",
                                requiredCoins = coinsStr.toLongOrNull()?.coerceAtLeast(10L) ?: 1000L,
                                stockCount = stockStr.toIntOrNull()?.coerceAtLeast(0) ?: 25
                            )
                        )
                        editingReward = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { editingReward = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun AdminTasksTab(
    tasks: List<TaskItem>,
    busy: Boolean,
    onSaveTask: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NeonGradientButton(
                text = "CREATE CUSTOM TASK",
                icon = Icons.Filled.Add,
                goldStyle = true,
                onClick = { editingTask = TaskItem(category = "CUSTOM", rewardCoins = 25L, actionLabel = "Claim Reward") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(tasks, key = { it.id }) { task ->
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${task.category} • +${task.rewardCoins} Coins", style = MaterialTheme.typography.bodySmall, color = GoldenYellow)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = task.active, onCheckedChange = { onSaveTask(task.copy(active = it)) })
                        IconButton(onClick = { onDeleteTask(task.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Task", tint = CrimsonError)
                        }
                    }
                }
            }
        }
    }

    editingTask?.let { draft ->
        var title by remember { mutableStateOf(draft.title) }
        var desc by remember { mutableStateOf(draft.description) }
        var coinsStr by remember { mutableStateOf(draft.rewardCoins.toString()) }
        var category by remember { mutableStateOf(draft.category) }

        AlertDialog(
            onDismissRequest = { editingTask = null },
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Create Task", color = GoldenYellow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = coinsStr, onValueChange = { coinsStr = it.filter(Char::isDigit) }, label = { Text("Reward Coins (1–500)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("DAILY", "SPECIAL", "CUSTOM").forEach { cat ->
                            val sel = category == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) GoldenYellow else ObsidianCard)
                                    .clickable { category = cat }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(cat, style = MaterialTheme.typography.labelSmall, color = if (sel) DeepBlack else TextSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                NeonGradientButton(
                    text = "SAVE TASK",
                    goldStyle = true,
                    enabled = title.trim().length >= 2 && desc.trim().length >= 2 && !busy,
                    onClick = {
                        onSaveTask(
                            draft.copy(
                                title = title.trim(),
                                description = desc.trim(),
                                category = category,
                                rewardCoins = coinsStr.toLongOrNull()?.coerceIn(1L, 500L) ?: 20L
                            )
                        )
                        editingTask = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { editingTask = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun AdminLeaderboardTab(
    selectedPeriod: LeaderboardPeriod,
    entries: List<LeaderboardEntry>,
    busy: Boolean,
    onSelectPeriod: (LeaderboardPeriod) -> Unit,
    onToggleExclude: (String, Boolean) -> Unit,
    onResetPeriod: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                LeaderboardPeriod.entries.forEach { period ->
                    val sel = period == selectedPeriod
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) NeonOrange else ObsidianCard)
                            .border(1.dp, GlassBorderLight, RoundedCornerShape(10.dp))
                            .clickable { onSelectPeriod(period) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(period.label, style = MaterialTheme.typography.labelSmall, color = if (sel) DeepBlack else TextSecondary)
                    }
                }
            }
        }
        item {
            NeonGradientButton(
                text = "RESET ${selectedPeriod.label.uppercase()} LEADERBOARD",
                icon = Icons.Filled.Refresh,
                enabled = !busy,
                onClick = onResetPeriod,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(entries, key = { it.id }) { entry ->
            LiquidGlassCard(accentBorder = if (entry.excluded) CrimsonError else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "${formatNumber(entry.verifiedCoinsWon)} Verified Coins • ${if (entry.excluded) "EXCLUDED" else "ACTIVE"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (entry.excluded) CrimsonError else GoldenYellow
                        )
                    }
                    TextButton(onClick = { onToggleExclude(entry.id, !entry.excluded) }) {
                        Text(
                            if (entry.excluded) "RESTORE" else "EXCLUDE",
                            color = if (entry.excluded) EmeraldSuccess else CrimsonError,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReferralsTab(
    referrals: List<ReferralRecord>,
    settings: AdminSettings,
    busy: Boolean,
    onSetStatus: (String, String) -> Unit,
    onUpdateRewardCoins: (Long) -> Unit
) {
    var rewardCoinsStr by remember(settings.referralRewardCoins) { mutableStateOf(settings.referralRewardCoins.toString()) }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(accentBorder = GoldenYellow) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("REFERRAL REWARD CONFIG", style = MaterialTheme.typography.labelLarge, color = GoldenYellow)
                    OutlinedTextField(
                        value = rewardCoinsStr,
                        onValueChange = { rewardCoinsStr = it.filter(Char::isDigit) },
                        label = { Text("Coins per Verified Referral (0–500)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    NeonGradientButton(
                        text = "UPDATE REFERRAL BONUS",
                        goldStyle = true,
                        enabled = !busy,
                        onClick = { onUpdateRewardCoins(rewardCoinsStr.toLongOrNull()?.coerceIn(0L, 500L) ?: 50L) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        items(referrals, key = { it.id }) { ref ->
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ref.referredUserName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Code: ${ref.referralCode} • +${ref.rewardCoins} Coins", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusChip(ref.status)
                        TextButton(onClick = {
                            val next = if (ref.status == "FLAGGED") "VERIFIED" else "FLAGGED"
                            onSetStatus(ref.id, next)
                        }) {
                            Text(if (ref.status == "FLAGGED") "VERIFY" else "FLAG", color = CrimsonError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNotifyTab(
    busy: Boolean,
    onSend: (String, String, String, String) -> Unit
) {
    var target by remember { mutableStateOf("ALL") }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ANNOUNCEMENT") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(accentBorder = DiamondCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("BROADCAST NOTIFICATION / ANNOUNCEMENT", style = MaterialTheme.typography.labelLarge, color = DiamondCyan)
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target ('ALL' or specific UID)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ANNOUNCEMENT", "REWARD_UPDATE", "SYSTEM").forEach { cat ->
                            val sel = category == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) GoldenYellow else ObsidianCard)
                                    .clickable { category = cat }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(cat, style = MaterialTheme.typography.labelSmall, color = if (sel) DeepBlack else TextSecondary)
                            }
                        }
                    }
                    NeonGradientButton(
                        text = "SEND NOTIFICATION",
                        icon = Icons.Filled.NotificationsActive,
                        goldStyle = true,
                        loading = busy,
                        enabled = title.isNotBlank() && message.isNotBlank() && !busy,
                        onClick = {
                            onSend(target, title, message, category)
                            title = ""
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun AdminSettingsAndAuditTab(
    settings: AdminSettings,
    auditLogs: List<AuditLog>,
    busy: Boolean,
    onSaveSettings: (AdminSettings) -> Unit
) {
    var draft by remember(settings) { mutableStateOf(settings) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard(accentBorder = CrimsonError) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("APP CONTROLS & EMERGENCY STOP", style = MaterialTheme.typography.labelLarge, color = GoldenYellow)
                    SettingSwitchRow("Maintenance Mode", draft.maintenanceMode) { draft = draft.copy(maintenanceMode = it) }
                    SettingSwitchRow("Emergency Stop (Freeze Earning & Redeems)", draft.emergencyStop) { draft = draft.copy(emergencyStop = it) }
                    SettingSwitchRow("Enable Daily Spin", draft.spinEnabled) { draft = draft.copy(spinEnabled = it) }
                    SettingSwitchRow("Enable Daily Check-In", draft.checkinEnabled) { draft = draft.copy(checkinEnabled = it) }
                    SettingSwitchRow("Enable Referrals", draft.referralsEnabled) { draft = draft.copy(referralsEnabled = it) }
                    SettingSwitchRow("Enable Tasks", draft.tasksEnabled) { draft = draft.copy(tasksEnabled = it) }
                    SettingSwitchRow("Enable Redeem Store", draft.redeemEnabled) { draft = draft.copy(redeemEnabled = it) }
                    OutlinedTextField(
                        value = draft.announcementBanner,
                        onValueChange = { draft = draft.copy(announcementBanner = it) },
                        label = { Text("Home Announcement Banner") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.maintenanceMessage,
                        onValueChange = { draft = draft.copy(maintenanceMessage = it) },
                        label = { Text("Maintenance Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    NeonGradientButton(
                        text = "SAVE APP SETTINGS",
                        goldStyle = true,
                        loading = busy,
                        enabled = !busy,
                        onClick = { onSaveSettings(draft) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item {
            Text("IMMUTABLE AUDIT LOGS (${auditLogs.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        }
        items(auditLogs.take(30), key = { it.id }) { log ->
            LiquidGlassCard(cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = GoldenYellow)
                        Text(IstTimeHelper.formatDateTime(log.createdAt?.toDate()), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Text("${log.targetType}: ${log.targetId}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("${log.details} • by ${log.actorEmail}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
