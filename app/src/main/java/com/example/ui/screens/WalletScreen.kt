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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoinTransaction
import com.example.data.DailyCheckin
import com.example.data.IstTimeHelper
import com.example.data.RedeemRequest
import com.example.data.ReferralRecord
import com.example.data.SpinRecord
import com.example.data.Wallet
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WalletScreen(
    wallet: Wallet,
    transactions: List<CoinTransaction>,
    spinHistory: List<SpinRecord>,
    checkins: List<DailyCheckin>,
    referrals: List<ReferralRecord>,
    redeemRequests: List<RedeemRequest>,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    val tabs = listOf("Transactions", "Spins", "Check-Ins", "Referrals", "Redeems")
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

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
                    Text(
                        text = "MY WALLET",
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldenYellow
                    )
                    Text(
                        text = "Server-authoritative coin ledger",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Balance Summary Grid
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = GoldenYellow
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text("AVAILABLE COINS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = formatNumber(wallet.availableCoins),
                            style = MaterialTheme.typography.displayLarge,
                            color = GoldenYellow
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WalletStatBox("Total Earned", wallet.totalEarned, EmeraldSuccess, Modifier.weight(1f))
                        WalletStatBox("Redeemed", wallet.totalRedeemed, DiamondCyan, Modifier.weight(1f))
                        WalletStatBox("Pending", wallet.pendingCoins, NeonOrange, Modifier.weight(1f))
                    }
                }
            }
        }

        // Tab Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.indices.toList()) { idx ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(NeonOrange, GoldenAmber))
                                else Brush.horizontalGradient(listOf(ObsidianCard, ObsidianCard))
                            )
                            .border(
                                1.dp,
                                if (active) GlassBorderGold else GlassBorderLight,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedTab = idx }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = tabs[idx],
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) DeepBlack else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (transactions.isEmpty()) {
                    item {
                        EmptyStateGlassCard(
                            icon = Icons.Filled.ReceiptLong,
                            title = "No Transactions Yet",
                            subtitle = "Every verified spin, check-in, task, referral, and redemption is logged here."
                        )
                    }
                } else {
                    items(transactions, key = { it.id }) { tx ->
                        val positive = tx.amount >= 0
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${tx.type} • ${IstTimeHelper.formatDateTime(tx.createdAt?.toDate())}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${if (positive) "+" else ""}${formatNumber(tx.amount)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (positive) EmeraldSuccess else CrimsonError,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    StatusChip(status = if (tx.reversed) "REVERSED" else tx.status)
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (spinHistory.isEmpty()) {
                    item {
                        EmptyStateGlassCard(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "No Spin History",
                            subtitle = "Use your 3 daily free spins to start winning!"
                        )
                    }
                } else {
                    items(spinHistory, key = { it.id }) { spin ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(spin.rewardLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "Spin #${spin.spinIndex} • ${spin.dateIst}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                CoinPillBadge(coins = spin.coinsWon, compact = true)
                            }
                        }
                    }
                }
            }
            2 -> {
                if (checkins.isEmpty()) {
                    item {
                        EmptyStateGlassCard(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "No Check-Ins Yet",
                            subtitle = "Claim daily check-in rewards to build a 7-day streak!"
                        )
                    }
                } else {
                    items(checkins, key = { it.id }) { ci ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "Day ${ci.streakDay} Check-In${if (ci.bonusAwarded) " (Mega Bonus!)" else ""}",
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
            3 -> {
                if (referrals.isEmpty()) {
                    item {
                        EmptyStateGlassCard(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "No Verified Referrals Yet",
                            subtitle = "Share your unique referral code with friends to earn bonus coins."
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
            4 -> {
                if (redeemRequests.isEmpty()) {
                    item {
                        EmptyStateGlassCard(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "No Redemptions Yet",
                            subtitle = "Visit the Redeem Store to claim Free Fire Diamonds or Google Play Gift Cards."
                        )
                    }
                } else {
                    items(redeemRequests, key = { it.id }) { req ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        req.rewardTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusChip(status = req.status)
                                }
                                Text(
                                    text = "ID: ${req.requestCode} • Target: ${req.deliveryTarget}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        IstTimeHelper.formatDateTime(req.createdAt?.toDate()),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                    Text(
                                        "-${formatNumber(req.coinsSpent)} Coins",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = GoldenYellow
                                    )
                                }
                                if (!req.adminNote.isNullOrBlank()) {
                                    Text(
                                        text = "Admin Note: ${req.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DiamondCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletStatBox(
    label: String,
    value: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(
            text = formatNumber(value),
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
