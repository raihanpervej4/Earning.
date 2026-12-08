package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminSettings
import com.example.data.IstTimeHelper
import com.example.data.LeaderboardEntry
import com.example.data.NotificationItem
import com.example.data.RewardItem
import com.example.data.SpinConfig
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.ui.components.AnimatedWinnerCrown
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatNumber
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderOrange
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PurpleSpecial
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    user: UserProfile?,
    wallet: Wallet,
    spinConfig: SpinConfig,
    settings: AdminSettings,
    featuredRewards: List<RewardItem>,
    topWinnersPreview: List<LeaderboardEntry>,
    notifications: List<NotificationItem>,
    isAdmin: Boolean,
    midnightCountdown: String,
    onNavigateSpin: () -> Unit,
    onNavigateCheckIn: () -> Unit,
    onNavigateReferral: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateWallet: () -> Unit,
    onNavigateRewards: () -> Unit,
    onNavigateLeaderboard: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateAdmin: () -> Unit
) {
    val today = IstTimeHelper.todayIst()
    val spinsUsed = if (user?.lastSpinDateIst == today) user.spinsUsedToday else 0
    val spinsLeft = (spinConfig.dailySpinLimit - spinsUsed).coerceAtLeast(0)
    val todayEarned = if (wallet.todayDateIst == today) wallet.todayEarned else 0L
    val checkedInToday = user?.lastCheckinDateIst == today
    val unreadNotifs = notifications.any { !it.read }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Welcome Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    UserAvatarCircle(
                        displayName = user?.displayName ?: "FF Player",
                        photoUrl = user?.photoUrl,
                        size = 48.dp,
                        borderColor = GoldenYellow
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "WELCOME BACK",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldenYellow
                        )
                        Text(
                            text = user?.displayName ?: "Loading...",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isAdmin) {
                        GlassIconButton(
                            icon = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Open Admin Panel",
                            tint = GoldenYellow,
                            onClick = onNavigateAdmin,
                            modifier = Modifier.testTag("home_admin_button")
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        badgeDot = unreadNotifs,
                        onClick = onNavigateNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    )
                }
            }
        }

        // 2. Announcement Banner (if set by Admin)
        if (settings.announcementBanner.isNotBlank()) {
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentBorder = GoldenYellow,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = "Announcement",
                            tint = GoldenYellow,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = settings.announcementBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. Hero Liquid Glass Balance & Spin Status Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.4.dp, GlassBorderGold, RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_diamonds_1796717452022),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.28f,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xE6141624),
                                    Color(0xCC1C1824),
                                    Color(0xE60B0B12)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "AVAILABLE COINS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatNumber(wallet.availableCoins),
                                style = MaterialTheme.typography.displayLarge,
                                color = GoldenYellow,
                                modifier = Modifier.testTag("home_available_coins")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(EmeraldSuccess.copy(alpha = 0.16f))
                                .border(1.dp, EmeraldSuccess.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onNavigateWallet)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "TODAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess
                                )
                                Text(
                                    text = "+${formatNumber(todayEarned)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Daily Spin Status Bar inside Hero Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x880B0B12))
                            .border(1.dp, GlassBorderOrange, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DAILY SPINS REMAINING",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonOrange
                            )
                            Text(
                                text = "$spinsLeft / ${spinConfig.dailySpinLimit} Free Spins",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Resets in $midnightCountdown (12 AM IST)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        NeonGradientButton(
                            text = if (spinsLeft > 0) "SPIN" else "WHEEL",
                            icon = Icons.Filled.Casino,
                            onClick = onNavigateSpin,
                            modifier = Modifier.testTag("home_spin_cta")
                        )
                    }
                }
            }
        }

        // 4. Quick Action Shortcuts Grid (Check-In, Referral, Tasks, Wallet)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickShortcutTile(
                    title = "Check-In",
                    subtitle = if (checkedInToday) "Claimed" else "Day ${(user?.checkinStreak ?: 0) + 1}",
                    icon = Icons.Filled.CalendarMonth,
                    accent = EmeraldSuccess,
                    onClick = onNavigateCheckIn,
                    modifier = Modifier.weight(1f).testTag("shortcut_checkin")
                )
                QuickShortcutTile(
                    title = "Refer",
                    subtitle = "+${settings.referralRewardCoins} Coins",
                    icon = Icons.Filled.GroupAdd,
                    accent = NeonOrange,
                    onClick = onNavigateReferral,
                    modifier = Modifier.weight(1f).testTag("shortcut_referral")
                )
                QuickShortcutTile(
                    title = "Tasks",
                    subtitle = "Special",
                    icon = Icons.Filled.TaskAlt,
                    accent = DiamondCyan,
                    onClick = onNavigateTasks,
                    modifier = Modifier.weight(1f).testTag("shortcut_tasks")
                )
                QuickShortcutTile(
                    title = "Wallet",
                    subtitle = "Ledger",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accent = GoldenYellow,
                    onClick = onNavigateWallet,
                    modifier = Modifier.weight(1f).testTag("shortcut_wallet")
                )
            }
        }

        // 5. Featured Rewards Carousel
        item {
            SectionHeader(
                title = "Featured Rewards",
                actionText = "View Store",
                onActionClick = onNavigateRewards
            )
        }
        item {
            if (featuredRewards.isEmpty()) {
                EmptyStateGlassCard(
                    icon = Icons.Filled.Casino,
                    title = "Store Catalog Ready",
                    subtitle = if (isAdmin) {
                        "Open Admin Panel to initialize Free Fire Diamonds & Gift Cards."
                    } else {
                        "New rewards are being stocked by the administrator."
                    }
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(featuredRewards.take(6), key = { it.id }) { reward ->
                        FeaturedRewardCard(reward = reward, onClick = onNavigateRewards)
                    }
                }
            }
        }

        // 6. Top Winners Live Preview
        item {
            SectionHeader(
                title = "Top Winners",
                actionText = "Full Top 100",
                onActionClick = onNavigateLeaderboard
            )
        }
        item {
            if (topWinnersPreview.isEmpty()) {
                EmptyStateGlassCard(
                    icon = Icons.Filled.EmojiEvents,
                    title = "Claim the #1 Golden Crown",
                    subtitle = "Earn verified coins from Daily Spin, Check-In & Tasks to lead the verified leaderboard!"
                )
            } else {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = GoldenYellow,
                    onClick = onNavigateLeaderboard
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        topWinnersPreview.take(3).forEachIndexed { idx, entry ->
                            val rank = idx + 1
                            val medalColor = when (rank) {
                                1 -> GoldenYellow
                                2 -> SilverMedal
                                else -> BronzeMedal
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.width(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (rank == 1) {
                                        AnimatedWinnerCrown(rank = 1, size = 30.dp)
                                    } else {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = medalColor,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                UserAvatarCircle(
                                    displayName = entry.displayName,
                                    photoUrl = entry.photoUrl,
                                    size = 38.dp,
                                    borderColor = medalColor
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Verified Winnings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                CoinPillBadge(coins = entry.verifiedCoinsWon, compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape)
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedRewardCard(
    reward: RewardItem,
    onClick: () -> Unit
) {
    val imageRes = rewardDrawableForKey(reward.imageKey)
    LiquidGlassCard(
        modifier = Modifier.width(178.dp),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(10.dp),
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianCard)
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = reward.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = reward.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            CoinPillBadge(coins = reward.requiredCoins, compact = true)
        }
    }
}

fun rewardDrawableForKey(imageKey: String): Int = when (imageKey.lowercase()) {
    "membership" -> R.drawable.img_reward_membership_1796717452583
    "giftcard" -> R.drawable.img_reward_giftcard_1796717452296
    else -> R.drawable.img_reward_diamonds_1796717452703
}
