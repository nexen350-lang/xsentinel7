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
 * Free-floating, edge-draggable 3D glass keycap button displaying the untouched custom AI artwork
 * and opening a frosted glass menu offering "Export report" and "Share report".
 */
@Composable
fun DraggableAiFloatingButton(
    hasReport: Boolean,
    reportLabel: String,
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

    val fabSizeDp = 62.dp
    val fabShape = RoundedCornerShape(18.dp)
    val fabSizePx = with(density) { fabSizeDp.toPx() }
    val defaultInsetRightPx = with(density) { 14.dp.toPx() }
    val defaultInsetBottomPx = with(density) { 104.dp.toPx() }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depressed = isPressed || isDragging

    val scale by animateFloatAsState(
        targetValue = if (depressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "ai3dScale"
    )
    val pressDepthDp by animateDpAsState(
        targetValue = if (depressed) 2.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "ai3dDepth"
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
                        }
                        .drawBehind {
                            // 3D floating cast shadow + subtle chromatic backlight halo
                            val radiusPx = 18.dp.toPx()
                            val dropOffsetPx = (if (depressed) 2.5.dp else 6.dp).toPx()
                            val auraPadPx = (if (depressed) 5.dp else 9.dp).toPx()

                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xCC000000),
                                        Color(0x66000000),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f + dropOffsetPx),
                                    radius = size.maxDimension * 0.78f
                                ),
                                topLeft = Offset(-auraPadPx * 0.4f, dropOffsetPx * 0.5f - auraPadPx * 0.2f),
                                size = Size(size.width + auraPadPx * 0.8f, size.height + auraPadPx * 1.1f),
                                cornerRadius = CornerRadius(radiusPx + auraPadPx * 0.4f, radiusPx + auraPadPx * 0.4f)
                            )

                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0x36FF9F0A),
                                        Color(0x2EFF2D55),
                                        Color(0x420A84FF)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                ),
                                topLeft = Offset(-2.dp.toPx(), -1.5.dp.toPx()),
                                size = Size(size.width + 4.dp.toPx(), size.height + 5.dp.toPx()),
                                cornerRadius = CornerRadius(radiusPx + 2.dp.toPx(), radiusPx + 2.dp.toPx())
                            )
                        }
                ) {
                    // 3D recessed base lip under the keycap for physical thickness
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(fabShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF2B2B30),
                                        Color(0xFF0A0A0C)
                                    )
                                )
                            )
                            .padding(bottom = if (depressed) 1.dp else 2.5.dp)
                    ) {
                        Surface(
                            onClick = { menuExpanded = true },
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.48f),
                                            Color.White.copy(alpha = 0.14f),
                                            Color(0x440A84FF)
                                        )
                                    ),
                                    shape = fabShape
                                ),
                            shape = fabShape,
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
                                        .clip(fabShape)
                                )

                                // Convex 3D crystal dome sheen along the top surface
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(26.dp)
                                        .align(Alignment.TopCenter)
                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 28.dp, bottomEnd = 28.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.22f),
                                                    Color.White.copy(alpha = 0.06f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                // Bottom inner shadow curve for 3D spherical/keycap depth
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.36f)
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
