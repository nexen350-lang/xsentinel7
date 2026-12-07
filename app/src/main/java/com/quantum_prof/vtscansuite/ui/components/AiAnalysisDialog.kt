package com.quantum_prof.vtscansuite.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.TintPurple
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes

import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.TintOrange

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
        val fallbackFrom: String? = null
    ) : AiAnalysisState
    data class Error(val label: String, val message: String) : AiAnalysisState
}

@Composable
fun AiAnalysisDialog(
    state: AiAnalysisState,
    onCopyAnalysis: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (state is AiAnalysisState.Idle) return

    val label = when (state) {
        is AiAnalysisState.Loading -> state.label
        is AiAnalysisState.Success -> state.label
        is AiAnalysisState.Error -> state.label
        AiAnalysisState.Idle -> ""
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .frostedGlass(
                    shape = VetoShapes.HeroCard,
                    fillBrush = FrostedGlassOpaqueFillBrush
                ),
            shape = VetoShapes.HeroCard,
            color = Color.Transparent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(VetoShapes.IconTile)
                            .background(TintPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = ApplePurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gemini Security Analysis",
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
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = AmoledTextSecondary
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = AmoledDivider)

                when (state) {
                    is AiAnalysisState.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ApplePurple,
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = state.statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmoledTextSecondary
                            )
                        }
                    }

                    is AiAnalysisState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(VetoShapes.Card)
                                .background(TintRed)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    }

                    is AiAnalysisState.Success -> {
                        if (state.modelUsed.isNotBlank()) {
                            val badgeText = if (state.fallbackFrom != null) {
                                "Model: ${state.modelUsed} (auto-switched from ${state.fallbackFrom})"
                            } else {
                                "Model: ${state.modelUsed}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(VetoShapes.Input)
                                    .background(if (state.fallbackFrom != null) TintOrange else TintPurple)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (state.fallbackFrom != null) AppleOrange else ApplePurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmoledTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        SelectionContainer {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 420.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = state.analysis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmoledTextPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FlatOutlinedButton(
                                text = "Copy",
                                icon = Icons.Default.ContentCopy,
                                onClick = { onCopyAnalysis(state.analysis) },
                                modifier = Modifier.weight(1f)
                            )
                            FlatButton(
                                text = "Done",
                                onClick = onDismiss,
                                containerColor = AppleBlue,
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
