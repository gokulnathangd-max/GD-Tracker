package com.gdtracker.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gdtracker.app.ui.theme.AmberContainer
import com.gdtracker.app.ui.theme.AmberWarning
import com.gdtracker.app.ui.theme.CrimsonUrgent
import com.gdtracker.app.ui.theme.EmeraldContainer
import com.gdtracker.app.ui.theme.EmeraldPrimary
import com.gdtracker.app.ui.theme.EmeraldSoft
import com.gdtracker.app.ui.theme.SlateBorder
import com.gdtracker.app.ui.theme.SlateElevated
import com.gdtracker.app.ui.theme.SlateSurface
import com.gdtracker.app.ui.theme.TealAccent
import com.gdtracker.app.ui.theme.TextPrimary
import com.gdtracker.app.ui.theme.TextSecondary

@Composable
fun FocusCompanionCard(
    streakDays: Int,
    rolloverMinutes: Int,
    isWilted: Boolean,
    isWeekend: Boolean,
    onRedeemClick: () -> Unit
) {
    val stageTitle = when {
        isWilted -> "Needs Care • Limit Breached"
        streakDays >= 14 -> "Radiant Focus Tree"
        streakDays >= 7 -> "Blooming Canopy"
        streakDays >= 3 -> "Growing Sapling"
        streakDays >= 1 -> "Healthy Sprout"
        else -> "Seedling Ready to Grow"
    }

    val companionSubtitle = when {
        isWilted -> "Stay within your limits today to revive your focus companion."
        streakDays == 0 -> "Stay under all daily app limits today to start your streak."
        else -> "Thriving! $streakDays consecutive days within your digital boundaries."
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isWilted) AmberWarning.copy(alpha = 0.45f) else EmeraldPrimary.copy(alpha = 0.35f),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedPlantMascot(
                streakDays = streakDays,
                isWilted = isWilted,
                modifier = Modifier.size(96.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stageTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = companionSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isWilted) AmberContainer else EmeraldContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (isWilted) AmberWarning else EmeraldSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$streakDays Days",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isWilted) AmberWarning else EmeraldSoft
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateElevated,
                        modifier = Modifier.clickable(enabled = rolloverMinutes > 0 && isWeekend) {
                            onRedeemClick()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Savings,
                                contentDescription = null,
                                tint = TealAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isWeekend && rolloverMinutes > 0) {
                                    "${rolloverMinutes}m (Redeem)"
                                } else {
                                    "${rolloverMinutes}m Bank"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedPlantMascot(
    streakDays: Int,
    isWilted: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "plantSway")
    val sway by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )

    Box(
        modifier = modifier
            .background(SlateElevated.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .border(1.dp, SlateBorder, RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(80.dp)) {
            val w = size.width
            val h = size.height
            val potTop = h * 0.68f
            val potBottom = h * 0.90f
            val centerX = w / 2f
            val swayOffset = if (isWilted) 2f else sway

            // Pot rim & base
            drawRoundRect(
                color = Color(0xFF92400E),
                topLeft = Offset(w * 0.28f, potTop),
                size = Size(w * 0.44f, h * 0.08f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            val potPath = Path().apply {
                moveTo(w * 0.31f, potTop + h * 0.08f)
                lineTo(w * 0.69f, potTop + h * 0.08f)
                lineTo(w * 0.63f, potBottom)
                lineTo(w * 0.37f, potBottom)
                close()
            }
            drawPath(potPath, color = Color(0xFFB45309))

            val leafColor = if (isWilted) AmberWarning.copy(alpha = 0.85f) else EmeraldPrimary
            val leafAccent = if (isWilted) Color(0xFF92400E) else EmeraldSoft

            // Stem
            val stemHeight = when {
                isWilted -> h * 0.25f
                streakDays >= 7 -> h * 0.44f
                streakDays >= 3 -> h * 0.38f
                else -> h * 0.30f
            }
            val topY = (potTop - stemHeight).coerceAtLeast(h * 0.16f)
            val stemPath = Path().apply {
                moveTo(centerX, potTop)
                quadraticTo(
                    centerX + swayOffset * 0.5f,
                    (potTop + topY) / 2f,
                    centerX + (if (isWilted) 8f else swayOffset),
                    if (isWilted) topY + 12f else topY
                )
            }
            drawPath(
                path = stemPath,
                color = leafColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )

            val tipX = centerX + (if (isWilted) 8f else swayOffset)
            val tipY = if (isWilted) topY + 12f else topY

            // Left leaf
            val leftLeaf = Path().apply {
                moveTo(tipX, tipY + 12f)
                quadraticTo(
                    tipX - 26f,
                    tipY + (if (isWilted) 20f else -4f),
                    tipX - 24f,
                    tipY + (if (isWilted) 28f else 8f)
                )
                quadraticTo(tipX - 10f, tipY + 18f, tipX, tipY + 12f)
            }
            drawPath(leftLeaf, color = leafColor)

            // Right leaf
            val rightLeaf = Path().apply {
                moveTo(tipX, tipY + 8f)
                quadraticTo(
                    tipX + 26f,
                    tipY + (if (isWilted) 18f else -8f),
                    tipX + 24f,
                    tipY + (if (isWilted) 26f else 6f)
                )
                quadraticTo(tipX + 10f, tipY + 14f, tipX, tipY + 8f)
            }
            drawPath(rightLeaf, color = leafAccent)

            // Bloom flower when streak >= 3 and healthy
            if (!isWilted && streakDays >= 3) {
                drawCircle(
                    color = TealAccent,
                    radius = if (streakDays >= 7) 10f else 7f,
                    center = Offset(tipX, tipY - 2f)
                )
                drawCircle(
                    color = Color(0xFFFDE68A),
                    radius = 4f,
                    center = Offset(tipX, tipY - 2f)
                )
            }

            // Cute eyes on pot
            drawCircle(color = TextPrimary, radius = 2.5f, center = Offset(w * 0.44f, potTop + 20f))
            drawCircle(color = TextPrimary, radius = 2.5f, center = Offset(w * 0.56f, potTop + 20f))
            if (isWilted) {
                drawLine(
                    color = CrimsonUrgent,
                    start = Offset(w * 0.45f, potTop + 27f),
                    end = Offset(w * 0.55f, potTop + 25f),
                    strokeWidth = 2f
                )
            }
        }
    }
}
