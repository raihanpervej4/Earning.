package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AdminSettings
import com.example.data.IstTimeHelper
import com.example.data.SpinConfig
import com.example.data.SpinOutcome
import com.example.data.SpinRecord
import com.example.data.SpinSegment
import com.example.data.UserProfile
import com.example.data.defaultSpinSegments
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderOrange
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonOrangeDeep
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PurpleSpecial
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpinScreen(
    user: UserProfile?,
    spinConfig: SpinConfig,
    settings: AdminSettings,
    spinHistory: List<SpinRecord>,
    midnightCountdown: String,
    isRequestInFlight: Boolean,
    onExecuteSpin: (onResult: (Result<SpinOutcome>) -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val segments = spinConfig.segments.ifEmpty { defaultSpinSegments() }
    val today = IstTimeHelper.todayIst()
    val usedToday = if (user?.lastSpinDateIst == today) user.spinsUsedToday else 0
    val remainingSpins = (spinConfig.dailySpinLimit - usedToday).coerceAtLeast(0)
    val spinAllowed = remainingSpins > 0 && spinConfig.enabled && settings.spinEnabled && !settings.emergencyStop && !settings.maintenanceMode

    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var winDialogOutcome by remember { mutableStateOf<SpinOutcome?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "DAILY SPIN & EARN",
                    style = MaterialTheme.typography.headlineLarge,
                    color = GoldenYellow
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Server-validated rewards • Resets daily at 12:00 AM IST",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Status Chips Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    accentBorder = NeonOrange,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Casino, contentDescription = null, tint = NeonOrange)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("SPINS LEFT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                "$remainingSpins / ${spinConfig.dailySpinLimit}",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                modifier = Modifier.testTag("spin_remaining_count")
                            )
                        }
                    }
                }
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    accentBorder = GoldenYellow,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = GoldenYellow)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("IST RESET", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                midnightCountdown,
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldenYellow
                            )
                        }
                    }
                }
            }
        }

        // 3D Animated Spinning Wheel Stage
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                PremiumSpinWheelCanvas(
                    segments = segments,
                    rotationDegrees = wheelRotation.value,
                    modifier = Modifier.fillMaxSize().padding(10.dp)
                )
            }
        }

        // Spin Action CTA Button
        item {
            NeonGradientButton(
                text = when {
                    isSpinning || isRequestInFlight -> "CONFIRMING REWARD..."
                    !spinConfig.enabled || !settings.spinEnabled -> "SPIN TEMPORARILY PAUSED"
                    remainingSpins <= 0 -> "DAILY LIMIT REACHED (RESETS 12 AM IST)"
                    else -> "SPIN WHEEL NOW ($remainingSpins LEFT)"
                },
                icon = Icons.Filled.Casino,
                goldStyle = true,
                enabled = spinAllowed && !isSpinning && !isRequestInFlight,
                loading = isSpinning || isRequestInFlight,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("spin_wheel_button"),
                onClick = {
                    if (isSpinning || isRequestInFlight || !spinAllowed) return@NeonGradientButton
                    isSpinning = true
                    onExecuteSpin { result ->
                        result.onSuccess { outcome ->
                            scope.launch {
                                val sweep = 360f / segments.size
                                val segCenter = outcome.segmentIndex * sweep + sweep / 2f
                                // Top pointer is at 270 deg in standard Canvas coords
                                val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f
                                val targetMod = ((270f - segCenter) % 360f + 360f) % 360f
                                val delta = ((targetMod - currentMod) + 360f) % 360f
                                val finalTarget = wheelRotation.value + (360f * 6f) + delta

                                wheelRotation.animateTo(
                                    targetValue = finalTarget,
                                    animationSpec = tween(
                                        durationMillis = 4200,
                                        easing = CubicBezierEasing(0.12f, 0.85f, 0.15f, 1f)
                                    )
                                )
                                isSpinning = false
                                winDialogOutcome = outcome
                            }
                        }.onFailure {
                            isSpinning = false
                        }
                    }
                }
            )
        }

        // Rules Info Card
        item {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "FAIR PLAY SPIN RULES",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldenYellow
                    )
                    Text(
                        text = "• ${spinConfig.dailySpinLimit} free spins every day resetting at 12:00 AM IST.\n• Unused spins do not roll over to the next day.\n• Rewards are confirmed atomically on Firebase before crediting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Spin History
        item {
            SectionHeader(title = "Recent Spin History")
        }
        if (spinHistory.isEmpty()) {
            item {
                EmptyStateGlassCard(
                    icon = Icons.Filled.Casino,
                    title = "No Spins Recorded Yet",
                    subtitle = "Tap Spin Wheel Now to claim your first verified coins!"
                )
            }
        } else {
            items(spinHistory.take(20), key = { it.id }) { record ->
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
                                text = record.rewardLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (record.special) GoldenYellow else TextPrimary
                            )
                            Text(
                                text = "Spin #${record.spinIndex} • ${IstTimeHelper.formatDateTime(record.createdAt?.toDate())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        CoinPillBadge(coins = record.coinsWon, compact = true)
                    }
                }
            }
        }
    }

    // Celebratory Win Dialog
    winDialogOutcome?.let { outcome ->
        AlertDialog(
            onDismissRequest = { winDialogOutcome = null },
            containerColor = ObsidianSurface,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(GoldenYellow.copy(alpha = 0.18f), CircleShape)
                        .border(2.dp, GoldenYellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stars,
                        contentDescription = "Reward Won",
                        tint = GoldenYellow,
                        modifier = Modifier.size(34.dp)
                    )
                }
            },
            title = {
                Text(
                    text = if (outcome.segment.special) "SPECIAL JACKPOT!" else "CONGRATULATIONS!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldenYellow,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "+${outcome.segment.coins} Verified Coins",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Credited to your wallet & Top Winners leaderboard! ${outcome.remainingSpins} spins remaining today.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                NeonGradientButton(
                    text = "AWESOME!",
                    goldStyle = true,
                    onClick = { winDialogOutcome = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}

@Composable
private fun PremiumSpinWheelCanvas(
    segments: List<SpinSegment>,
    rotationDegrees: Float,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val radius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val wheelRadius = radius * 0.87f

        // Outer neon aura glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NeonOrange.copy(alpha = 0.42f),
                    GoldenYellow.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.06f
            ),
            center = center,
            radius = radius * 1.06f
        )

        // Metallic Gold Outer Bezel Rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(GoldenYellow, NeonOrange, GoldenAmber, DeepBlack, GoldenYellow),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius)
            ),
            center = center,
            radius = wheelRadius + radius * 0.08f
        )

        // Inner dark bevel groove
        drawCircle(
            color = DeepBlack,
            center = center,
            radius = wheelRadius + radius * 0.02f
        )

        // Rotating Wheel Segments
        val sweepAngle = 360f / segments.size.coerceAtLeast(1)
        rotate(degrees = rotationDegrees, pivot = center) {
            segments.forEachIndexed { index, segment ->
                val startAngle = index * sweepAngle
                val segColor = parseHexColor(segment.colorHex, index)
                val segDark = segColor.copy(
                    red = (segColor.red * 0.68f).coerceIn(0f, 1f),
                    green = (segColor.green * 0.68f).coerceIn(0f, 1f),
                    blue = (segColor.blue * 0.68f).coerceIn(0f, 1f)
                )

                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(segColor, segDark),
                        center = center,
                        radius = wheelRadius
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = true,
                    topLeft = Offset(center.x - wheelRadius, center.y - wheelRadius),
                    size = Size(wheelRadius * 2f, wheelRadius * 2f)
                )

                // Segment separator metallic line
                val rad = Math.toRadians(startAngle.toDouble())
                drawLine(
                    color = GoldenYellow.copy(alpha = 0.65f),
                    start = center,
                    end = Offset(
                        center.x + (wheelRadius * cos(rad)).toFloat(),
                        center.y + (wheelRadius * sin(rad)).toFloat()
                    ),
                    strokeWidth = 3f
                )

                // Segment reward text
                val midAngleDeg = startAngle + sweepAngle / 2f
                val midRad = Math.toRadians(midAngleDeg.toDouble())
                val textRadius = wheelRadius * 0.63f
                val tx = center.x + (textRadius * cos(midRad)).toFloat()
                val ty = center.y + (textRadius * sin(midRad)).toFloat()

                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.rotate(midAngleDeg + 90f, tx, ty)
                labelPaint.textSize = (wheelRadius * 0.115f).coerceIn(22f, 36f)
                labelPaint.color = if (segment.special) DeepBlack.toArgb() else android.graphics.Color.WHITE
                drawContext.canvas.nativeCanvas.drawText(
                    if (segment.special) "BONUS" else "${segment.coins}",
                    tx,
                    ty,
                    labelPaint
                )
                labelPaint.textSize = (wheelRadius * 0.072f).coerceIn(14f, 22f)
                drawContext.canvas.nativeCanvas.drawText(
                    if (segment.special) "+${segment.coins}" else "COINS",
                    tx,
                    ty + wheelRadius * 0.095f,
                    labelPaint
                )
                drawContext.canvas.nativeCanvas.restore()
            }
        }

        // Perimeter LED Lights (16 glowing bulbs around bezel)
        val bulbCount = 16
        val bulbOrbit = wheelRadius + radius * 0.05f
        for (i in 0 until bulbCount) {
            val angle = (2.0 * PI * i) / bulbCount
            val bx = center.x + (bulbOrbit * cos(angle)).toFloat()
            val by = center.y + (bulbOrbit * sin(angle)).toFloat()
            val isGoldBulb = i % 2 == 0
            drawCircle(
                color = if (isGoldBulb) GoldenYellow else Color.White,
                radius = radius * 0.022f,
                center = Offset(bx, by)
            )
        }

        // 3D Center Metallic Hub
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldenYellow, NeonOrange, DeepBlack),
                center = center,
                radius = wheelRadius * 0.24f
            ),
            center = center,
            radius = wheelRadius * 0.22f
        )
        drawCircle(
            color = ObsidianCard,
            center = center,
            radius = wheelRadius * 0.15f
        )
        drawCircle(
            color = GoldenYellow,
            center = center,
            radius = wheelRadius * 0.15f,
            style = Stroke(width = 3.5f)
        )

        // Top Pointer Pin (pointing down to 12 o'clock / 270 deg)
        val pinWidth = radius * 0.16f
        val pinHeight = radius * 0.22f
        val pinTopY = center.y - wheelRadius - radius * 0.13f
        val pointerPath = Path().apply {
            moveTo(center.x - pinWidth / 2f, pinTopY)
            lineTo(center.x + pinWidth / 2f, pinTopY)
            lineTo(center.x, pinTopY + pinHeight)
            close()
        }
        drawPath(
            path = pointerPath,
            brush = Brush.verticalGradient(listOf(GoldenYellow, NeonOrange))
        )
        drawPath(
            path = pointerPath,
            color = Color.White,
            style = Stroke(width = 3f)
        )
    }
}

private fun parseHexColor(hex: String, index: Int): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        when (index % 4) {
            0 -> Color(0xFF1F2337)
            1 -> NeonOrange
            2 -> Color(0xFF171A2B)
            else -> NeonOrangeDeep
        }
    }
}
