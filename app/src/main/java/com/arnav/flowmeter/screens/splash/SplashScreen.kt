package com.arnav.flowmeter.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.logo.FlowMeterLogo
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.ui.theme.FlowMeterTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Modern Fluid Orbital Preloader with smooth hydro-wave backdrop,
 * spring-damped logo reveal, sweeping orbital arc, and left-to-right progress bar.
 */
@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Long = 1650L
) {
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val progressAnim = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_motion")

    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(350, easing = FastOutSlowInEasing))
        }
        launch {
            delay(100)
            textAlpha.animateTo(1f, animationSpec = tween(400, easing = FastOutSlowInEasing))
        }
        launch {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween((durationMillis - 200).toInt(), easing = FastOutSlowInEasing)
            )
        }

        delay(durationMillis)
        onSplashFinished()
    }

    val statusText = when {
        progressAnim.value < 0.45f -> "Initializing flow engine..."
        progressAnim.value < 0.85f -> "Syncing telemetry stream..."
        else -> "Ready"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FlowMeterColors.BackgroundDark),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient glow + bottom fluid wave silhouette
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h * 0.44f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FlowMeterColors.ElectricBlue.copy(alpha = 0.28f * glowPulse),
                        FlowMeterColors.CyanAccent.copy(alpha = 0.10f * glowPulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = 190.dp.toPx()
                ),
                radius = 190.dp.toPx(),
                center = center
            )

            // Subtle dual hydro-wave at bottom of preloader
            val waveBaseY = h * 0.88f
            val wavePath = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w) {
                    val p = x / w
                    val y = waveBaseY +
                        sin((p * 2.2 * Math.PI) + wavePhase).toFloat() * 14.dp.toPx() +
                        sin((p * 4.0 * Math.PI) - wavePhase * 0.8).toFloat() * 5.dp.toPx()
                    lineTo(x, y)
                    x += 6f
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = wavePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        FlowMeterColors.ElectricBlue.copy(alpha = 0.14f),
                        FlowMeterColors.CyanAccent.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    startY = waveBaseY - 20.dp.toPx(),
                    endY = h
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // CENTER LOGO + ORBITAL RING + WORDMARK
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(156.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Sweeping dual orbital arcs around the logo
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(logoAlpha.value)
                    ) {
                        val stroke = 2.5.dp.toPx()
                        val inset = 6.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val topLeft = Offset(inset, inset)

                        // Faint track ring
                        drawArc(
                            color = FlowMeterColors.CyanAccent.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Primary sweeping arc
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    FlowMeterColors.ElectricBlue,
                                    FlowMeterColors.CyanAccent,
                                    FlowMeterColors.AquaGlow
                                )
                            ),
                            startAngle = orbitAngle,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )

                        // Secondary counter-arc
                        drawArc(
                            color = FlowMeterColors.CyanAccent.copy(alpha = 0.45f),
                            startAngle = -orbitAngle * 0.7f + 180f,
                            sweepAngle = 55f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .scale(logoScale.value)
                            .alpha(logoAlpha.value)
                            .shadow(
                                elevation = 24.dp,
                                shape = RoundedCornerShape(30.dp),
                                spotColor = FlowMeterColors.ElectricBlue.copy(alpha = 0.65f * glowPulse),
                                ambientColor = FlowMeterColors.CyanAccent.copy(alpha = 0.30f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        FlowMeterLogo(
                            size = 108.dp,
                            showContainer = true
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Column(
                    modifier = Modifier.alpha(textAlpha.value),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "FlowMeter",
                        style = FlowMeterTypography.AppBrandTitle.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = FlowMeterColors.TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Smart Water Telemetry",
                        style = FlowMeterTypography.GreetingSubtext.copy(
                            fontSize = 14.sp,
                            letterSpacing = 0.3.sp,
                            color = FlowMeterColors.TextSecondary
                        )
                    )
                }
            }

            // SLEEK LEFT-TO-RIGHT LINEAR PROGRESS BAR + STATUS
            Column(
                modifier = Modifier
                    .padding(bottom = 52.dp)
                    .alpha(textAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(FlowMeterColors.CardBorderSubtle)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = progressAnim.value.coerceIn(0.05f, 1f))
                            .clip(CircleShape)
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        FlowMeterColors.DeepBlue,
                                        FlowMeterColors.ElectricBlue,
                                        FlowMeterColors.CyanAccent
                                    )
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(FlowMeterColors.CyanAccent.copy(alpha = glowPulse))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        style = FlowMeterTypography.CardFooterText.copy(
                            fontSize = 11.sp,
                            color = FlowMeterColors.TextSecondary
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0F19)
@Composable
fun SplashScreenPreview() {
    FlowMeterTheme {
        SplashScreen(onSplashFinished = {})
    }
}
