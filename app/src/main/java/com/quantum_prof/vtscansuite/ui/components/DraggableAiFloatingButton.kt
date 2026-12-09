// ui/components/DraggableAiFloatingButton.kt
package com.quantum_prof.vtscansuite.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderSubtle
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import kotlin.math.roundToInt

/**
 * Self-contained circular 3D frosted-glass sphere floating AI button designed for pure black AMOLED.
 * Keeps the exact screen position, free-drag behavior, and frosted menu click action.
 */
@Composable
fun DraggableAiFloatingButton(
    hasReport: Boolean,
    reportLabel: String,
    onAnalyzeWithAi: () -> Unit,
    onCopyReport: () -> Unit,
    onExportReport: () -> Unit,
    onShareReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var menuExpanded by remember { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var hasMoved by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val fabSizeDp = 60.dp
    val fabSizePx = with(density) { fabSizeDp.toPx() }
    val defaultInsetRightPx = with(density) { 16.dp.toPx() }
    val defaultInsetBottomPx = with(density) { 104.dp.toPx() }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedState = isPressed || isDragging

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isDragging) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "aiSphereScale"
    )
    val glowBoost by animateFloatAsState(
        targetValue = if (pressedState) 1.55f else 1f,
        animationSpec = tween(durationMillis = if (pressedState) 110 else 280),
        label = "aiSphereGlowBoost"
    )

    val outerGlowBlue = Color(0xFF1E7BFF)
    val rimBlue = Color(0xFF3DA0FF)

    Box(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .onSizeChanged { containerSize = it }
    ) {
        if (containerSize.width > 0 && containerSize.height > 0) {
            val maxXPx = (containerSize.width - fabSizePx).coerceAtLeast(0f)
            val maxYPx = (containerSize.height - fabSizePx).coerceAtLeast(0f)
            val defaultX = (maxXPx - defaultInsetRightPx).coerceIn(0f, maxXPx)
            val defaultY = (maxYPx - defaultInsetBottomPx).coerceIn(0f, maxYPx)

            Box(
                modifier = Modifier
                    .offset {
                        val x = if (hasMoved) offsetX.coerceIn(0f, maxXPx) else defaultX
                        val y = if (hasMoved) offsetY.coerceIn(0f, maxYPx) else defaultY
                        IntOffset(x.roundToInt(), y.roundToInt())
                    }
                    .pointerInput(maxXPx, maxYPx, defaultX, defaultY) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false }
                        ) { change, dragAmount ->
                            change.consume()
                            if (!hasMoved) {
                                offsetX = defaultX
                                offsetY = defaultY
                                hasMoved = true
                            }
                            offsetX = (offsetX + dragAmount.x).coerceIn(0f, maxXPx)
                            offsetY = (offsetY + dragAmount.y).coerceIn(0f, maxYPx)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(fabSizeDp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .drawBehind {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f
                            val glowExtentPx = 18.dp.toPx() * (0.95f + 0.20f * (glowBoost - 1f))
                            val glowRadius = radius + glowExtentPx
                            val rimPeakAlpha = (0.34f * glowBoost).coerceAtMost(0.54f)
                            val outerFadeAlpha = (0.12f * glowBoost).coerceAtMost(0.24f)

                            // Subtle blue outer bloom concentrated around the circular edges
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Transparent,
                                        0.58f to outerGlowBlue.copy(alpha = outerFadeAlpha),
                                        0.76f to outerGlowBlue.copy(alpha = rimPeakAlpha),
                                        1.00f to Color.Transparent
                                    ),
                                    center = center,
                                    radius = glowRadius
                                ),
                                radius = glowRadius,
                                center = center
                            )

                            // Soft blurred perimeter ring hugging the outer edge
                            val ringBlurPx = 7.dp.toPx() * (0.95f + 0.15f * (glowBoost - 1f))
                            val ringStrokePx = 3.dp.toPx()
                            val ringAlpha = (0.50f * glowBoost).coerceAtMost(0.78f)
                            drawIntoCanvas { canvas ->
                                val ringPaint = Paint().asFrameworkPaint().apply {
                                    isAntiAlias = true
                                    style = android.graphics.Paint.Style.STROKE
                                    strokeWidth = ringStrokePx
                                    color = rimBlue.copy(alpha = ringAlpha).toArgb()
                                    maskFilter = BlurMaskFilter(ringBlurPx, BlurMaskFilter.Blur.NORMAL)
                                }
                                canvas.nativeCanvas.drawCircle(
                                    center.x,
                                    center.y,
                                    radius,
                                    ringPaint
                                )
                            }
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = outerGlowBlue.copy(alpha = 0.45f),
                            spotColor = outerGlowBlue.copy(alpha = 0.65f)
                        )
                ) {
                    Surface(
                        onClick = { menuExpanded = true },
                        interactionSource = interactionSource,
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        ) {
                            val w = size.width
                            val h = size.height
                            val center = Offset(w / 2f, h / 2f)
                            val radius = size.minDimension / 2f

                            // 1. Translucent smoked frosted-glass body (lets cards/content peek softly through)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color(0x6B4B5668), // soft smoky frost sheen (~42% alpha)
                                        0.56f to Color(0x7D1E232C), // smoked dark frosted glass (~49% alpha)
                                        1.00f to Color(0xA30E1626)  // deeper slate-navy glass edge (~64% alpha)
                                    ),
                                    center = Offset(w * 0.34f, h * 0.28f),
                                    radius = size.maxDimension * 0.78f
                                ),
                                radius = radius,
                                center = center
                            )

                            // 2. Frosted milky glass diffusion wash across the lens
                            drawCircle(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        Color(0xFF7CC0FF).copy(alpha = 0.05f),
                                        Color.White.copy(alpha = 0.03f)
                                    ),
                                    startY = 0f,
                                    endY = h
                                ),
                                radius = radius,
                                center = center
                            )

                            // 3. Subtle inner blue edge-bleed refraction near the glass perimeter
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Transparent,
                                        0.64f to Color.Transparent,
                                        0.89f to rimBlue.copy(alpha = 0.16f),
                                        1.00f to outerGlowBlue.copy(alpha = 0.34f)
                                    ),
                                    center = center,
                                    radius = radius
                                ),
                                radius = radius,
                                center = center
                            )

                            // 4. Soft white elliptical specular highlight at top-left
                            withTransform({
                                rotate(degrees = -28f, pivot = Offset(w * 0.32f, h * 0.24f))
                            }) {
                                val hlWidth = w * 0.44f
                                val hlHeight = h * 0.22f
                                val hlTopLeft = Offset(w * 0.32f - hlWidth / 2f, h * 0.24f - hlHeight / 2f)
                                drawOval(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.09f),
                                            Color.Transparent
                                        ),
                                        center = Offset(w * 0.32f, h * 0.24f),
                                        radius = hlWidth * 0.55f
                                    ),
                                    topLeft = hlTopLeft,
                                    size = Size(hlWidth, hlHeight)
                                )
                            }

                            // 5. Faint cool-blue inner reflection ellipse near the bottom rim
                            val refWidth = w * 0.52f
                            val refHeight = h * 0.16f
                            val refCenter = Offset(w * 0.50f, h * 0.85f)
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        rimBlue.copy(alpha = 0.20f),
                                        outerGlowBlue.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    center = refCenter,
                                    radius = refWidth * 0.55f
                                ),
                                topLeft = Offset(refCenter.x - refWidth / 2f, refCenter.y - refHeight / 2f),
                                size = Size(refWidth, refHeight)
                            )

                            // 6. Four-point sparkle star + top-right mini sparkle + soft icy-blue aura
                            val mainCenter = Offset(w * 0.47f, h * 0.52f)
                            val mainRadius = w * 0.23f
                            val mainStar = buildFourPointSparklePath(
                                cx = mainCenter.x,
                                cy = mainCenter.y,
                                radius = mainRadius,
                                waistFactor = 0.24f
                            )

                            val miniCenter = Offset(w * 0.69f, h * 0.31f)
                            val miniRadius = w * 0.085f
                            val miniStar = buildFourPointSparklePath(
                                cx = miniCenter.x,
                                cy = miniCenter.y,
                                radius = miniRadius,
                                waistFactor = 0.26f
                            )

                            val starBlurPx = 5.dp.toPx() * (0.95f + 0.25f * (glowBoost - 1f))
                            val starGlowAlpha = (0.58f * glowBoost).coerceAtMost(0.86f)
                            drawIntoCanvas { canvas ->
                                val glowPaint = Paint().asFrameworkPaint().apply {
                                    isAntiAlias = true
                                    color = rimBlue.copy(alpha = starGlowAlpha).toArgb()
                                    maskFilter = BlurMaskFilter(starBlurPx, BlurMaskFilter.Blur.NORMAL)
                                }
                                canvas.nativeCanvas.drawPath(mainStar.asAndroidPath(), glowPaint)
                                canvas.nativeCanvas.drawPath(miniStar.asAndroidPath(), glowPaint)
                            }

                            val starGradient = Brush.verticalGradient(
                                colors = listOf(Color(0xFFF2F8FF), Color(0xFF9AD0FF)),
                                startY = mainCenter.y - mainRadius,
                                endY = mainCenter.y + mainRadius
                            )
                            drawPath(path = mainStar, brush = starGradient)

                            val miniStarGradient = Brush.verticalGradient(
                                colors = listOf(Color(0xFFF2F8FF), Color(0xFF9AD0FF)),
                                startY = miniCenter.y - miniRadius,
                                endY = miniCenter.y + miniRadius
                            )
                            drawPath(path = miniStar, brush = miniStarGradient)

                            // 7. Crisp frosted glass rim stroke: icy white top-left -> luminous #3DA0FF/#1E7BFF bottom-right
                            val rimStrokePx = 1.4.dp.toPx()
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.White.copy(alpha = 0.80f),
                                        0.42f to Color(0xFF8CC8FF).copy(alpha = 0.68f),
                                        1.00f to outerGlowBlue.copy(alpha = 0.84f)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(w, h)
                                ),
                                radius = radius - rimStrokePx / 2f,
                                center = center,
                                style = Stroke(width = rimStrokePx)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = VetoShapes.Input,
                    containerColor = Color(0xF0202024),
                    border = BorderStroke(0.75.dp, GlassBorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(
                            text = if (hasReport) "Last report" else "No report yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppleBlue,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (hasReport) reportLabel.ifBlank { "Scan report" } else "Open or run a scan first",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmoledTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 0.5.dp,
                        color = AmoledDivider
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Analyze with Gemini AI",
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = ApplePurple
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onAnalyzeWithAi()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Copy report & prompt",
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = AppleBlue
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onCopyReport()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Export report",
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = AppleBlue
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onExportReport()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Share report",
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = ApplePurple
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onShareReport()
                        }
                    )
                }
            }
        }
    }
}

private fun buildFourPointSparklePath(
    cx: Float,
    cy: Float,
    radius: Float,
    waistFactor: Float
): Path {
    val waist = radius * waistFactor
    return Path().apply {
        moveTo(cx, cy - radius)
        cubicTo(
            cx + waist * 0.35f, cy - waist,
            cx + waist, cy - waist * 0.35f,
            cx + radius, cy
        )
        cubicTo(
            cx + waist, cy + waist * 0.35f,
            cx + waist * 0.35f, cy + waist,
            cx, cy + radius
        )
        cubicTo(
            cx - waist * 0.35f, cy + waist,
            cx - waist, cy + waist * 0.35f,
            cx - radius, cy
        )
        cubicTo(
            cx - waist, cy - waist * 0.35f,
            cx - waist * 0.35f, cy - waist,
            cx, cy - radius
        )
        close()
    }
}
