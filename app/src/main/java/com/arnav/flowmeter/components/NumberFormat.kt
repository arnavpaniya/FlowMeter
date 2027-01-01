package com.arnav.flowmeter.components

import java.util.Locale

/** On-screen numbers with thousands separators. Exports keep FlowClassifier.formatDecimal, which has none. */
fun displayNumber(value: Double, decimals: Int): String =
    if (value.isFinite()) String.format(Locale.US, "%,.${decimals}f", value) else "—"
