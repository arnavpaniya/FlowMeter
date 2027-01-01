package com.arnav.flowmeter.theme.dark

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import com.arnav.flowmeter.theme.withFlowMeterTokens

/** Built on each call so Material components pick up the current accent. */
fun flowMeterDarkColorScheme(): ColorScheme = darkColorScheme().withFlowMeterTokens()
