// ui/components/DraggableAiFloatingButton.kt
package com.quantum_prof.vtscansuite.ui.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
 * Free-moving, fully rounded 3D frosted-blur glass orb floating button featuring
 * a crisp white Gemini emblem with contrast outline.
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

    val fabSizeDp = 64.dp
    val fabSizePx = with(density) { fabSizeDp.toPx() }
    val defaultInsetRightPx = with(density) { 16.dp.toPx() }
    val defaultInsetBottomPx = with(density) { 104.dp.toPx() }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depressed = isPressed && !isDragging

    val scale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.07f
            depressed -> 0.92f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "aiOrbScale"
    )
    val pressDepthDp by animateDpAsState(
        targetValue = when {
            isDragging -> (-3).dp
            depressed -> 3.5.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "aiOrbDepth"
    )
    val lipHeightDp by animateDpAsState(
        targetValue = if (depressed) 1.5.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "aiOrbLip"
    )
    val tiltX by animateFloatAsState(
        targetValue = when {
            isDragging -> 6f
            depressed -> -8f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "aiOrbTilt"
    )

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
                            translationY = pressDepthDp.toPx()
                            rotationX = tiltX
                            cameraDistance = 12f * density.density
                        }
                        .drawBehind {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f
                            val dropOffset = when {
                                isDragging -> 12.dp.toPx()
                                depressed -> 3.dp.toPx()
                                else -> 8.dp.toPx()
                            }
                            val glowSpread = if (isDragging) 14.dp.toPx() else 10.dp.toPx()

                            // 1. Deep 3D floating orb drop shadow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xE6000000),
                                        Color(0x99000000),
                                        Color.Transparent
                                    ),
                                    center = Offset(center.x, center.y + dropOffset),
                                    radius = radius + glowSpread
                                ),
                                radius = radius + glowSpread,
                                center = Offset(center.x, center.y + dropOffset * 0.55f)
                            )

                            // 2. Soft icy frosted ambient halo around the 3D sphere
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0x52FFFFFF),
                                        Color(0x28DCE8FF),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = radius + glowSpread
                                ),
                                radius = radius + glowSpread,
                                center = center
                            )

                            // 3. Subtle luminous outer glass rim stroke
                            val rimPad = 1.2.dp.toPx()
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        Color(0x88BFD6FF),
                                        Color.White.copy(alpha = 0.22f),
                                        Color(0x70FFFFFF)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                ),
                                radius = radius + rimPad,
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                ) {
                    // 4. Sculpted 3D extruded glass base chassis for physical height & bevel
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xD8505664),
                                        Color(0xCC242730),
                                        Color(0xEB0B0C10)
                                    )
                                )
                            )
                            .border(
                                width = 0.9.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.65f),
                                        Color.White.copy(alpha = 0.16f),
                                        Color.White.copy(alpha = 0.28f)
                                    )
                                ),
                                shape = CircleShape
                            )
                            .padding(
                                start = 1.5.dp,
                                end = 1.5.dp,
                                top = 1.2.dp,
                                bottom = lipHeightDp
                            )
                    ) {
                        // 5. Frosted Blur 3D Glass Orb Surface
                        Surface(
                            onClick = { menuExpanded = true },
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.1.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.68f),
                                            Color.White.copy(alpha = 0.18f),
                                            Color(0x55CFE2FF)
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(140f, 140f)
                                    ),
                                    shape = CircleShape
                                ),
                            shape = CircleShape,
                            color = Color.Transparent,
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xBF393E4A),
                                                Color(0xCC21242C),
                                                Color(0xE6101217)
                                            ),
                                            center = Offset(48f, 38f),
                                            radius = 165f
                                        )
                                    )
                            ) {
                                // Internal frosted blur diffusion layer (hardware RenderEffect blur on API 31+, smooth mist fallback on API 30)
                                val mistModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier
                                        .fillMaxSize()
                                        .blur(10.dp)
                                } else {
                                    Modifier.fillMaxSize()
                                }
                                Canvas(modifier = mistModifier) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.34f),
                                                Color(0x38CBE0FF),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.30f, size.height * 0.24f),
                                            radius = size.minDimension * 0.56f
                                        ),
                                        radius = size.minDimension * 0.56f,
                                        center = Offset(size.width * 0.30f, size.height * 0.24f)
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0x2ED4E4FF),
                                                Color(0x18FFFFFF),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.72f, size.height * 0.74f),
                                            radius = size.minDimension * 0.48f
                                        ),
                                        radius = size.minDimension * 0.48f,
                                        center = Offset(size.width * 0.72f, size.height * 0.74f)
                                    )
                                }

                                // 6. Convex 3D crystal dome specular sheen along upper curve
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(30.dp)
                                        .align(Alignment.TopCenter)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 32.dp,
                                                topEnd = 32.dp,
                                                bottomStart = 44.dp,
                                                bottomEnd = 44.dp
                                            )
                                        )
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.42f),
                                                    Color.White.copy(alpha = 0.12f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                // 7. Bottom inner concavity shadow for spherical 3D glass depth
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(16.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.52f)
                                                )
                                            )
                                        )
                                )

                                // 8. Crisp Gemini white emblem with contrast + luminous outline
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(34.dp)
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    val cx = w / 2f
                                    val cy = h / 2f
                                    val r = (size.minDimension / 2f) * 0.88f
                                    val waist = r * 0.24f

                                    val geminiPath = Path().apply {
                                        moveTo(cx, cy - r)
                                        cubicTo(
                                            cx + waist * 0.35f, cy - waist,
                                            cx + waist, cy - waist * 0.35f,
                                            cx + r, cy
                                        )
                                        cubicTo(
                                            cx + waist, cy + waist * 0.35f,
                                            cx + waist * 0.35f, cy + waist,
                                            cx, cy + r
                                        )
                                        cubicTo(
                                            cx - waist * 0.35f, cy + waist,
                                            cx - waist, cy + waist * 0.35f,
                                            cx - r, cy
                                        )
                                        cubicTo(
                                            cx - waist, cy - waist * 0.35f,
                                            cx - waist * 0.35f, cy - waist,
                                            cx, cy - r
                                        )
                                        close()
                                    }

                                    // Soft glow behind the star
                                    drawPath(
                                        path = geminiPath,
                                        color = Color.White.copy(alpha = 0.28f),
                                        style = Stroke(
                                            width = 5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                    // Crisp dark contrast outline for 3D embossed separation
                                    drawPath(
                                        path = geminiPath,
                                        color = Color(0xCC0D0E14),
                                        style = Stroke(
                                            width = 2.8.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                    // Pure white Gemini fill
                                    drawPath(
                                        path = geminiPath,
                                        color = Color.White
                                    )
                                    // Sharp outer white outline stroke
                                    drawPath(
                                        path = geminiPath,
                                        color = Color.White.copy(alpha = 0.98f),
                                        style = Stroke(
                                            width = 1.0.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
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
