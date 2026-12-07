// ui/components/DraggableAiFloatingButton.kt
package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.ui.theme.AmoledBlack
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderSubtle
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import kotlin.math.roundToInt

/**
 * Free-floating, edge-draggable rounded 3D glass keycap button with luminous chromatic edges
 * displaying the untouched custom AI artwork and opening a frosted menu for report export/share.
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
    val cornerDp = 21.dp
    val fabShape = RoundedCornerShape(cornerDp)
    val innerShape = RoundedCornerShape(19.dp)
    val fabSizePx = with(density) { fabSizeDp.toPx() }
    val defaultInsetRightPx = with(density) { 14.dp.toPx() }
    val defaultInsetBottomPx = with(density) { 104.dp.toPx() }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depressed = isPressed || isDragging

    val scale by animateFloatAsState(
        targetValue = if (depressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "ai3dScale"
    )
    val pressDepthDp by animateDpAsState(
        targetValue = if (depressed) 3.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "ai3dDepth"
    )
    val lipHeightDp by animateDpAsState(
        targetValue = if (depressed) 1.5.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "ai3dLip"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (depressed) -7f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "ai3dTilt"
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
                            val rPx = cornerDp.toPx()
                            val dropY = (if (depressed) 3.dp else 8.dp).toPx()
                            val glowSpread = (if (depressed) 8.dp else 12.dp).toPx()

                            // 1. Deep 3D floating drop shadow beneath the keycap
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xEB000000),
                                        Color(0x99000000),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f + dropY),
                                    radius = size.maxDimension * 0.85f
                                ),
                                topLeft = Offset(-glowSpread * 0.45f, dropY * 0.45f),
                                size = Size(size.width + glowSpread * 0.9f, size.height + glowSpread * 1.1f),
                                cornerRadius = CornerRadius(rPx + glowSpread * 0.45f, rPx + glowSpread * 0.45f)
                            )

                            // 2. Multi-point luminous edge halo matching the artwork's spectrum
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x66FF9F0A), Color.Transparent),
                                    center = Offset(size.width * 0.14f, size.height * 0.16f),
                                    radius = size.maxDimension * 0.72f
                                ),
                                topLeft = Offset(-glowSpread, -glowSpread),
                                size = Size(size.width + glowSpread * 2f, size.height + glowSpread * 2f),
                                cornerRadius = CornerRadius(rPx + glowSpread, rPx + glowSpread)
                            )
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x66FF375F), Color.Transparent),
                                    center = Offset(size.width * 0.86f, size.height * 0.28f),
                                    radius = size.maxDimension * 0.72f
                                ),
                                topLeft = Offset(-glowSpread, -glowSpread),
                                size = Size(size.width + glowSpread * 2f, size.height + glowSpread * 2f),
                                cornerRadius = CornerRadius(rPx + glowSpread, rPx + glowSpread)
                            )
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x700A84FF), Color.Transparent),
                                    center = Offset(size.width * 0.24f, size.height * 0.88f),
                                    radius = size.maxDimension * 0.74f
                                ),
                                topLeft = Offset(-glowSpread, -glowSpread),
                                size = Size(size.width + glowSpread * 2f, size.height + glowSpread * 2f),
                                cornerRadius = CornerRadius(rPx + glowSpread, rPx + glowSpread)
                            )
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x66BF5AF2), Color.Transparent),
                                    center = Offset(size.width * 0.82f, size.height * 0.84f),
                                    radius = size.maxDimension * 0.72f
                                ),
                                topLeft = Offset(-glowSpread, -glowSpread),
                                size = Size(size.width + glowSpread * 2f, size.height + glowSpread * 2f),
                                cornerRadius = CornerRadius(rPx + glowSpread, rPx + glowSpread)
                            )

                            // 3. Crisp luminous neon-glass perimeter aura stroke
                            val rimPad = 1.6.dp.toPx()
                            drawRoundRect(
                                brush = Brush.sweepGradient(
                                    0.00f to Color(0xCCFF375F),
                                    0.22f to Color(0xCCBF5AF2),
                                    0.40f to Color(0xDD0A84FF),
                                    0.62f to Color(0xCCFF9F0A),
                                    0.80f to Color(0xCCFF453A),
                                    1.00f to Color(0xCCFF375F),
                                    center = Offset(size.width / 2f, size.height / 2f)
                                ),
                                topLeft = Offset(-rimPad, -rimPad),
                                size = Size(size.width + rimPad * 2f, size.height + rimPad * 2f),
                                cornerRadius = CornerRadius(rPx + rimPad, rPx + rimPad),
                                style = Stroke(width = 2.6.dp.toPx())
                            )
                        }
                ) {
                    // 4. Sculpted 3D extruded base chassis for pronounced physical height & edge bevel
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(fabShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF44444D),
                                        Color(0xFF202026),
                                        Color(0xFF0A0A0D)
                                    )
                                )
                            )
                            .border(
                                width = 0.8.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.14f),
                                        Color(0x770A84FF)
                                    )
                                ),
                                shape = fabShape
                            )
                            .padding(
                                start = 1.5.dp,
                                end = 1.5.dp,
                                top = 1.2.dp,
                                bottom = lipHeightDp
                            )
                    ) {
                        Surface(
                            onClick = { menuExpanded = true },
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.25.dp,
                                    brush = Brush.sweepGradient(
                                        0.00f to Color(0xBFFF375F),
                                        0.24f to Color(0xBFBF5AF2),
                                        0.40f to Color(0xCF0A84FF),
                                        0.62f to Color(0xBFFF9F0A),
                                        0.80f to Color(0xBFFF453A),
                                        1.00f to Color(0xBFFF375F)
                                    ),
                                    shape = innerShape
                                ),
                            shape = innerShape,
                            color = AmoledBlack,
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_ai_floating_logo),
                                    contentDescription = "AI report export and share menu",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(innerShape)
                                )

                                // 5. Convex 3D crystal dome sheen along the upper curve
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                        .align(Alignment.TopCenter)
                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 18.dp,
                                                topEnd = 18.dp,
                                                bottomStart = 30.dp,
                                                bottomEnd = 30.dp
                                            )
                                        )
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.30f),
                                                    Color.White.copy(alpha = 0.09f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                // Top-edge razor specular highlight for glassy 3D lip
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .align(Alignment.TopCenter)
                                        .padding(horizontal = 8.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.45f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                // Bottom inner concavity shadow for 3D spherical keycap depth
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.48f)
                                                )
                                            )
                                        )
                                )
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
