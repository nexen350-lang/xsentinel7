// ui/components/DraggableAiFloatingButton.kt
package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import kotlin.math.roundToInt

/**
 * Free-floating, draggable circular button with custom logo that opens a compact
 * menu offering "Export report" and "Share report".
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

    val fabSizeDp = 56.dp
    val fabSizePx = with(density) { fabSizeDp.toPx() }
    val marginPx = with(density) { 14.dp.toPx() }
    val bottomInsetPx = with(density) { 84.dp.toPx() }
    val rightInsetPx = with(density) { 4.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .onSizeChanged { containerSize = it }
    ) {
        if (containerSize.width > 0 && containerSize.height > 0) {
            val maxXPx = (containerSize.width - fabSizePx - marginPx).coerceAtLeast(marginPx)
            val maxYPx = (containerSize.height - fabSizePx - marginPx).coerceAtLeast(marginPx)
            val defaultX = (maxXPx - rightInsetPx).coerceIn(marginPx, maxXPx)
            val defaultY = (maxYPx - bottomInsetPx).coerceIn(marginPx, maxYPx)

            Box(
                modifier = Modifier
                    .offset {
                        val x = if (hasMoved) offsetX.coerceIn(marginPx, maxXPx) else defaultX
                        val y = if (hasMoved) offsetY.coerceIn(marginPx, maxYPx) else defaultY
                        IntOffset(x.roundToInt(), y.roundToInt())
                    }
                    .pointerInput(maxXPx, maxYPx, defaultX, defaultY) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (!hasMoved) {
                                offsetX = defaultX
                                offsetY = defaultY
                                hasMoved = true
                            }
                            offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxXPx)
                            offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxYPx)
                        }
                    }
            ) {
            Surface(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(fabSizeDp),
                shape = CircleShape,
                color = AmoledBlack,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(0.5.dp, AmoledDivider)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_ai_floating_logo),
                    contentDescription = "AI report export and share menu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = VetoShapes.Input,
                containerColor = AmoledSurface,
                border = BorderStroke(0.5.dp, AmoledDivider)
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
