package com.arnav.flowmeter.branding.logo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.R
import com.arnav.flowmeter.branding.colors.FlowMeterColors

/**
 * The FlowMeter mark: a water drop with a meter dial cut out of it.
 * With [showContainer] it sits on the brand tile; without, it is the bare mark.
 */
@Composable
fun FlowMeterLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    showContainer: Boolean = true
) {
    val container = if (showContainer) {
        Modifier
            .clip(RoundedCornerShape(size * 0.26f))
            .background(FlowMeterColors.Brand)
            .padding(size * 0.16f)
    } else {
        Modifier
    }
    Box(modifier = modifier.size(size).then(container), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.flowmeter_mark),
            contentDescription = "FlowMeter",
            modifier = Modifier.fillMaxSize()
        )
    }
}
