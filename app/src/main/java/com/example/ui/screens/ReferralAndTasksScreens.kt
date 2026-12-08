package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminSettings
import com.example.data.IstTimeHelper
import com.example.data.ReferralRecord
import com.example.data.TaskCompletion
import com.example.data.TaskItem
import com.example.data.UserProfile
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReferralScreen(
    user: UserProfile?,
    settings: AdminSettings,
    referrals: List<ReferralRecord>,
    isBusy: Boolean,
    onClaimCode: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val myCode = user?.referralCode.orEmpty()
    val shareLink = "https://ffrewards.app/invite?code=$myCode"
    var friendCodeInput by remember { mutableStateOf("") }
    val alreadyReferred = !user?.referredBy.isNullOrBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("REFER & EARN", style = MaterialTheme.typography.headlineMedium, color = GoldenYellow)
                    Text(
                        "Earn +${settings.referralRewardCoins} verified coins for each friend!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // My Unique Referral Code Card
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = GoldenYellow
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("YOUR UNIQUE REFERRAL CODE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianCard)
                            .border(1.2.dp, GlassBorderGold, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = myCode.ifBlank { "GENERATING..." },
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldenYellow,
                            fontWeight = FontWeight.ExtraBold
                        )
                        GlassIconButton(
                            icon = Icons.Filled.ContentCopy,
                            contentDescription = "Copy Referral Code",
                            tint = GoldenYellow,
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("FF Rewards Referral Code", myCode))
                                onShowMessage("Referral code $myCode copied!")
                            }
                        )
                    }
                    Text(
                        text = "Invite Link: $shareLink",
                        style = MaterialTheme.typography.bodySmall,
                        color = DiamondCyan
                    )
                    NeonGradientButton(
                        text = "INVITE FRIENDS & SHARE LINK",
                        icon = Icons.Filled.Share,
                        goldStyle = true,
                        enabled = myCode.isNotBlank(),
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join FF Rewards & earn Free Fire Diamonds! Use my referral code $myCode to claim +${settings.referralRewardCoins} bonus coins: $shareLink"
                                )
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share FF Rewards Invite"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("share_referral_button")
                    )
                }
            }
        }

        // Claim Friend's Code Card (Anti-fraud protected)
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = NeonOrange
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("HAVE A FRIEND'S REFERRAL CODE?", style = MaterialTheme.typography.labelLarge, color = NeonOrange)
                    if (alreadyReferred) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "You have already claimed a verified referral welcome bonus.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldSuccess
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { friendCodeInput = it.uppercase() },
                            label = { Text("Enter Referral Code (e.g. FFABCD1234)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldenYellow,
                                unfocusedBorderColor = GlassBorderLight,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("referral_code_input")
                        )
                        NeonGradientButton(
                            text = "CLAIM +${settings.referralRewardCoins} COINS",
                            icon = Icons.Filled.GroupAdd,
                            loading = isBusy,
                            enabled = !isBusy && friendCodeInput.trim().length >= 4 && settings.referralsEnabled,
                            onClick = { onClaimCode(friendCodeInput) },
                            modifier = Modifier.fillMaxWidth().testTag("claim_referral_button")
                        )
                    }
                }
            }
        }

        item { SectionHeader(title = "Verified Referral History (${referrals.size})") }

        if (referrals.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.GroupAdd,
                    title = "No Referrals Yet",
                    subtitle = "Invite friends with your code. Self-referrals and duplicate accounts are automatically blocked."
                )
            }
        } else {
            items(referrals, key = { it.id }) { ref ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ref.referredUserName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                IstTimeHelper.formatDateTime(ref.createdAt?.toDate()),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusChip(status = ref.status)
                            CoinPillBadge(coins = ref.rewardCoins, compact = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TasksScreen(
    tasks: List<TaskItem>,
    completions: List<TaskCompletion>,
    settings: AdminSettings,
    isBusy: Boolean,
    onCompleteTask: (TaskItem) -> Unit,
    onBack: () -> Unit
) {
    val today = IstTimeHelper.todayIst()
    val completedKeySet = remember(completions, today) {
        completions.map { comp ->
            if (comp.dateIst == today) "${comp.taskId}_TODAY" else comp.taskId
        }.toSet() + completions.map { it.taskId }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("SPECIAL TASKS", style = MaterialTheme.typography.headlineMedium, color = GoldenYellow)
                    Text("Daily, special & custom admin missions", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.TaskAlt,
                    title = "No Active Tasks Right Now",
                    subtitle = "Check back soon for new daily and custom event missions published by Admin."
                )
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                val isDone = if (task.category == "DAILY") {
                    completions.any { it.taskId == task.id && it.dateIst == today }
                } else {
                    task.id in completedKeySet
                }
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    accentBorder = if (isDone) EmeraldSuccess else NeonOrange
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusChip(status = task.category)
                            CoinPillBadge(coins = task.rewardCoins, compact = true)
                        }
                        Text(task.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(task.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        NeonGradientButton(
                            text = if (isDone) "COMPLETED" else task.actionLabel.ifBlank { "VERIFY & CLAIM" },
                            icon = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.TaskAlt,
                            enabled = !isDone && !isBusy && settings.tasksEnabled,
                            loading = isBusy,
                            goldStyle = !isDone,
                            onClick = { onCompleteTask(task) },
                            modifier = Modifier.fillMaxWidth().testTag("task_claim_${task.id}")
                        )
                    }
                }
            }
        }

        item { SectionHeader(title = "Completed Task History (${completions.size})") }
        if (completions.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.TaskAlt,
                    title = "No Completed Tasks Yet",
                    subtitle = "Verified task rewards count directly toward your Top Winners rank!"
                )
            }
        } else {
            items(completions.take(25), key = { it.id }) { comp ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(comp.taskTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(comp.dateIst, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        CoinPillBadge(coins = comp.coinsAwarded, compact = true)
                    }
                }
            }
        }
    }
}
