package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.OrbPhase
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.WarningAmber
import kotlin.math.sin

@Composable
fun AnimatedAikoOrb(
    orbPhase: OrbPhase,
    micLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    showAvatar: Boolean = true,
    reduceMotion: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "orb_transition")
    val rotationAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (reduceMotion) 0f else 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (orbPhase == OrbPhase.THINKING) 2200 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (reduceMotion) 1.0f else 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val reactiveBoost by animateFloatAsState(
        targetValue = if (orbPhase == OrbPhase.ACTIVE_LISTENING) micLevel else if (orbPhase == OrbPhase.SPEAKING) 0.65f else 0.15f,
        animationSpec = spring(),
        label = "orb_boost"
    )

    val ringColors = when (orbPhase) {
        OrbPhase.OFF -> listOf(Color(0xFF3F3D56), Color(0xFF272440))
        OrbPhase.PAUSED -> listOf(WarningAmber, NeonPurple)
        OrbPhase.ACTIVE_LISTENING -> listOf(ActiveEmerald, ElectricBlue, NeonMagenta)
        OrbPhase.THINKING -> listOf(NeonMagenta, ElectricBlue, NeonPurple)
        OrbPhase.SPEAKING -> listOf(ElectricBlue, NeonPurple, NeonMagenta)
        OrbPhase.IDLE_LISTENING -> listOf(NeonPurple, ElectricBlue, NeonViolet)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Outer radial glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColors.first().copy(alpha = 0.34f + reactiveBoost * 0.25f),
                        ringColors.last().copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * (1.02f * pulse)
                ),
                radius = radius,
                center = center
            )

            // Dual side equalizer bars (like reference mockup)
            val barCount = 10
            val barWidth = 3.dp.toPx()
            val gap = 5.dp.toPx()
            for (i in 0 until barCount) {
                val wave = if (orbPhase == OrbPhase.OFF || orbPhase == OrbPhase.PAUSED) {
                    0.18f
                } else {
                    val phaseShift = (rotationAngle * 0.08f) + i * 0.65f
                    (0.32f + 0.68f * ((sin(phaseShift.toDouble()).toFloat() + 1f) / 2f)) * (0.45f + reactiveBoost * 0.7f)
                }
                val barHeight = (radius * 0.55f) * wave
                val leftX = (center.x - radius * 0.88f) - i * gap
                val rightX = (center.x + radius * 0.88f) + i * gap
                val color = if (i % 2 == 0) ElectricBlue.copy(alpha = 0.75f) else NeonPurple.copy(alpha = 0.75f)
                if (leftX > 0f) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(leftX, center.y - barHeight / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                if (rightX < this.size.width) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(rightX, center.y - barHeight / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }

            // Rotating 3D-feel dual orbital rings
            rotate(degrees = rotationAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(ringColors + ringColors.first()),
                    startAngle = 0f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.84f, center.y - radius * 0.84f),
                    size = Size(radius * 1.68f, radius * 1.68f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            rotate(degrees = -rotationAngle * 1.4f, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(ringColors.reversed() + ringColors.last()),
                    startAngle = 45f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.75f, center.y - radius * 0.75f),
                    size = Size(radius * 1.50f, radius * 1.50f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        if (showAvatar) {
            Image(
                painter = painterResource(id = R.drawable.img_aiko_avatar_1796976501379),
                contentDescription = stringResource(id = R.string.cd_aiko_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size * 0.66f)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(ElectricBlue, NeonPurple, NeonMagenta)),
                        shape = CircleShape
                    )
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_aiko_logo_transparent),
                contentDescription = stringResource(id = R.string.cd_aiko_logo),
                modifier = Modifier.size(size * 0.60f)
            )
        }
    }
}
