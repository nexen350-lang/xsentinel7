package com.quantum_prof.vtscansuite.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.GlassCrimsonGlow
import com.quantum_prof.vtscansuite.ui.theme.GlassElectricBlueGlow
import com.quantum_prof.vtscansuite.ui.theme.GlassSheetBottom
import com.quantum_prof.vtscansuite.ui.theme.GlassSheetMid
import com.quantum_prof.vtscansuite.ui.theme.GlassSheetTop
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface AiAnalysisState {
    data object Idle : AiAnalysisState
    data class Loading(
        val label: String,
        val statusMessage: String = "Analyzing VirusTotal report with Gemini…"
    ) : AiAnalysisState
    data class Success(
        val label: String,
        val analysis: String,
        val modelUsed: String = "",
        val fallbackFrom: String? = null,
        val isCached: Boolean = false,
        val analyzedAt: Long? = null
    ) : AiAnalysisState
    data class Error(val label: String, val message: String) : AiAnalysisState
}

@Composable
fun AiAnalysisDialog(
    state: AiAnalysisState,
    onCopyAnalysis: (String) -> Unit,
    onShareAnalysis: (String) -> Unit = {},
    onReanalyze: () -> Unit = {},
    onDismiss: () -> Unit
) {
    if (state is AiAnalysisState.Idle) return

    val label = when (state) {
        is AiAnalysisState.Loading -> state.label
        is AiAnalysisState.Success -> state.label
        is AiAnalysisState.Error -> state.label
        AiAnalysisState.Idle -> ""
    }

    val sheetShape = VetoShapes.Sheet
    val sheetFill = Brush.verticalGradient(
        colors = listOf(
            GlassSheetTop,
            GlassSheetMid,
            GlassSheetBottom
        )
    )
    val sheetBorder = Brush.linearGradient(
        colors = listOf(
            GlassCrimsonGlow.copy(alpha = 0.36f),
            Color.White.copy(alpha = 0.28f),
            GlassElectricBlueGlow.copy(alpha = 0.38f),
            Color.White.copy(alpha = 0.08f)
        )
    )

    val isSuccess = state is AiAnalysisState.Success

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            runCatching {
                window.setDimAmount(0.46f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val lp = window.attributes
                    lp.blurBehindRadius = 64
                    window.attributes = lp
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp)
                .then(
                    if (isSuccess) {
                        Modifier.fillMaxHeight(0.90f)
                    } else {
                        Modifier.wrapContentHeight()
                    }
                )
                .clip(sheetShape)
                .background(sheetFill, sheetShape)
                .drawBehind {
                    // Subtle frosted refraction from the red & blue AI star behind the top sheet edge
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GlassCrimsonGlow.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.22f, 0f),
                            radius = size.width * 0.56f
                        ),
                        radius = size.width * 0.56f,
                        center = Offset(size.width * 0.22f, 0f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GlassElectricBlueGlow.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.78f, 0f),
                            radius = size.width * 0.58f
                        ),
                        radius = size.width * 0.58f,
                        center = Offset(size.width * 0.78f, 0f)
                    )
                }
                .border(0.95.dp, sheetBorder, sheetShape),
            shape = sheetShape,
            color = Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isSuccess) Modifier.fillMaxHeight() else Modifier.wrapContentHeight())
            ) {
                // Subtle top sheet handle bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.24f))
                    )
                }

                // Modern Apple-style Frosted Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiniGeminiOrbBadge(modifier = Modifier.size(40.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "AI Analysis",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = AmoledTextPrimary
                        )
                        if (label.isNotBlank()) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmoledTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.07f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = AmoledTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))

                when (state) {
                    is AiAnalysisState.Loading -> {
                        ModernAiLoadingBody(
                            statusMessage = state.statusMessage,
                            onCancel = onDismiss
                        )
                    }

                    is AiAnalysisState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(VetoShapes.Card)
                                    .background(TintRed)
                                    .border(0.75.dp, AppleRed.copy(alpha = 0.35f), VetoShapes.Card)
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = AppleRed
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmoledTextPrimary
                                )
                            }
                            FlatButton(
                                text = "Close",
                                onClick = onDismiss,
                                containerColor = AppleBlue,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    is AiAnalysisState.Success -> {
                        val blocks = remember(state.analysis) {
                            parseMarkdownBlocks(state.analysis)
                        }
                        var copied by remember(state.analysis) { mutableStateOf(false) }
                        LaunchedEffect(copied) {
                            if (copied) {
                                delay(1600)
                                copied = false
                            }
                        }

                        // Scrollable formatted report viewport occupying full height
                        SelectionContainer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (state.modelUsed.isNotBlank() || state.isCached) {
                                    ModelStatusChip(
                                        modelUsed = state.modelUsed,
                                        fallbackFrom = state.fallbackFrom,
                                        isCached = state.isCached,
                                        analyzedAt = state.analyzedAt
                                    )
                                }

                                MarkdownReportRenderer(blocks = blocks)

                                Spacer(Modifier.height(6.dp))
                            }
                        }

                        // Pinned bottom action bar
                        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x990A0B0F))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val copyBorder by animateColorAsState(
                                targetValue = if (copied) AppleGreen.copy(alpha = 0.65f) else AmoledDivider,
                                label = "copyBorder"
                            )
                            IconButton(
                                onClick = {
                                    copied = true
                                    onCopyAnalysis(state.analysis)
                                },
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (copied) AppleGreen.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, copyBorder, CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = if (copied) "Copied" else "Copy",
                                    tint = if (copied) AppleGreen else AppleBlue,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = { onShareAnalysis(state.analysis) },
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, AmoledDivider, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share",
                                    tint = AmoledTextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = onReanalyze,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, AmoledDivider, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh",
                                    tint = Color(0xFF9CD2FF),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(2.dp))
                            FlatButton(
                                text = "Done",
                                onClick = onDismiss,
                                containerColor = AppleBlue,
                                verticalPadding = 13.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    AiAnalysisState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun MiniGeminiOrbBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        GlassCrimsonGlow.copy(alpha = 0.36f),
                        GlassElectricBlueGlow.copy(alpha = 0.28f),
                        Color(0xD90E1016)
                    ),
                    center = Offset(28f, 22f),
                    radius = 95f
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.48f),
                        GlassCrimsonGlow.copy(alpha = 0.55f),
                        GlassElectricBlueGlow.copy(alpha = 0.65f)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(21.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = w * 0.44f
            val waist = r * 0.24f
            val star = Path().apply {
                moveTo(cx, cy - r)
                cubicTo(cx + waist * 0.35f, cy - waist, cx + waist, cy - waist * 0.35f, cx + r, cy)
                cubicTo(cx + waist, cy + waist * 0.35f, cx + waist * 0.35f, cy + waist, cx, cy + r)
                cubicTo(cx - waist * 0.35f, cy + waist, cx - waist, cy + waist * 0.35f, cx - r, cy)
                cubicTo(cx - waist, cy - waist * 0.35f, cx - waist * 0.35f, cy - waist, cx, cy - r)
                close()
            }
            drawPath(
                path = star,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFF5E78), Color.White, Color(0xFF4CA8FF)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
        }
    }
}

private val aiCacheDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

@Composable
private fun ModelStatusChip(
    modelUsed: String,
    fallbackFrom: String?,
    isCached: Boolean = false,
    analyzedAt: Long? = null
) {
    val isFallback = fallbackFrom != null
    val bgColor = when {
        isFallback -> TintOrange.copy(alpha = 0.72f)
        isCached -> Color(0x2B1FA968)
        else -> Color(0x331E7BFF)
    }
    val borderColor = when {
        isFallback -> AppleOrange.copy(alpha = 0.45f)
        isCached -> AppleGreen.copy(alpha = 0.45f)
        else -> Color(0x553DA0FF)
    }
    val iconColor = when {
        isFallback -> AppleOrange
        isCached -> AppleGreen
        else -> Color(0xFF7CC0FF)
    }
    val modelDisplay = modelUsed.ifBlank { "Gemini" }
    val timeSuffix = analyzedAt?.let {
        runCatching {
            " · " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(aiCacheDateFormatter)
        }.getOrNull()
    }.orEmpty()
    val text = when {
        isCached -> "Saved analysis ($modelDisplay$timeSuffix) · 0 API requests"
        isFallback -> "Analyzed with $modelDisplay (auto-switched from $fallbackFrom)"
        else -> "Analyzed with $modelDisplay"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(0.75.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = AppleIcons.Sparkle,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFE6F1FF),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModernAiLoadingBody(
    statusMessage: String,
    onCancel: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "aiLoadingPulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Color(0x261E7BFF))
                .border(1.dp, Color(0x553DA0FF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = Color(0xFF66B5FF),
                trackColor = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.size(34.dp),
                strokeWidth = 2.8.dp
            )
        }

        Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = AmoledTextPrimary
        )

        // Subtle modern skeleton preview bars
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(VetoShapes.Card)
                .background(Color.White.copy(alpha = 0.03f))
                .border(0.6.dp, Color.White.copy(alpha = 0.06f), VetoShapes.Card)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(0.55f, 0.92f, 0.84f, 0.68f).forEach { fraction ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF7CC0FF).copy(alpha = pulseAlpha * 0.28f))
                )
            }
        }

        FlatOutlinedButton(
            text = "Cancel",
            onClick = onCancel,
            contentColor = AmoledTextSecondary,
            borderColor = AmoledDivider,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ============================================================================
//  MARKDOWN PARSER & RENDERER (Supports Arabic RTL + English LTR, Headings,
//  Bold/Italic, Inline Code, Code Blocks, Lists, Quotes, Tables, Dividers)
// ============================================================================

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class BulletItem(val indent: Int, val text: String) : MdBlock
    data class NumberedItem(val indent: Int, val number: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

@Composable
private fun MarkdownReportRenderer(blocks: List<MdBlock>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { idx, block ->
            when (block) {
                is MdBlock.Heading -> {
                    val isRtl = containsArabic(block.text)
                    val topSpace = if (idx == 0) 2.dp else if (block.level <= 2) 10.dp else 6.dp
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = topSpace, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (block.level <= 2) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(if (block.level == 1) 20.dp else 17.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFC9E8FF), Color(0xFF2A8CFF))
                                            )
                                        )
                                )
                            }
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = when (block.level) {
                                    1 -> MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        textDirection = TextDirection.Content
                                    )
                                    2 -> MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.5.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textDirection = TextDirection.Content
                                    )
                                    else -> MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF9CD2FF),
                                        textDirection = TextDirection.Content
                                    )
                                },
                                color = if (block.level <= 2) AmoledTextPrimary else Color(0xFF9CD2FF)
                            )
                        }
                    }
                }

                is MdBlock.Paragraph -> {
                    val isRtl = containsArabic(block.text)
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 22.5.sp,
                                textDirection = TextDirection.Content
                            ),
                            color = Color(0xFFEAECEF),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is MdBlock.BulletItem -> {
                    val isRtl = containsArabic(block.text)
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (block.indent * 14).dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .size(if (block.indent == 0) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (block.indent == 0) Color(0xFF4CA8FF)
                                        else Color(0xFF8E9BAE)
                                    )
                            )
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp,
                                    textDirection = TextDirection.Content
                                ),
                                color = Color(0xFFEAECEF),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MdBlock.NumberedItem -> {
                    val isRtl = containsArabic(block.text)
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (block.indent * 14).dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0x2B1E7BFF))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = block.number,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF8ACAFF)
                                )
                            }
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp,
                                    textDirection = TextDirection.Content
                                ),
                                color = Color(0xFFEAECEF),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MdBlock.Quote -> {
                    val isRtl = containsArabic(block.text)
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0x1FFFFFFF))
                                .border(0.65.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(GlassCrimsonGlow, GlassElectricBlueGlow)
                                        )
                                    )
                            )
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    textDirection = TextDirection.Content
                                ),
                                color = Color(0xFFD6E6FA),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MdBlock.CodeBlock -> {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xB8080A10))
                                .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                ),
                                color = Color(0xFFB5DCFF)
                            )
                        }
                    }
                }

                is MdBlock.Table -> {
                    val isRtl = containsArabic(block.headers.joinToString(" "))
                    val useHorizontalScroll = block.headers.size > 3
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        val containerModifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                            .let { mod ->
                                if (useHorizontalScroll) mod.horizontalScroll(rememberScrollState()) else mod
                            }

                        Column(modifier = containerModifier) {
                            Row(
                                modifier = Modifier
                                    .then(if (useHorizontalScroll) Modifier else Modifier.fillMaxWidth())
                                    .background(Color(0x2B1E7BFF))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                block.headers.forEach { h ->
                                    Text(
                                        text = parseInlineMarkdown(h),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDirection = TextDirection.Content
                                        ),
                                        color = Color(0xFFC9E8FF),
                                        modifier = if (useHorizontalScroll) Modifier.width(120.dp) else Modifier.weight(1f)
                                    )
                                }
                            }
                            block.rows.forEach { row ->
                                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.07f))
                                Row(
                                    modifier = Modifier
                                        .then(if (useHorizontalScroll) Modifier else Modifier.fillMaxWidth())
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    block.headers.indices.forEach { c ->
                                        val cell = row.getOrElse(c) { "" }
                                        Text(
                                            text = parseInlineMarkdown(cell),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                lineHeight = 18.sp,
                                                textDirection = TextDirection.Content
                                            ),
                                            color = Color(0xFFE5E8EC),
                                            modifier = if (useHorizontalScroll) Modifier.width(120.dp) else Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                MdBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 0.6.dp,
                        color = Color.White.copy(alpha = 0.10f)
                    )
                }
            }
        }
    }
}

private fun containsArabic(text: String): Boolean =
    text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' || it in '\u08A0'..'\u08FF' }

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").replace('\r', '\n').lines()
    val blocks = ArrayList<MdBlock>()
    var i = 0

    val headingRegex = Regex("""^(#{1,4})\s+(.+?)\s*#*$""")
    val hrRegex = Regex("""^\s*(\*{3,}|-{3,}|_{3,})\s*$""")
    val bulletRegex = Regex("""^(\s*)[-*•]\s+(.+)$""")
    val numberedRegex = Regex("""^(\s*)(\d+)[.)]\s+(.+)$""")
    val tableSepRegex = Regex("""^\s*\|?(\s*:?-{2,}:?\s*\|)+\s*:?-{2,}:?\s*\|?\s*$""")

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Fenced code block
        if (trimmed.startsWith("```")) {
            val sb = StringBuilder()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                if (sb.isNotEmpty()) sb.append('\n')
                sb.append(lines[i])
                i++
            }
            if (i < lines.size) i++
            if (sb.isNotEmpty()) {
                blocks.add(MdBlock.CodeBlock(sb.toString()))
            }
            continue
        }

        // Divider
        if (hrRegex.matches(trimmed)) {
            blocks.add(MdBlock.Divider)
            i++
            continue
        }

        // Heading
        val headingMatch = headingRegex.matchEntire(trimmed)
        if (headingMatch != null) {
            val level = headingMatch.groupValues[1].length
            val content = headingMatch.groupValues[2].trim()
            blocks.add(MdBlock.Heading(level, content))
            i++
            continue
        }

        // Table
        if (trimmed.contains('|') && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim())) {
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = ArrayList<List<String>>()
            while (i < lines.size) {
                val rowTrim = lines[i].trim()
                if (rowTrim.isEmpty() || !rowTrim.contains('|')) break
                rows.add(splitTableRow(rowTrim))
                i++
            }
            if (headers.isNotEmpty()) {
                blocks.add(MdBlock.Table(headers, rows))
            }
            continue
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            val quoteLines = ArrayList<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            val joined = quoteLines.filter { it.isNotEmpty() }.joinToString("\n")
            if (joined.isNotEmpty()) {
                blocks.add(MdBlock.Quote(joined))
            }
            continue
        }

        // Bullet item
        val bulletMatch = bulletRegex.matchEntire(line)
        if (bulletMatch != null) {
            val spaces = bulletMatch.groupValues[1].length
            val indent = (spaces / 2).coerceIn(0, 2)
            blocks.add(MdBlock.BulletItem(indent, bulletMatch.groupValues[2].trim()))
            i++
            continue
        }

        // Numbered item
        val numMatch = numberedRegex.matchEntire(line)
        if (numMatch != null) {
            val spaces = numMatch.groupValues[1].length
            val indent = (spaces / 2).coerceIn(0, 2)
            blocks.add(MdBlock.NumberedItem(indent, numMatch.groupValues[2], numMatch.groupValues[3].trim()))
            i++
            continue
        }

        // Regular paragraph (merge consecutive plain lines)
        val paraLines = ArrayList<String>()
        while (i < lines.size) {
            val cur = lines[i]
            val curTrim = cur.trim()
            if (curTrim.isEmpty() ||
                curTrim.startsWith("```") ||
                curTrim.startsWith(">") ||
                hrRegex.matches(curTrim) ||
                headingRegex.matches(curTrim) ||
                bulletRegex.matches(cur) ||
                numberedRegex.matches(cur)
            ) {
                break
            }
            paraLines.add(curTrim)
            i++
        }
        if (paraLines.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paraLines.joinToString(" ")))
        }
    }
    return blocks
}

private fun splitTableRow(row: String): List<String> =
    row.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split('|')
        .map { it.trim() }

private fun parseInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    val n = text.length
    while (i < n) {
        // Inline code: `code`
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFFA8D5FF),
                        background = Color(0x331E7BFF),
                        fontSize = 13.sp
                    )
                ) {
                    // Isolate LTR code spans so punctuation inside Arabic RTL text keeps natural order
                    append("\u2066 ${text.substring(i + 1, end)} \u2069")
                }
                i = end + 1
                continue
            }
        }

        // Bold: **text** or __text__
        if (i + 1 < n && ((text[i] == '*' && text[i + 1] == '*') || (text[i] == '_' && text[i + 1] == '_'))) {
            val marker = text.substring(i, i + 2)
            val end = text.indexOf(marker, i + 2)
            if (end > i + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = AmoledTextPrimary)) {
                    append(parseInlineMarkdown(text.substring(i + 2, end)))
                }
                i = end + 2
                continue
            }
        }

        // Italic: *text* (only single *, not followed by space)
        if (text[i] == '*' && i + 1 < n && text[i + 1] != ' ') {
            val end = text.indexOf('*', i + 1)
            if (end > i + 1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = Color(0xFFD6E8FF))) {
                    append(parseInlineMarkdown(text.substring(i + 1, end)))
                }
                i = end + 1
                continue
            }
        }

        // Markdown link: [label](url)
        if (text[i] == '[') {
            val closeBracket = text.indexOf(']', i + 1)
            if (closeBracket > i + 1 && closeBracket + 1 < n && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen > closeBracket + 2) {
                    val linkLabel = text.substring(i + 1, closeBracket)
                    withStyle(
                        SpanStyle(
                            color = Color(0xFF66B5FF),
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(linkLabel)
                    }
                    i = closeParen + 1
                    continue
                }
            }
        }

        append(text[i])
        i++
    }
}
