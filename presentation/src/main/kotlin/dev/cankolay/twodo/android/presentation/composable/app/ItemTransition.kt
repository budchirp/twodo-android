package dev.cankolay.twodo.android.presentation.composable.app

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.scaleToBounds
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import dev.cankolay.twodo.android.presentation.composable.rememberDeviceCornerRadius
import dev.cankolay.twodo.android.presentation.composition.LocalItemTransitionScope
import dev.cankolay.twodo.android.presentation.motion.ItemCardEnterDelayMillis
import dev.cankolay.twodo.android.presentation.motion.ItemCardEnterDurationMillis
import dev.cankolay.twodo.android.presentation.motion.ItemDetailEnterDelayMillis
import dev.cankolay.twodo.android.presentation.motion.ItemDetailEnterDurationMillis
import dev.cankolay.twodo.android.presentation.motion.ItemDetailExitDelayMillis
import dev.cankolay.twodo.android.presentation.motion.ItemExitDurationMillis
import dev.cankolay.twodo.android.presentation.motion.ItemExpandDurationMillis
import dev.cankolay.twodo.android.presentation.motion.ItemExpandEasing
import dev.cankolay.twodo.android.presentation.motion.ItemReturnDurationMillis
import dev.cankolay.twodo.android.presentation.motion.ItemReturnEasing

private val ItemCardCorner = 24.dp

@Composable
internal fun ItemTransition(
    key: String?,
    detail: Boolean,
    modifier: Modifier = Modifier,
    rotation: Float = 0f,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scope = LocalItemTransitionScope.current

    if (scope == null || key == null || !enabled) {
        Box(modifier = modifier.rotate(if (detail) 0f else rotation)) { content() }
        return
    }

    val visibility = LocalNavAnimatedContentScope.current
    val screenCorner = rememberDeviceCornerRadius()
    val corner by
    visibility.transition.animateDp(
        transitionSpec = {
            itemMorphSpec(expanding = (targetState == EnterExitState.Visible) == detail)
        },
        label = "itemCorner",
    ) { state ->
        if ((state == EnterExitState.Visible) == detail) screenCorner else ItemCardCorner
    }
    val angle by
    visibility.transition.animateFloat(
        transitionSpec = {
            itemMorphSpec(expanding = (targetState == EnterExitState.Visible) == detail)
        },
        label = "itemRotation",
    ) { state ->
        if ((state == EnterExitState.Visible) == detail) 0f else rotation
    }
    val shape = RoundedCornerShape(size = corner)

    with(scope) {
        Box(
            modifier =
                Modifier
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(key = key),
                        animatedVisibilityScope = visibility,
                        enter =
                            fadeIn(
                                animationSpec =
                                    tween(
                                        durationMillis =
                                            if (detail) ItemDetailEnterDurationMillis
                                            else ItemCardEnterDurationMillis,
                                        delayMillis =
                                            if (detail) ItemDetailEnterDelayMillis
                                            else ItemCardEnterDelayMillis,
                                        easing = LinearOutSlowInEasing,
                                    )
                            ),
                        exit =
                            fadeOut(
                                animationSpec =
                                    tween(
                                        durationMillis = ItemExitDurationMillis,
                                        delayMillis =
                                            if (detail) ItemDetailExitDelayMillis else 0,
                                        easing = FastOutLinearInEasing,
                                    )
                            ),
                        boundsTransform = { initial, target ->
                            itemMorphSpec(
                                expanding =
                                    target.width * target.height >= initial.width * initial.height
                            )
                        },
                        resizeMode =
                            scaleToBounds(
                                contentScale = ContentScale.FillWidth,
                                alignment = Alignment.TopStart,
                            ),
                        clipInOverlayDuringTransition = OverlayClip(clipShape = shape),
                    )
                    .then(modifier)
                    .rotate(angle)
                    .clip(shape)
        ) {
            content()
        }
    }
}

private fun <T> itemMorphSpec(expanding: Boolean): TweenSpec<T> =
    tween(
        durationMillis = if (expanding) ItemExpandDurationMillis else ItemReturnDurationMillis,
        easing = if (expanding) ItemExpandEasing else ItemReturnEasing,
    )
