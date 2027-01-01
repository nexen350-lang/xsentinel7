// ui/components/ProgressAndButtons.kt
package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurfaceHigh
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextMuted
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes

// ============================================================================
//  FLAT PROGRESS BAR (Draw-phase only, zero per-frame recompositions)
// ============================================================================
@Composable
fun ExpressiveProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    color: Color = AppleBlue,
    trackColor: Color = AmoledSurfaceHigh,
    height: Dp = 4.dp
) {
    if (progress != null) {
        val animated = animateFloatAsState(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = tween(
                durationMillis = 260,
                easing = FastOutSlowInEasing
            ),
            label = "progress"
        )
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
        ) {
            val fillWidth = size.width * animated.value.coerceIn(0f, 1f)
            if (fillWidth > 0f) {
                val radius = size.height / 2f
                drawRoundRect(
                    color = color,
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
        }
    } else {
        val transition = rememberInfiniteTransition(label = "indeterminate")
        val t = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(1050, easing = FastOutSlowInEasing)
            ),
            label = "slide"
        )
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
        ) {
            val segmentWidth = size.width * 0.42f
            val startX = (size.width + segmentWidth) * t.value - segmentWidth
            val radius = size.height / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(startX, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = CornerRadius(radius, radius)
            )
        }
    }
}

// ============================================================================
//  FLAT BUTTON – Apple-style solid flat CTA with render-phase press-scale
// ============================================================================
@Composable
fun FlatButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = AppleBlue,
    contentColor: Color = AmoledTextPrimary,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 14.dp,
    fontSize: TextUnit = 15.sp,
    iconSize: Dp = 17.dp,
    iconSpacing: Dp = 6.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "ctaPress"
    )

    val shape = VetoShapes.Button
    val effectiveBg = if (enabled) containerColor else AmoledSurfaceHigh
    val effectiveContent = if (enabled) contentColor else AmoledTextMuted

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(effectiveBg, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current
            ) {
                onClick()
            }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = effectiveContent, modifier = Modifier.size(iconSize))
                Spacer(Modifier.width(iconSpacing))
            }
            Text(
                text = text,
                color = effectiveContent,
                fontWeight = FontWeight.Medium,
                fontSize = fontSize,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ============================================================================
//  FLAT OUTLINED BUTTON – subtle hairline border with colored text
// ============================================================================
@Composable
fun FlatOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    contentColor: Color = AppleBlue,
    borderColor: Color = AmoledDivider,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 13.dp,
    fontSize: TextUnit = 14.sp,
    iconSize: Dp = 17.dp,
    iconSpacing: Dp = 6.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "outlinedCtaPress"
    )

    val shape = VetoShapes.Button
    val effectiveContent = if (enabled) contentColor else AmoledTextMuted

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current
            ) {
                onClick()
            }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = effectiveContent, modifier = Modifier.size(iconSize))
                Spacer(Modifier.width(iconSpacing))
            }
            Text(
                text = text,
                color = effectiveContent,
                fontWeight = FontWeight.Medium,
                fontSize = fontSize,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
