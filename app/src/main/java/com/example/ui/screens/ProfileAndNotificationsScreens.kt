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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.TaskAlt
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminSettings
import com.example.data.IstTimeHelper
import com.example.data.NotificationItem
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusChip
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    user: UserProfile?,
    wallet: Wallet,
    settings: AdminSettings,
    isAdmin: Boolean,
    isBusy: Boolean,
    onUpdateProfile: (String, String?) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenRedeemHistory: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenReferral: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editFfUid by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = GoldenYellow
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UserAvatarCircle(
                        displayName = user?.displayName ?: "FF Player",
                        photoUrl = user?.photoUrl,
                        size = 82.dp,
                        borderColor = GoldenYellow,
                        borderWidth = 3.dp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = user?.displayName ?: "FF Player",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = user?.email.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoinPillBadge(coins = wallet.availableCoins)
                        if (isAdmin) {
                            StatusChip(status = "ADMIN")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Free Fire UID: ${user?.ffUid?.takeIf { it.isNotBlank() } ?: "Not linked yet"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = DiamondCyan
                    )
                    Spacer(Modifier.height(12.dp))
                    NeonGradientButton(
                        text = "EDIT PROFILE & FF UID",
                        icon = Icons.Filled.Edit,
                        onClick = {
                            editName = user?.displayName.orEmpty()
                            editFfUid = user?.ffUid.orEmpty()
                            showEditDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_button")
                    )
                }
            }
        }

        // Verified Admin Command Center Entry (Hidden for non-admins!)
        if (isAdmin) {
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("profile_admin_panel_card"),
                    accentBorder = NeonOrange,
                    onClick = onOpenAdminPanel
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(NeonOrange.copy(alpha = 0.22f), CircleShape)
                                .border(1.dp, GlassBorderGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin Panel",
                                tint = GoldenYellow
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ADMINISTRATOR PANEL",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldenYellow
                            )
                            Text(
                                text = "Users, Spins, Redeems, Store, Tasks, Leaderboard & Settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = GoldenYellow
                        )
                    }
                }
            }
        }

        // Menu Navigation Tiles
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(6.dp)) {
                Column {
                    ProfileMenuRow(Icons.Filled.AccountBalanceWallet, "My Wallet & Ledger", "Coins, earnings & transaction history", GoldenYellow, onOpenWallet)
                    ProfileMenuRow(Icons.Filled.History, "Redemption History", "Track pending, approved & completed rewards", DiamondCyan, onOpenRedeemHistory)
                    ProfileMenuRow(Icons.Filled.CalendarMonth, "Daily Check-In", "7-day streak rewards & mega bonus", EmeraldSuccess, onOpenCheckIn)
                    ProfileMenuRow(Icons.Filled.GroupAdd, "Refer & Earn", "Code: ${user?.referralCode.orEmpty()}", NeonOrange, onOpenReferral)
                    ProfileMenuRow(Icons.Filled.TaskAlt, "Special Tasks", "Daily & custom missions", GoldenYellow, onOpenTasks)
                    ProfileMenuRow(Icons.Filled.Notifications, "Notifications & Announcements", "Reward updates & admin alerts", DiamondCyan, onOpenNotifications)
                }
            }
        }

        // Settings & App Info
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("APP INFORMATION & SECURITY", style = MaterialTheme.typography.labelLarge, color = GoldenYellow)
                    Text(
                        text = "Version: ${settings.appVersion} • Reset Timezone: IST (12:00 AM)\nBackend: Firebase Auth + Cloud Firestore Atomic Ledger\n${stringResource(R.string.developer_attribution)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Sign Out Button
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CrimsonError.copy(alpha = 0.14f))
                    .border(1.dp, CrimsonError.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onSignOut)
                    .padding(vertical = 15.dp)
                    .testTag("sign_out_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = CrimsonError)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "SIGN OUT SECURELY",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrimsonError,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.developer_attribution),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Profile", style = MaterialTheme.typography.headlineSmall, color = GoldenYellow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldenYellow,
                            unfocusedBorderColor = GlassBorderLight,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editFfUid,
                        onValueChange = { editFfUid = it },
                        label = { Text("Free Fire Player UID") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DiamondCyan,
                            unfocusedBorderColor = GlassBorderLight,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                NeonGradientButton(
                    text = "SAVE",
                    goldStyle = true,
                    loading = isBusy,
                    enabled = editName.trim().isNotEmpty() && !isBusy,
                    onClick = {
                        onUpdateProfile(editName, editFfUid)
                        showEditDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(tint.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextMuted
        )
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Text("NOTIFICATIONS", style = MaterialTheme.typography.headlineMedium, color = GoldenYellow)
                    Text("Announcements & reward fulfillment updates", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.Notifications,
                    title = "All Caught Up",
                    subtitle = "Announcements and redemption status alerts will appear here."
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    accentBorder = if (!notif.read) GoldenYellow else null,
                    onClick = { if (!notif.read) onMarkRead(notif.id) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Campaign,
                                    contentDescription = null,
                                    tint = GoldenYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                StatusChip(status = notif.category)
                            }
                            Text(
                                text = IstTimeHelper.formatDateTime(notif.createdAt?.toDate()),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Text(notif.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(notif.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}
