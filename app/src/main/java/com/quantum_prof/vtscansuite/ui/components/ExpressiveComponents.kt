// ui/components/ExpressiveComponents.kt
package com.quantum_prof.vtscansuite.ui.components

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.ui.theme.AmoledChevron
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurfaceHigh
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.BackdropBottom
import com.quantum_prof.vtscansuite.ui.theme.BackdropMid
import com.quantum_prof.vtscansuite.ui.theme.BackdropSlateGlow
import com.quantum_prof.vtscansuite.ui.theme.BackdropSteelGlow
import com.quantum_prof.vtscansuite.ui.theme.BackdropTop
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderBottom
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderSubtle
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderTop
import com.quantum_prof.vtscansuite.ui.theme.GlassFloatingNavBorderBottom
import com.quantum_prof.vtscansuite.ui.theme.GlassFloatingNavBorderTop
import com.quantum_prof.vtscansuite.ui.theme.GlassFloatingNavBottom
import com.quantum_prof.vtscansuite.ui.theme.GlassFloatingNavTop
import com.quantum_prof.vtscansuite.ui.theme.GlassMenuFill
import com.quantum_prof.vtscansuite.ui.theme.GlassSurfaceBottom
import com.quantum_prof.vtscansuite.ui.theme.GlassSurfaceHighBottom
import com.quantum_prof.vtscansuite.ui.theme.GlassSurfaceHighTop
import com.quantum_prof.vtscansuite.ui.theme.GlassSurfaceOpaqueBottom
import com.quantum_prof.vtscansuite.ui.theme.GlassSurfaceOpaqueTop
import com.quantum_prof.vtscansuite.ui.theme.GlassSurfaceTop
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

val FrostedGlassFillBrush: Brush = Brush.verticalGradient(
    listOf(GlassSurfaceTop, GlassSurfaceBottom)
)

val FrostedGlassOpaqueFillBrush: Brush = Brush.verticalGradient(
    listOf(GlassSurfaceOpaqueTop, GlassSurfaceOpaqueBottom)
)

val FrostedGlassHighFillBrush: Brush = Brush.verticalGradient(
    listOf(GlassSurfaceHighTop, GlassSurfaceHighBottom)
)

val FrostedGlassBorderBrush: Brush = Brush.verticalGradient(
    listOf(GlassBorderTop, GlassBorderBottom)
)

val FrostedNavFillBrush: Brush = Brush.verticalGradient(
    listOf(GlassFloatingNavTop, GlassFloatingNavBottom)
)

val FrostedNavBorderBrush: Brush = Brush.verticalGradient(
    listOf(GlassFloatingNavBorderTop, GlassFloatingNavBorderBottom)
)

/**
 * Soft diffused atmospheric obsidian-slate backdrop giving smoked frosted-glass cards
 * visible depth and subtle ambient light without neon or pure-black flatness.
 */
fun Modifier.ambientSlateBackdrop(
    primaryGlow: Color = BackdropSteelGlow,
    secondaryGlow: Color = BackdropSlateGlow
): Modifier = this.drawBehind {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(BackdropTop, BackdropMid, BackdropBottom)
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(primaryGlow.copy(alpha = 0.50f), Color.Transparent),
            center = Offset(size.width * 0.78f, size.height * 0.14f),
            radius = size.maxDimension * 0.56f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(secondaryGlow.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(size.width * 0.18f, size.height * 0.54f),
            radius = size.maxDimension * 0.52f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(primaryGlow.copy(alpha = 0.30f), Color.Transparent),
            center = Offset(size.width * 0.50f, size.height * 0.94f),
            radius = size.maxDimension * 0.46f
        )
    )
}

fun Modifier.frostedGlass(
    shape: Shape = VetoShapes.Card,
    fillBrush: Brush = FrostedGlassFillBrush,
    borderBrush: Brush = FrostedGlassBorderBrush,
    borderWidth: Dp = 0.75.dp
): Modifier = this
    .clip(shape)
    .background(fillBrush, shape)
    .border(borderWidth, borderBrush, shape)

fun Modifier.frostedTintedGlass(
    tintColor: Color,
    accentColor: Color,
    shape: Shape = VetoShapes.Card,
    borderWidth: Dp = 0.8.dp
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                tintColor.copy(alpha = 0.62f),
                tintColor.copy(alpha = 0.42f)
            )
        ),
        shape
    )
    .border(
        borderWidth,
        Brush.verticalGradient(
            listOf(
                accentColor.copy(alpha = 0.38f),
                accentColor.copy(alpha = 0.12f)
            )
        ),
        shape
    )

// ============================================================================
//  ANIMATED COUNTER
// ============================================================================
@Composable
fun AnimatedCounter(
    target: Int,
    modifier: Modifier = Modifier,
    color: Color = AmoledTextPrimary,
    fontWeight: FontWeight = FontWeight.Medium,
    fontSize: TextUnit = TextUnit.Unspecified,
    durationMillis: Int = 900
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(target) {
        animated.animateTo(
            targetValue = target.toFloat(),
            animationSpec = tween(durationMillis, easing = FastOutSlowInEasing)
        )
    }
    Text(
        text = animated.value.toInt().toString(),
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        fontSize = fontSize
    )
}

// ============================================================================
//  STAT BAR
// ============================================================================
@Composable
fun StatBar(
    label: String,
    count: Int,
    total: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val fraction = if (total > 0) count.toFloat() / total.toFloat() else 0f
    var play by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { play = true }
    val animFraction = animateFloatAsState(
        targetValue = if (play) fraction else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "statbar"
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                Text(label, style = MaterialTheme.typography.bodyMedium, color = AmoledTextPrimary)
            }
            Text(
                "$count",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = color
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(AmoledSurfaceHigh)
        ) {
            val fillWidth = size.width * animFraction.value.coerceIn(0f, 1f)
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
    }
}

// ============================================================================
//  HELP ICON
// ============================================================================
val LocalShowHelp = staticCompositionLocalOf { true }

@Composable
fun HelpIcon(text: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = "What is this?",
                tint = AmoledTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.widthIn(max = 300.dp),
            containerColor = GlassMenuFill,
            shape = VetoShapes.Input,
            border = BorderStroke(0.75.dp, GlassBorderSubtle)
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = AmoledTextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

// ============================================================================
//  SECTION CARD – frosted glass squircle card with rounded-square icon tile
// ============================================================================
@Composable
fun SectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    help: String? = null,
    iconContainerColor: Color = accent.copy(alpha = 0.16f),
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = title,
            icon = icon,
            accent = accent,
            subtitle = subtitle,
            help = help,
            iconContainerColor = iconContainerColor
        )
        content()
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    accent: Color,
    subtitle: String? = null,
    help: String? = null,
    iconContainerColor: Color = accent.copy(alpha = 0.16f)
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(VetoShapes.IconTile)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = AmoledTextPrimary
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
            }
        }
        if (help != null && LocalShowHelp.current) HelpIcon(help)
    }
}

// ============================================================================
//  EXPANDABLE CARD – frosted glass
// ============================================================================
@Composable
fun ExpandableCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    badge: String? = null,
    initiallyExpanded: Boolean = false,
    help: String? = null,
    iconContainerColor: Color = accent.copy(alpha = 0.16f),
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val rotation = animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(VetoShapes.IconTile)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = AmoledTextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (badge != null) {
                Pill(text = badge, container = iconContainerColor, content = accent)
            }
            if (help != null && LocalShowHelp.current) HelpIcon(help)
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                modifier = Modifier.graphicsLayer { rotationZ = rotation.value },
                tint = AmoledChevron
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                content()
            }
        }
    }
}

// ============================================================================
//  GROUPED LIST CARD & ROW (Frosted glass grouped list with subtle hairline dividers)
// ============================================================================
@Composable
fun GroupedListCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .frostedGlass(shape = VetoShapes.Card)
    ) {
        content()
    }
}

@Composable
fun GroupedListDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp),
        thickness = 0.5.dp,
        color = GlassBorderSubtle
    )
}

@Composable
fun GroupedListRow(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    iconContainerColor: Color = accent.copy(alpha = 0.16f),
    trailingChevron: ImageVector = Icons.Default.ChevronRight,
    chevronRotation: Float = 0f
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(VetoShapes.IconTile)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = AmoledTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = AmoledTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 130.dp)
            )
        }
        Icon(
            imageVector = trailingChevron,
            contentDescription = null,
            tint = AmoledChevron,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = chevronRotation }
        )
    }
}

// ============================================================================
//  KEY/VALUE ROW
// ============================================================================
@Composable
fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color = AmoledTextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = AmoledTextSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f)
        )
    }
}

// ============================================================================
//  COPYABLE FIELD
// ============================================================================
@Composable
fun CopyableField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400.milliseconds)
            copied = false
        }
    }

    Surface(
        onClick = {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, value)))
            }
            copied = true
        },
        modifier = modifier
            .fillMaxWidth()
            .frostedGlass(
                shape = VetoShapes.Input,
                fillBrush = FrostedGlassHighFillBrush,
                borderWidth = 0.65.dp
            ),
        shape = VetoShapes.Input,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = AppleBlue,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    value,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = AmoledTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = "Copy",
                tint = if (copied) AppleBlue else AmoledTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ============================================================================
//  PILL / TAG FLOW
// ============================================================================
@Composable
fun Pill(
    text: String,
    container: Color,
    content: Color,
    icon: ImageVector? = null
) {
    Surface(shape = RoundedCornerShape(50), color = container) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = content,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagFlow(
    tags: List<String>,
    modifier: Modifier = Modifier,
    container: Color = AmoledSurfaceHigh,
    content: Color = AmoledTextPrimary
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tags.forEach { tag ->
            Pill(text = tag, container = container, content = content)
        }
    }
}

// ============================================================================
//  STAGGERED REVEAL
// ============================================================================
@Composable
fun StaggeredReveal(
    alreadyRevealed: Boolean,
    onRevealed: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(if (alreadyRevealed) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            progress.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
            onRevealed()
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 24f
        }
    ) {
        content()
    }
}
