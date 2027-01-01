package com.arnav.flowmeter.theme.light

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import com.arnav.flowmeter.theme.withFlowMeterTokens

/** Built on each call so Material components pick up the current accent. */
fun flowMeterLightColorScheme(): ColorScheme = lightColorScheme().withFlowMeterTokens()
