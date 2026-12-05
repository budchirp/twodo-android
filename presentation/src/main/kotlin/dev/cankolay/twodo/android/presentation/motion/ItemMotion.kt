package dev.cankolay.twodo.android.presentation.motion

import androidx.compose.animation.core.CubicBezierEasing

internal const val ItemExpandDurationMillis = 420
internal const val ItemReturnDurationMillis = 380

internal val ItemExpandEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
internal val ItemReturnEasing = CubicBezierEasing(0.2f, 0f, 0.2f, 1f)

internal const val ItemDetailEnterDurationMillis = 260
internal const val ItemDetailEnterDelayMillis = 60
internal const val ItemCardEnterDurationMillis = 160
internal const val ItemCardEnterDelayMillis = 140
internal const val ItemExitDurationMillis = 180
internal const val ItemDetailExitDelayMillis = 100

internal const val TaskGridResizeDurationMillis = 300
