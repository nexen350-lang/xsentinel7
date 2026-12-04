// ui/util/Interactions.kt
package com.quantum_prof.vtscansuite.ui.util

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Animated press scale delivering a subtle spring compression on tap,
 * exposed as [State] so [scaleOnPress] only invalidates the graphics layer.
 */
@Composable
fun pressScaleState(
    interactionSource: MutableInteractionSource,
    scaleDown: Float = 0.97f
): State<Float> {
    val pressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
}

/**
 * Animated press scale delivering a subtle spring compression on tap.
 */
@Composable
fun pressScale(
    interactionSource: MutableInteractionSource,
    scaleDown: Float = 0.97f
): Float = pressScaleState(interactionSource, scaleDown).value

/** Convenience modifier applying [pressScaleState] in the graphics layer without recomposing. */
fun Modifier.scaleOnPress(scale: State<Float>): Modifier =
    graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }

/** Convenience modifier applying [pressScale] in the graphics layer. */
fun Modifier.scaleOnPress(scale: Float): Modifier =
    graphicsLayer { scaleX = scale; scaleY = scale }

/**
 * Touch feedback modifier with ripple indication and press scale (without tap haptics).
 */
@Composable
fun Modifier.bounceClick(
    onClick: () -> Unit,
    enabled: Boolean = true,
    scaleDown: Float = 0.97f
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = pressScaleState(interactionSource, scaleDown)
    return this
        .scaleOnPress(scale)
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled
        ) {
            onClick()
        }
}
