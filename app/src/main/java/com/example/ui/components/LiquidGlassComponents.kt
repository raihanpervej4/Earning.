package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.DiamondCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderOrange
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.GoldenDeep
import com.example.ui.theme.GoldenYellow
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonOrangeBright
import com.example.ui.theme.NeonOrangeDeep
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedGamingBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_glow")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right warm neon orange atmospheric orb
            val orb1Center = Offset(
                x = w * (0.82f + 0.08f * cos(drift)),
                y = h * (0.14f + 0.05f * sin(drift))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonOrange.copy(alpha = 0.22f),
                        NeonOrangeDeep.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = w * 0.72f
                ),
                center = orb1Center,
                radius = w * 0.72f
            )

            // Bottom-left golden amber energy orb
            val orb2Center = Offset(
                x = w * (0.18f + 0.07f * sin(drift)),
                y = h * (0.78f + 0.06f * cos(drift))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldenYellow.copy(alpha = 0.14f),
                        GoldenAmber.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = w * 0.65f
                ),
                center = orb2Center,
                radius = w * 0.65f
            )

            // Subtle mid cyan diamond sparkle glow
            val orb3Center = Offset(
                x = w * (0.5f + 0.12f * cos(drift * 0.5f)),
                y = h * 0.45f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DiamondCyan.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = w * 0.5f
                ),
                center = orb3Center,
                radius = w * 0.5f
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentBorder: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = if (accentBorder != null) {
        Brush.linearGradient(
            colors = listOf(
                accentBorder.copy(alpha = 0.85f),
                GlassBorderLight,
                accentBorder.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.06f),
                NeonOrange.copy(alpha = 0.18f)
            )
        )
    }

    val fillBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xD9202336),
            GlassFill,
            Color(0xD910121C)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(clickMod)
            .background(fillBrush, shape)
            .border(width = 1.2.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    goldStyle: Boolean = false
) {
    val shape = RoundedCornerShape(16.dp)
    val gradient = if (!enabled) {
        Brush.horizontalGradient(listOf(Color(0xFF2B2E3D), Color(0xFF212330)))
    } else if (goldStyle) {
        Brush.horizontalGradient(listOf(GoldenYellow, GoldenAmber, NeonOrange))
    } else {
        Brush.horizontalGradient(listOf(NeonOrange, NeonOrangeBright, GoldenAmber))
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .clip(shape)
            .background(gradient, shape)
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f),
                shape = shape
            )
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = DeepBlack,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) DeepBlack else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) DeepBlack else TextMuted,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    badgeDot: Boolean = false
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0xCC1E2133), CircleShape)
            .border(1.dp, GlassBorderLight, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
                    .size(8.dp)
                    .background(NeonOrange, CircleShape)
            )
        }
    }
}

@Composable
fun CoinPillBadge(
    coins: Long,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0x33FFD600), Color(0x33FF6A00))
                )
            )
            .border(1.dp, GlassBorderGold, RoundedCornerShape(50))
            .padding(
                horizontal = if (compact) 10.dp else 14.dp,
                vertical = if (compact) 5.dp else 7.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.MonetizationOn,
            contentDescription = "Coins",
            tint = GoldenYellow,
            modifier = Modifier.size(if (compact) 15.dp else 18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = formatNumber(coins),
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
            color = GoldenYellow,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatusChip(
    status: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status.uppercase()) {
        "COMPLETED", "VERIFIED", "APPROVED" -> EmeraldSuccess.copy(alpha = 0.18f) to EmeraldSuccess
        "PENDING" -> GoldenYellow.copy(alpha = 0.18f) to GoldenYellow
        "REJECTED", "FLAGGED", "REVERSED", "BLOCKED" -> CrimsonError.copy(alpha = 0.18f) to CrimsonError
        else -> DiamondCyan.copy(alpha = 0.18f) to DiamondCyan
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = status.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun UserAvatarCircle(
    displayName: String,
    photoUrl: String?,
    size: Dp,
    borderColor: Color = GlassBorderOrange,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val initials = displayName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "FF" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(ObsidianCard, NeonOrangeDeep.copy(alpha = 0.6f))
                ),
                CircleShape
            )
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$displayName avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = GoldenYellow,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

/**
 * 3D-styled animated floating Crown for Top 3 Winners Leaderboard.
 * Rank 1 gets floating golden crown + radiant glow + animated golden particles.
 * Rank 2 gets Silver crown; Rank 3 gets Bronze crown.
 */
@Composable
fun AnimatedWinnerCrown(
    rank: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "crown_$rank")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (rank == 1) 1500 else 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crown_float"
    )
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "crown_particles"
    )

    val primaryColor = when (rank) {
        1 -> GoldenYellow
        2 -> SilverMedal
        else -> BronzeMedal
    }
    val shadowColor = when (rank) {
        1 -> NeonOrange
        2 -> SilverBorder
        else -> BronzeBorder
    }

    Box(
        modifier = modifier
            .size(size)
            .offset(y = floatY.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Soft 3D halo glow behind crown
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (rank == 1) 0.45f else 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.55f),
                    radius = w * 0.62f
                ),
                center = Offset(w * 0.5f, h * 0.55f),
                radius = w * 0.62f
            )

            // Floating golden particles for #1 Winner
            if (rank == 1) {
                for (i in 0 until 6) {
                    val phase = (particlePhase + i / 6f) % 1f
                    val px = w * (0.14f + (i * 0.145f))
                    val py = h * (0.85f - phase * 0.8f)
                    val alpha = sin(phase * PI).toFloat().coerceIn(0f, 1f)
                    drawCircle(
                        color = GoldenYellow.copy(alpha = alpha * 0.9f),
                        radius = (2.2f + (i % 2) * 1.4f),
                        center = Offset(px, py)
                    )
                }
            }

            // 3D Crown silhouette path
            val crownPath = Path().apply {
                moveTo(w * 0.15f, h * 0.78f)
                lineTo(w * 0.08f, h * 0.34f)
                lineTo(w * 0.33f, h * 0.54f)
                lineTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.67f, h * 0.54f)
                lineTo(w * 0.92f, h * 0.34f)
                lineTo(w * 0.85f, h * 0.78f)
                close()
            }

            // Crown body metallic gradient
            drawPath(
                path = crownPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.95f), primaryColor, shadowColor),
                    start = Offset(w * 0.2f, h * 0.15f),
                    end = Offset(w * 0.85f, h * 0.82f)
                )
            )
            // Crown bevel outline
            drawPath(
                path = crownPath,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Crown base band
            drawLine(
                color = shadowColor,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )

            // Center diamond jewel & tip pearls
            drawCircle(color = Color.White, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.15f))
            drawCircle(color = primaryColor, radius = w * 0.042f, center = Offset(w * 0.08f, h * 0.33f))
            drawCircle(color = primaryColor, radius = w * 0.042f, center = Offset(w * 0.92f, h * 0.33f))
            drawCircle(
                color = if (rank == 1) DiamondCyan else Color.White,
                radius = w * 0.055f,
                center = Offset(w * 0.50f, h * 0.62f)
            )
        }
    }
}

@Composable
fun EmptyStateGlassCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(NeonOrange.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, GlassBorderOrange, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GoldenYellow,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .background(
                        Brush.verticalGradient(listOf(GoldenYellow, NeonOrange)),
                        RoundedCornerShape(4.dp)
                    )
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        if (actionText != null && onActionClick != null) {
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldenYellow
                )
            }
        }
    }
}

fun formatNumber(value: Long): String {
    return "%,d".format(value)
}

@Composable
fun DiamondIconBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Filled.Diamond,
        contentDescription = "Diamonds",
        tint = DiamondCyan,
        modifier = modifier
    )
}
