// ui/theme/Motion.kt
package com.quantum_prof.vtscansuite.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

/**
 * Motion tokens tuned for crisp 60/120fps AMOLED transitions without dead pauses.
 */
object Motion {
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    const val DurationShort = 150
    const val DurationMedium = 210
    const val DurationLong = 320
}

/**
 * Fast top-level crossfade without full-screen scale churn or dead delay.
 */
fun fadeThrough(): ContentTransform =
    fadeIn(tween(Motion.DurationMedium, easing = Motion.EmphasizedDecelerate))
        .togetherWith(fadeOut(tween(110, easing = Motion.Standard)))

/**
 * Instant-feeling crossfade for bottom-nav tab switches (Scan / History / Settings).
 */
fun tabCrossfade(): ContentTransform =
    fadeIn(tween(Motion.DurationShort, easing = Motion.Standard))
        .togetherWith(fadeOut(tween(90, easing = Motion.Standard)))

/**
 * Crisp directional push/pop transition for detail sub-pages and drill-in screens.
 */
fun subPageTransition(forward: Boolean): ContentTransform =
    if (forward) {
        (slideInHorizontally(tween(Motion.DurationMedium, easing = Motion.EmphasizedDecelerate)) { it / 10 } +
            fadeIn(tween(Motion.DurationMedium, easing = Motion.Standard)))
            .togetherWith(
                slideOutHorizontally(tween(170, easing = Motion.EmphasizedAccelerate)) { -it / 14 } +
                    fadeOut(tween(120, easing = Motion.Standard))
            )
    } else {
        (slideInHorizontally(tween(Motion.DurationMedium, easing = Motion.EmphasizedDecelerate)) { -it / 14 } +
            fadeIn(tween(Motion.DurationMedium, easing = Motion.Standard)))
            .togetherWith(
                slideOutHorizontally(tween(170, easing = Motion.EmphasizedAccelerate)) { it / 10 } +
                    fadeOut(tween(120, easing = Motion.Standard))
            )
    }
