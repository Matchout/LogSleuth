package io.github.shiaho777.logsleuth.app.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import ui.feice.mochi.anim.MochiMotions

internal object SleuthMotion : MotionScheme by MotionScheme.expressive() {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.86f, stiffness = MochiMotions.stiffnessFor(0.34f))

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> =
        tween(durationMillis = 150, easing = FastOutSlowInEasing)

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> =
        tween(durationMillis = 120, easing = FastOutLinearInEasing)

    fun <T> spatial(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.86f, stiffness = MochiMotions.stiffnessFor(0.34f), visibilityThreshold = visibilityThreshold)

    fun enter(offset: Int) = fadeIn(defaultEffectsSpec()) +
        slideInHorizontally(mochiSpring<IntOffset>(0.42f, 1f)) { offset }

    fun exit(offset: Int) = fadeOut(fastEffectsSpec()) +
        slideOutHorizontally(mochiSpring<IntOffset>(0.34f, 1f)) { -offset }

    fun swap(offset: Int) = ContentTransform(
        targetContentEnter = enter(offset),
        initialContentExit = exit(offset),
        sizeTransform = SizeTransform { _, _ -> mochiSpring<IntSize>(0.28f, 1f) },
    )

    fun expandRail() =
        expandHorizontally(mochiSpring<IntSize>(0.34f, 1f), expandFrom = Alignment.End) + fadeIn(defaultEffectsSpec())

    fun collapseRail() =
        shrinkHorizontally(mochiSpring<IntSize>(0.28f, 1f), shrinkTowards = Alignment.End) + fadeOut(fastEffectsSpec())

    fun expand(from: Alignment.Vertical = Alignment.Top) =
        expandVertically(mochiSpring<IntSize>(0.28f, 1f), expandFrom = from) + fadeIn(defaultEffectsSpec())

    fun collapse(towards: Alignment.Vertical = Alignment.Top) =
        shrinkVertically(mochiSpring<IntSize>(0.28f, 1f), shrinkTowards = towards) + fadeOut(fastEffectsSpec())

    private fun <T> mochiSpring(response: Float, damping: Float): FiniteAnimationSpec<T> =
        spring(dampingRatio = damping, stiffness = MochiMotions.stiffnessFor(response))
}
