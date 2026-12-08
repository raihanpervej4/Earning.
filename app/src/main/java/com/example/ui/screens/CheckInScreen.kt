package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminSettings
import com.example.data.DailyCheckin
import com.example.data.IstTimeHelper
import com.example.data.UserProfile
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderOrange
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CheckInScreen(
    user: UserProfile?,
    settings: AdminSettings,
    checkins: List<DailyCheckin>,
    isBusy: Boolean,
    onClaimCheckIn: () -> Unit,
    onBack: () -> Unit
) {
    val today = IstTimeHelper.todayIst()
    val yesterday = IstTimeHelper.yesterdayIst()
    val claimedToday = user?.lastCheckinDateIst == today
    val activeStreak = when (user?.lastCheckinDateIst) {
        today, yesterday -> user.checkinStreak
        else -> 0
    }
    val nextDay = if (claimedToday) activeStreak else if (activeStreak >= 7) 1 else activeStreak + 1
    val base = settings.dailyCheckinBaseCoins.coerceIn(1L, 100L)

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
                    Text("DAILY CHECK-IN", style = MaterialTheme.typography.headlineMedium, color = GoldenYellow)
                    Text("7-day consecutive streak & Day-7 Mega Bonus", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        // Streak Hero Card
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = NeonOrange
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(NeonOrange.copy(alpha = 0.2f), CircleShape)
                                    .border(1.dp, GlassBorderOrange, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = NeonOrange,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("CURRENT STREAK", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    "$activeStreak / 7 Days",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = GoldenYellow
                                )
                            }
                        }
                        if (claimedToday) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Claimed Today",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    // 7-Day Reward Tiles (2 rows: Days 1-4 and Days 5-7)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..4).forEach { day ->
                            CheckInDayTile(
                                day = day,
                                coins = base + (day - 1) * 5L,
                                isClaimed = day <= activeStreak && (claimedToday || activeStreak > 0),
                                isTodayTarget = !claimedToday && day == nextDay,
                                isMega = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (5..7).forEach { day ->
                            val mega = day == 7
                            CheckInDayTile(
                                day = day,
                                coins = base + (day - 1) * 5L + if (mega) 50L else 0L,
                                isClaimed = day <= activeStreak && (claimedToday || activeStreak > 0),
                                isTodayTarget = !claimedToday && day == nextDay,
                                isMega = mega,
                                modifier = Modifier.weight(if (mega) 1.4f else 1f)
                            )
                        }
                    }

                    NeonGradientButton(
                        text = if (claimedToday) "CLAIMED TODAY • COME BACK TOMORROW" else "CLAIM DAY $nextDay REWARD",
                        icon = Icons.Filled.CalendarMonth,
                        goldStyle = true,
                        enabled = !claimedToday && !isBusy && settings.checkinEnabled,
                        loading = isBusy,
                        onClick = onClaimCheckIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("claim_checkin_button")
                    )
                }
            }
        }

        item { SectionHeader(title = "Check-In History") }

        if (checkins.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.CalendarMonth,
                    title = "Start Your Streak Today",
                    subtitle = "Check in daily to unlock escalating coins and a +50 Day-7 bonus!"
                )
            }
        } else {
            items(checkins.take(30), key = { it.id }) { ci ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Day ${ci.streakDay}${if (ci.bonusAwarded) " • Mega Bonus!" else ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(ci.dateIst, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        CoinPillBadge(coins = ci.coinsAwarded, compact = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckInDayTile(
    day: Int,
    coins: Long,
    isClaimed: Boolean,
    isTodayTarget: Boolean,
    isMega: Boolean,
    modifier: Modifier = Modifier
) {
    val bgBrush = when {
        isClaimed -> Brush.verticalGradient(listOf(EmeraldSuccess.copy(alpha = 0.25f), ObsidianCard))
        isTodayTarget -> Brush.verticalGradient(listOf(NeonOrange.copy(alpha = 0.35f), ObsidianCard))
        isMega -> Brush.verticalGradient(listOf(GoldenYellow.copy(alpha = 0.25f), ObsidianCard))
        else -> Brush.verticalGradient(listOf(ObsidianCard, ObsidianCard))
    }
    val borderColor = when {
        isClaimed -> EmeraldSuccess
        isTodayTarget -> GoldenYellow
        isMega -> GlassBorderGold
        else -> GlassBorderLight
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(if (isTodayTarget) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isMega) "DAY 7 BONUS" else "DAY $day",
            style = MaterialTheme.typography.labelSmall,
            color = if (isMega) GoldenYellow else TextSecondary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "+$coins",
            style = MaterialTheme.typography.titleMedium,
            color = if (isClaimed) EmeraldSuccess else GoldenYellow,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = if (isClaimed) "Done" else if (isTodayTarget) "Ready" else "Coins",
            style = MaterialTheme.typography.labelSmall,
            color = if (isClaimed) EmeraldSuccess else TextMuted
        )
    }
}
