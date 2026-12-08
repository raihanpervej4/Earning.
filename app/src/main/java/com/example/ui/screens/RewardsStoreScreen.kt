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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RewardItem
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusChip
import com.example.ui.components.formatNumber
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlack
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

@Composable
fun RewardsStoreScreen(
    rewards: List<RewardItem>,
    wallet: Wallet,
    user: UserProfile?,
    isBusy: Boolean,
    onRedeem: (RewardItem, String, onSuccess: (String) -> Unit) -> Unit,
    onOpenRedeemHistory: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("ALL") }
    var activeRewardForDialog by remember { mutableStateOf<RewardItem?>(null) }
    var deliveryInput by remember { mutableStateOf("") }

    val filtered = remember(rewards, selectedCategory) {
        when (selectedCategory) {
            "FREE_FIRE" -> rewards.filter { it.category == "FREE_FIRE" }
            "GIFT_CARDS" -> rewards.filter { it.category == "GIFT_CARDS" }
            else -> rewards
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Balance + History Shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "REDEEM STORE",
                        style = MaterialTheme.typography.headlineLarge,
                        color = GoldenYellow
                    )
                    Text(
                        text = "Admin-verified Free Fire Diamonds & Gift Cards",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                GlassIconButton(
                    icon = Icons.Filled.History,
                    contentDescription = "Redeem History",
                    tint = GoldenYellow,
                    onClick = onOpenRedeemHistory,
                    modifier = Modifier.testTag("store_history_button")
                )
            }
        }

        // Available Coins Strip
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                accentBorder = GoldenYellow,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SPENDABLE BALANCE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            "${formatNumber(wallet.availableCoins)} Coins",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldenYellow
                        )
                    }
                    if (wallet.pendingCoins > 0L) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PENDING HOLD", style = MaterialTheme.typography.labelSmall, color = NeonOrange)
                            Text(
                                "${formatNumber(wallet.pendingCoins)} Coins",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Tabs
        item {
            val categories = listOf(
                "ALL" to "All Rewards",
                "FREE_FIRE" to "Free Fire",
                "GIFT_CARDS" to "Gift Cards"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, GlassBorderLight, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categories.forEach { (key, label) ->
                    val active = selectedCategory == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(NeonOrange, GoldenAmber))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable { selectedCategory = key }
                            .padding(vertical = 10.dp)
                            .testTag("store_category_${key.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) DeepBlack else TextSecondary,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.Storefront,
                    title = "No Rewards Available Yet",
                    subtitle = "Administrators publish verified Free Fire Diamond packs, Memberships & Google Play Gift Cards here."
                )
            }
        } else {
            items(filtered, key = { it.id }) { reward ->
                val canAfford = wallet.availableCoins >= reward.requiredCoins
                val inStock = reward.available && reward.stockCount > 0
                RewardCatalogCard(
                    reward = reward,
                    canAfford = canAfford,
                    inStock = inStock,
                    onRedeemClick = {
                        deliveryInput = if (reward.category == "FREE_FIRE") {
                            user?.ffUid.orEmpty()
                        } else {
                            user?.email.orEmpty()
                        }
                        activeRewardForDialog = reward
                    }
                )
            }
        }
    }

    // Redeem Confirmation Dialog
    activeRewardForDialog?.let { reward ->
        val isFreeFire = reward.category == "FREE_FIRE"
        val sufficient = wallet.availableCoins >= reward.requiredCoins
        AlertDialog(
            onDismissRequest = { if (!isBusy) activeRewardForDialog = null },
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Redeem ${reward.title}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldenYellow
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Required: ${formatNumber(reward.requiredCoins)} Coins\nYour Balance: ${formatNumber(wallet.availableCoins)} Coins",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (!sufficient) {
                        Text(
                            text = "You need ${formatNumber(reward.requiredCoins - wallet.availableCoins)} more coins to redeem this item.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonError
                        )
                    } else {
                        OutlinedTextField(
                            value = deliveryInput,
                            onValueChange = { deliveryInput = it },
                            label = {
                                Text(
                                    if (isFreeFire) "Free Fire Player UID" else "Delivery Email Address"
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldenYellow,
                                unfocusedBorderColor = GlassBorderLight,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = GoldenYellow,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("redeem_target_input")
                        )
                        Text(
                            text = "Coins are atomically reserved until verified and fulfilled by Raihan Sir's Admin team. Rejected requests are automatically refunded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            },
            confirmButton = {
                if (sufficient) {
                    NeonGradientButton(
                        text = "CONFIRM REDEEM",
                        goldStyle = true,
                        loading = isBusy,
                        enabled = !isBusy && deliveryInput.trim().length >= 3,
                        onClick = {
                            onRedeem(reward, deliveryInput) {
                                activeRewardForDialog = null
                            }
                        },
                        modifier = Modifier.testTag("confirm_redeem_button")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { activeRewardForDialog = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RewardCatalogCard(
    reward: RewardItem,
    canAfford: Boolean,
    inStock: Boolean,
    onRedeemClick: () -> Unit
) {
    val imageRes = rewardDrawableForKey(reward.imageKey)
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentBorder = if (reward.featured) GoldenYellow else null,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = reward.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB0B0B12)))
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusChip(
                        status = if (reward.category == "FREE_FIRE") "FREE FIRE" else "GIFT CARD"
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xCC0B0B12))
                            .border(
                                1.dp,
                                if (inStock) EmeraldSuccess.copy(alpha = 0.6f) else CrimsonError.copy(alpha = 0.6f),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (inStock) "In Stock (${reward.stockCount})" else "Out of Stock",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inStock) EmeraldSuccess else CrimsonError
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = reward.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = reward.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinPillBadge(coins = reward.requiredCoins)
                NeonGradientButton(
                    text = if (!inStock) "UNAVAILABLE" else if (canAfford) "REDEEM" else "NEED COINS",
                    icon = Icons.Filled.Redeem,
                    enabled = inStock,
                    goldStyle = canAfford && inStock,
                    onClick = onRedeemClick,
                    modifier = Modifier.testTag("redeem_btn_${reward.id}")
                )
            }
        }
    }
}
