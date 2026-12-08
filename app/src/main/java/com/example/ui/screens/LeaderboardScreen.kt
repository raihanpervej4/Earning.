package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardPeriod
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.ui.components.AnimatedWinnerCrown
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatNumber
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderOrange
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LeaderboardScreen(
    selectedPeriod: LeaderboardPeriod,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    currentUserId: String,
    currentUser: UserProfile?,
    wallet: Wallet,
    onSelectPeriod: (LeaderboardPeriod) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = GoldenYellow,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "TOP WINNERS",
                        style = MaterialTheme.typography.headlineLarge,
                        color = GoldenYellow
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Top 100 players ranked by verified coins won • Promo & refunded coins excluded",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Period Tabs (Daily / Weekly / Monthly / All-Time)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, GlassBorderLight, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LeaderboardPeriod.entries.forEach { period ->
                    val active = period == selectedPeriod
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active) {
                                    Brush.horizontalGradient(listOf(NeonOrange, GoldenAmber))
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable { onSelectPeriod(period) }
                            .padding(vertical = 10.dp)
                            .testTag("leaderboard_tab_${period.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) DeepBlack else TextSecondary,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (leaderboardState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GoldenYellow)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    LiquidGlassCard(accentBorder = CrimsonError) {
                        Text(
                            text = leaderboardState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonError
                        )
                    }
                }
            }
            is UiState.Success -> {
                val entries = leaderboardState.data
                val myIndex = entries.indexOfFirst { it.userId == currentUserId }
                val myRank = if (myIndex >= 0) myIndex + 1 else null
                val myEntry = if (myIndex >= 0) entries[myIndex] else null

                // Current User's Separate Rank Card
                item {
                    CurrentUserRankCard(
                        rank = myRank,
                        entry = myEntry,
                        user = currentUser,
                        wallet = wallet,
                        period = selectedPeriod
                    )
                }

                if (entries.isEmpty()) {
                    item {
                        EmptyStateGlassCard(
                            icon = Icons.Filled.EmojiEvents,
                            title = "No Verified Winners Yet (${selectedPeriod.label})",
                            subtitle = "Spin the wheel, complete daily check-in, or finish tasks to claim the #1 Golden Crown!"
                        )
                    }
                } else {
                    // Top 3 Winners Podium Showcase
                    item {
                        TopThreePodiumSection(
                            first = entries.getOrNull(0),
                            second = entries.getOrNull(1),
                            third = entries.getOrNull(2),
                            currentUserId = currentUserId
                        )
                    }

                    // Ranks 4 to 100
                    val rest = entries.drop(3)
                    if (rest.isNotEmpty()) {
                        item {
                            Text(
                                text = "TOP CONTENDERS (#4 – #${entries.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        itemsIndexed(rest, key = { _, item -> item.id }) { idx, entry ->
                            val rank = idx + 4
                            val isMe = entry.userId == currentUserId
                            LeaderboardRankRow(rank = rank, entry = entry, isCurrentUser = isMe)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopThreePodiumSection(
    first: LeaderboardEntry?,
    second: LeaderboardEntry?,
    third: LeaderboardEntry?,
    currentUserId: String
) {
    val infiniteTransition = rememberInfiniteTransition(label = "podium_particles")
    val particleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gold_particles"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x38FFD600),
                        Color(0x22FF6A00),
                        Color(0xDD11131E)
                    )
                )
            )
            .border(1.4.dp, GlassBorderGold, RoundedCornerShape(26.dp))
            .padding(horizontal = 10.dp, vertical = 16.dp)
    ) {
        // Animated Floating Golden Particles behind #1 Champion
        Canvas(modifier = Modifier.matchParentSize()) {
            for (i in 0 until 14) {
                val p = (particleProgress + i * 0.071f) % 1f
                val x = size.width * (0.08f + ((i * 37) % 84) / 100f)
                val y = size.height * (0.95f - p * 0.9f)
                val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                drawCircle(
                    color = if (i % 2 == 0) GoldenYellow.copy(alpha = alpha * 0.65f)
                    else NeonOrange.copy(alpha = alpha * 0.45f),
                    radius = (2f + (i % 3) * 1.5f),
                    center = Offset(x, y)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // 2nd Place (Silver)
            Box(modifier = Modifier.weight(1f)) {
                if (second != null) {
                    PodiumWinnerCard(
                        rank = 2,
                        entry = second,
                        isCurrentUser = second.userId == currentUserId
                    )
                } else {
                    PlaceholderPodiumSlot(rank = 2)
                }
            }

            // 1st Place (Golden Crown Champion - Elevated)
            Box(modifier = Modifier.weight(1.18f)) {
                if (first != null) {
                    PodiumWinnerCard(
                        rank = 1,
                        entry = first,
                        isCurrentUser = first.userId == currentUserId
                    )
                }
            }

            // 3rd Place (Bronze)
            Box(modifier = Modifier.weight(1f)) {
                if (third != null) {
                    PodiumWinnerCard(
                        rank = 3,
                        entry = third,
                        isCurrentUser = third.userId == currentUserId
                    )
                } else {
                    PlaceholderPodiumSlot(rank = 3)
                }
            }
        }
    }
}

@Composable
private fun PodiumWinnerCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val accent = when (rank) {
        1 -> GoldenYellow
        2 -> SilverMedal
        else -> BronzeMedal
    }
    val border = when (rank) {
        1 -> GlassBorderGold
        2 -> SilverBorder
        else -> BronzeBorder
    }
    val avatarSize = if (rank == 1) 72.dp else 54.dp
    val crownSize = if (rank == 1) 52.dp else 34.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (rank == 1) {
                    Brush.verticalGradient(listOf(Color(0x38FFD600), Color(0xCC181A28)))
                } else {
                    Brush.verticalGradient(listOf(accent.copy(alpha = 0.14f), Color(0xCC141624)))
                }
            )
            .border(if (rank == 1) 1.8.dp else 1.2.dp, border, RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = if (rank == 1) 14.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating 3D Animated Crown above avatar
        AnimatedWinnerCrown(rank = rank, size = crownSize)

        Spacer(Modifier.height(2.dp))

        // Avatar with rank badge overlay
        Box(contentAlignment = Alignment.BottomCenter) {
            UserAvatarCircle(
                displayName = entry.displayName,
                photoUrl = entry.photoUrl,
                size = avatarSize,
                borderColor = accent,
                borderWidth = if (rank == 1) 3.dp else 2.dp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent)
                    .border(1.5.dp, DeepBlack, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepBlack,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = if (isCurrentUser) "${entry.displayName} (You)" else entry.displayName,
            style = if (rank == 1) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(4.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Verified Coins",
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = formatNumber(entry.verifiedCoinsWon),
                style = if (rank == 1) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun PlaceholderPodiumSlot(rank: Int) {
    val accent = if (rank == 2) SilverMedal else BronzeMedal
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0x66121420))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(vertical = 22.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.titleLarge,
            color = accent.copy(alpha = 0.6f)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Open Spot",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun LeaderboardRankRow(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        accentBorder = if (isCurrentUser) NeonOrange else null,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        if (isCurrentUser) NeonOrange.copy(alpha = 0.24f) else ObsidianCard,
                        CircleShape
                    )
                    .border(
                        1.dp,
                        if (isCurrentUser) NeonOrange else GlassBorderLight,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCurrentUser) GoldenYellow else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            UserAvatarCircle(
                displayName = entry.displayName,
                photoUrl = entry.photoUrl,
                size = 40.dp,
                borderColor = if (isCurrentUser) GoldenYellow else GlassBorderLight
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCurrentUser) "${entry.displayName} (You)" else entry.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = GoldenYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Rank #$rank Winner",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
            CoinPillBadge(coins = entry.verifiedCoinsWon, compact = true)
        }
    }
}

@Composable
private fun CurrentUserRankCard(
    rank: Int?,
    entry: LeaderboardEntry?,
    user: UserProfile?,
    wallet: Wallet,
    period: LeaderboardPeriod
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("current_user_rank_card"),
        cornerRadius = 20.dp,
        accentBorder = NeonOrange
    ) {
        if (rank != null && entry != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            Brush.linearGradient(listOf(NeonOrange, GoldenYellow)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepBlack,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YOUR ${period.label.uppercase()} RANK",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldenYellow
                    )
                    Text(
                        text = user?.displayName ?: entry.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CoinPillBadge(coins = entry.verifiedCoinsWon)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatarCircle(
                    displayName = user?.displayName ?: "You",
                    photoUrl = user?.photoUrl,
                    size = 44.dp,
                    borderColor = GlassBorderOrange
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NOT YET IN TOP 100 (${period.label.uppercase()})",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonOrange
                    )
                    Text(
                        text = "Spin, Check-In & complete tasks to earn verified coins and climb into the Top 100!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Lifetime Verified Wins: ${formatNumber(wallet.verifiedWinCoins)} Coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldenYellow,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
