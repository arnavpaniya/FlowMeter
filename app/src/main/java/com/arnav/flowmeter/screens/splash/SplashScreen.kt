package com.arnav.flowmeter.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.logo.FlowMeterLogo
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.ui.theme.FlowMeterTheme
import kotlinx.coroutines.delay

/** Brand moment that continues straight from the system launch screen, which uses the same colour. */
@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Long = 900L
) {
    val wordmarkAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        wordmarkAlpha.animateTo(1f, tween(250))
        delay(durationMillis - 250)
        onSplashFinished()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FlowMeterColors.Brand),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
    ) {
        FlowMeterLogo(size = 104.dp, showContainer = false)
        Text(
            text = "FlowMeter",
            style = FlowMeterTypography.ScreenTitle.copy(color = Color(0xFFF4FAFB)),
            modifier = Modifier.alpha(wordmarkAlpha.value)
        )
    }
}

@Preview
@Composable
private fun SplashScreenPreview() {
    FlowMeterTheme { SplashScreen(onSplashFinished = {}) }
}
