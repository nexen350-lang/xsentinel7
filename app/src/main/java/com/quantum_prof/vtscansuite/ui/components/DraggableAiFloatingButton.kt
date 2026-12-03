package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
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
    val view = LocalView.current
    val density = LocalDensity.current
    var menuExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
    ) {
        val fabSizeDp = 60.dp
        val marginDp = 12.dp
        val fabSizePx = with(density) { fabSizeDp.toPx() }
        val marginPx = with(density) { marginDp.toPx() }
        val maxXPx = (with(density) { maxWidth.toPx() } - fabSizePx - marginPx).coerceAtLeast(marginPx)
        val maxYPx = (with(density) { maxHeight.toPx() } - fabSizePx - marginPx).coerceAtLeast(marginPx)

        val defaultX = (maxXPx - with(density) { 8.dp.toPx() }).coerceIn(marginPx, maxXPx)
        val defaultY = (maxYPx - with(density) { 16.dp.toPx() }).coerceIn(marginPx, maxYPx)

        var offsetX by remember { mutableStateOf<Float?>(null) }
        var offsetY by remember { mutableStateOf<Float?>(null) }

        val clampedX = (offsetX ?: defaultX).coerceIn(marginPx, maxXPx)
        val clampedY = (offsetY ?: defaultY).coerceIn(marginPx, maxYPx)

        Box(
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .pointerInput(maxXPx, maxYPx, defaultX, defaultY) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val nextX = (offsetX ?: defaultX) + dragAmount.x
                        val nextY = (offsetY ?: defaultY) + dragAmount.y
                        offsetX = nextX.coerceIn(marginPx, maxXPx)
                        offsetY = nextY.coerceIn(marginPx, maxYPx)
                    }
                }
        ) {
            Surface(
                onClick = {
                    triggerHaptic(view, HapticType.CLICK)
                    menuExpanded = true
                },
                modifier = Modifier.size(fabSizeDp),
                shape = CircleShape,
                shadowElevation = 10.dp,
                tonalElevation = 4.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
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
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text(
                        text = if (hasReport) "Last report" else "No report yet",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (hasReport) reportLabel.ifBlank { "Scan report" } else "Open or run a scan first",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                DropdownMenuItem(
                    text = { Text("Export report", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        triggerHaptic(view, HapticType.CLICK)
                        menuExpanded = false
                        onExportReport()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Share report", fontWeight = FontWeight.SemiBold) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    onClick = {
                        triggerHaptic(view, HapticType.CLICK)
                        menuExpanded = false
                        onShareReport()
                    }
                )
            }
        }
    }
}
