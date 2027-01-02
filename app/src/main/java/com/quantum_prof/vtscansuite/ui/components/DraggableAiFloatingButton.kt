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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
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
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderSubtle
import com.quantum_prof.vtscansuite.ui.theme.GlassMenuFill
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import kotlin.math.roundToInt

/**
 * Self-contained Apple Music Mini-Player–inspired frosted-glass capsule AI button ("Ask AI")
 * with a glowing dual-tone red & blue sparkle star whose light scatters through the dark glass.
 * Preserves free-drag behavior, safe bounds clamping, and the frosted dropdown menu.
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
    var pillSize by remember { mutableStateOf(IntSize.Zero) }
    var hasMoved by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val pillHeightDp = 50.dp
    val orbSizeDp = 32.dp
    val fallbackPillWidthPx = with(density) { 122.dp.toPx() }
    val pillHeightPx = with(density) { pillHeightDp.toPx() }
    val defaultInsetRightPx = with(density) { 16.dp.toPx() }
    val defaultInsetBottomPx = with(density) { 104.dp.toPx() }
    val capsuleShape = remember { RoundedCornerShape(50) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedState = isPressed || isDragging

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isDragging) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "aiPillScale"
    )
    val glowBoost by animateFloatAsState(
        targetValue = if (pressedState) 1.45f else 1f,
        animationSpec = tween(durationMillis = if (pressedState) 110 else 280),
        label = "aiPillGlowBoost"
    )

    val glowBlue = Color(0xFF1E88FF)
    val brightBlue = Color(0xFF5BB8FF)
    val glowRed = Color(0xFFFA243C)
    val brightRed = Color(0xFFFF4D6A)

    Box(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .onSizeChanged { containerSize = it }
    ) {
        if (containerSize.width > 0 && containerSize.height > 0) {
            val effectivePillWidth = if (pillSize.width > 0) pillSize.width.toFloat() else fallbackPillWidthPx
            val effectivePillHeight = if (pillSize.height > 0) pillSize.height.toFloat() else pillHeightPx
            val maxXPx = (containerSize.width - effectivePillWidth).coerceAtLeast(0f)
            val maxYPx = (containerSize.height - effectivePillHeight).coerceAtLeast(0f)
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
                        .onSizeChanged { pillSize = it }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .drawBehind {
                            val h = size.height
                            val orbCenterX = 9.dp.toPx() + orbSizeDp.toPx() / 2f
                            val haloBlueAlpha = (0.28f * glowBoost).coerceAtMost(0.46f)
                            val haloRedAlpha = (0.26f * glowBoost).coerceAtMost(0.44f)
                            val haloRadius = h * 0.96f

                            // Soft dual-tone blue & crimson outer bloom cast behind the left glass edge
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glowBlue.copy(alpha = haloBlueAlpha),
                                        glowBlue.copy(alpha = haloBlueAlpha * 0.35f),
                                        Color.Transparent
                                    ),
                                    center = Offset(orbCenterX - 5.dp.toPx(), h * 0.36f),
                                    radius = haloRadius
                                ),
                                radius = haloRadius,
                                center = Offset(orbCenterX - 5.dp.toPx(), h * 0.36f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        glowRed.copy(alpha = haloRedAlpha),
                                        glowRed.copy(alpha = haloRedAlpha * 0.35f),
                                        Color.Transparent
                                    ),
                                    center = Offset(orbCenterX + 8.dp.toPx(), h * 0.66f),
                                    radius = haloRadius * 0.95f
                                ),
                                radius = haloRadius * 0.95f,
                                center = Offset(orbCenterX + 8.dp.toPx(), h * 0.66f)
                            )
                        }
                        .shadow(
                            elevation = 14.dp,
                            shape = capsuleShape,
                            clip = false,
                            ambientColor = glowBlue.copy(alpha = 0.32f),
                            spotColor = glowRed.copy(alpha = 0.34f)
                        )
                ) {
                    Surface(
                        onClick = { menuExpanded = true },
                        interactionSource = interactionSource,
                        modifier = Modifier.height(pillHeightDp),
                        shape = capsuleShape,
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(capsuleShape)
                                .drawBehind {
                                    val w = size.width
                                    val h = size.height
                                    val corner = CornerRadius(h / 2f, h / 2f)
                                    val orbCenterX = 9.dp.toPx() + orbSizeDp.toPx() / 2f
                                    val rimWidthPx = 1.1.dp.toPx()

                                    // 1. Dark smoked translucent frosted-glass capsule base
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xA6292E38), // smoky frosted highlight edge
                                                Color(0xB315171D), // smoked glass core
                                                Color(0xC70C0E13)  // deep translucent bottom
                                            )
                                        ),
                                        cornerRadius = corner,
                                        size = Size(w, h)
                                    )

                                    // 2. Internal red & blue light scatter diffusing through the frosted glass
                                    val scatterBlueAlpha = (0.24f * glowBoost).coerceAtMost(0.40f)
                                    val scatterRedAlpha = (0.22f * glowBoost).coerceAtMost(0.38f)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                glowBlue.copy(alpha = scatterBlueAlpha),
                                                glowBlue.copy(alpha = scatterBlueAlpha * 0.32f),
                                                Color.Transparent
                                            ),
                                            center = Offset(orbCenterX - 4.dp.toPx(), h * 0.34f),
                                            radius = h * 0.98f
                                        ),
                                        radius = h * 0.98f,
                                        center = Offset(orbCenterX - 4.dp.toPx(), h * 0.34f)
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                glowRed.copy(alpha = scatterRedAlpha),
                                                glowRed.copy(alpha = scatterRedAlpha * 0.30f),
                                                Color.Transparent
                                            ),
                                            center = Offset(orbCenterX + 12.dp.toPx(), h * 0.68f),
                                            radius = h * 1.05f
                                        ),
                                        radius = h * 1.05f,
                                        center = Offset(orbCenterX + 12.dp.toPx(), h * 0.68f)
                                    )

                                    // 3. Soft milky frosted sheen over the upper half of the capsule
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.00f to Color.White.copy(alpha = 0.16f),
                                                0.45f to Color.White.copy(alpha = 0.05f),
                                                1.00f to Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = h * 0.62f
                                        ),
                                        cornerRadius = corner,
                                        size = Size(w, h)
                                    )

                                    // 4. Razor-thin optical glass rim: icy white top-left -> subtle blue/red refraction -> smoked silver bottom-right
                                    drawRoundRect(
                                        brush = Brush.linearGradient(
                                            colorStops = arrayOf(
                                                0.00f to Color.White.copy(alpha = 0.64f),
                                                0.24f to brightBlue.copy(alpha = 0.42f),
                                                0.54f to Color.White.copy(alpha = 0.24f),
                                                0.80f to brightRed.copy(alpha = 0.28f),
                                                1.00f to Color.White.copy(alpha = 0.20f)
                                            ),
                                            start = Offset.Zero,
                                            end = Offset(w, h)
                                        ),
                                        topLeft = Offset(rimWidthPx / 2f, rimWidthPx / 2f),
                                        size = Size(w - rimWidthPx, h - rimWidthPx),
                                        cornerRadius = CornerRadius((h - rimWidthPx) / 2f, (h - rimWidthPx) / 2f),
                                        style = Stroke(width = rimWidthPx)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 9.dp, end = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                // Left miniature frosted orb holding the glowing red & blue sparkle star
                                Canvas(
                                    modifier = Modifier
                                        .size(orbSizeDp)
                                        .clip(CircleShape)
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    val center = Offset(w / 2f, h / 2f)
                                    val radius = size.minDimension / 2f

                                    // Recessed translucent glass orb backdrop
                                    drawCircle(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                glowBlue.copy(alpha = 0.26f),
                                                Color(0x8A12151C),
                                                glowRed.copy(alpha = 0.24f)
                                            ),
                                            start = Offset.Zero,
                                            end = Offset(w, h)
                                        ),
                                        radius = radius,
                                        center = center
                                    )

                                    // Curved top-left specular glass glint inside the orb
                                    withTransform({
                                        rotate(degrees = -28f, pivot = Offset(w * 0.30f, h * 0.24f))
                                    }) {
                                        val hlW = w * 0.50f
                                        val hlH = h * 0.24f
                                        drawOval(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.28f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(w * 0.30f, h * 0.24f),
                                                radius = hlW * 0.55f
                                            ),
                                            topLeft = Offset(w * 0.30f - hlW / 2f, h * 0.24f - hlH / 2f),
                                            size = Size(hlW, hlH)
                                        )
                                    }

                                    // Dual-tone glowing red & blue sparkle stars
                                    val mainCenter = Offset(w * 0.46f, h * 0.53f)
                                    val mainRadius = w * 0.30f
                                    val mainStar = buildFourPointSparklePath(
                                        cx = mainCenter.x,
                                        cy = mainCenter.y,
                                        radius = mainRadius,
                                        waistFactor = 0.24f
                                    )

                                    val miniCenter = Offset(w * 0.72f, h * 0.28f)
                                    val miniRadius = w * 0.115f
                                    val miniStar = buildFourPointSparklePath(
                                        cx = miniCenter.x,
                                        cy = miniCenter.y,
                                        radius = miniRadius,
                                        waistFactor = 0.26f
                                    )

                                    val starBlurPx = 4.5.dp.toPx() * (0.95f + 0.25f * (glowBoost - 1f))
                                    val starGlowAlpha = (0.80f * glowBoost).coerceAtMost(0.98f)
                                    val shiftPx = 1.6.dp.toPx()

                                    drawIntoCanvas { canvas ->
                                        val blueGlowPaint = Paint().asFrameworkPaint().apply {
                                            isAntiAlias = true
                                            color = glowBlue.copy(alpha = starGlowAlpha).toArgb()
                                            maskFilter = BlurMaskFilter(starBlurPx, BlurMaskFilter.Blur.NORMAL)
                                        }
                                        val redGlowPaint = Paint().asFrameworkPaint().apply {
                                            isAntiAlias = true
                                            color = glowRed.copy(alpha = starGlowAlpha).toArgb()
                                            maskFilter = BlurMaskFilter(starBlurPx, BlurMaskFilter.Blur.NORMAL)
                                        }
                                        val mainPath = mainStar.asAndroidPath()
                                        val miniPath = miniStar.asAndroidPath()

                                        canvas.nativeCanvas.save()
                                        canvas.nativeCanvas.translate(-shiftPx, -shiftPx * 0.75f)
                                        canvas.nativeCanvas.drawPath(mainPath, blueGlowPaint)
                                        canvas.nativeCanvas.drawPath(miniPath, blueGlowPaint)
                                        canvas.nativeCanvas.restore()

                                        canvas.nativeCanvas.save()
                                        canvas.nativeCanvas.translate(shiftPx, shiftPx * 0.75f)
                                        canvas.nativeCanvas.drawPath(mainPath, redGlowPaint)
                                        canvas.nativeCanvas.drawPath(miniPath, redGlowPaint)
                                        canvas.nativeCanvas.restore()
                                    }

                                    // Luminous red -> white-lavender core -> blue gradient fill on the main star
                                    drawPath(
                                        path = mainStar,
                                        brush = Brush.linearGradient(
                                            colorStops = arrayOf(
                                                0.00f to brightBlue,
                                                0.28f to glowBlue,
                                                0.50f to Color(0xFFF6EEFF),
                                                0.74f to brightRed,
                                                1.00f to glowRed
                                            ),
                                            start = Offset(mainCenter.x - mainRadius, mainCenter.y - mainRadius),
                                            end = Offset(mainCenter.x + mainRadius, mainCenter.y + mainRadius)
                                        )
                                    )

                                    // Soft white luminous core glint so the glass refraction sparkles
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.72f),
                                                Color.Transparent
                                            ),
                                            center = mainCenter,
                                            radius = mainRadius * 0.42f
                                        ),
                                        radius = mainRadius * 0.42f,
                                        center = mainCenter
                                    )

                                    // Companion mini star in glowing red-to-blue tint
                                    drawPath(
                                        path = miniStar,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color(0xFFFFD6E0), brightRed, brightBlue),
                                            start = Offset(miniCenter.x - miniRadius, miniCenter.y - miniRadius),
                                            end = Offset(miniCenter.x + miniRadius, miniCenter.y + miniRadius)
                                        )
                                    )

                                    // Crisp dual-tone optical rim hugging the orb
                                    val orbRimPx = 0.95.dp.toPx()
                                    drawCircle(
                                        brush = Brush.linearGradient(
                                            colorStops = arrayOf(
                                                0.00f to brightBlue.copy(alpha = 0.78f),
                                                0.48f to Color.White.copy(alpha = 0.46f),
                                                1.00f to brightRed.copy(alpha = 0.78f)
                                            ),
                                            start = Offset.Zero,
                                            end = Offset(w, h)
                                        ),
                                        radius = radius - orbRimPx / 2f,
                                        center = center,
                                        style = Stroke(width = orbRimPx)
                                    )
                                }

                                Text(
                                    text = "Ask AI",
                                    color = AmoledTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.1.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = VetoShapes.Input,
                    containerColor = GlassMenuFill,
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
