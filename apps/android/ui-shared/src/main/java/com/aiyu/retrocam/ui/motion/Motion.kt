package com.aiyu.retrocam.ui.motion

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext

/** Set by the nav host's `SharedTransitionLayout`. Null in previews and tests, where shared modifiers do nothing. */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The current destination's enter/exit scope, set by [NavScreen]. */
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Wrap each destination's content so shared elements inside it know which transition they belong to. */
@Composable
fun NavScreen(scope: AnimatedVisibilityScope, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalNavAnimatedScope provides scope, content = content)

/** True when the user turned animations off (Accessibility, "Remove animations"). Decorative motion must stop. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Container transform between screens: the element with the same [key] on the next screen grows out of this one.
 * Content crossfades and the bounds follow a soft spring the eye can track; under reduced motion they jump.
 * [clip] is the shape the element keeps while it flies in the overlay.
 */
@Composable
fun Modifier.sharedBoundsOrSelf(key: Any, clip: Shape = RectangleShape): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val anim = LocalNavAnimatedScope.current ?: return this
    val reduced = rememberReducedMotion()
    return with(shared) {
        this@sharedBoundsOrSelf.sharedBounds(
            rememberSharedContentState(key),
            animatedVisibilityScope = anim,
            boundsTransform = { _, _ -> if (reduced) snap() else spring(dampingRatio = 0.85f, stiffness = 260f) },
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
            clipInOverlayDuringTransition = OverlayClip(clip),
        )
    }
}

/** Same element on both screens (identical content, e.g. the wordmark): it moves, nothing crossfades. */
@Composable
fun Modifier.sharedElementOrSelf(key: Any): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val anim = LocalNavAnimatedScope.current ?: return this
    val reduced = rememberReducedMotion()
    return with(shared) {
        this@sharedElementOrSelf.sharedElement(
            rememberSharedContentState(key),
            animatedVisibilityScope = anim,
            boundsTransform = { _, _ -> if (reduced) snap() else spring(dampingRatio = 0.85f, stiffness = 260f) },
        )
    }
}
