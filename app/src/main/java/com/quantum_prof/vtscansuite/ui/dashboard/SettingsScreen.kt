// ui/dashboard/SettingsScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.data.remote.GeminiModelInfo
import com.quantum_prof.vtscansuite.data.remote.GeminiReportAnalyzer
import com.quantum_prof.vtscansuite.ui.components.AppleCircleIconBadge
import com.quantum_prof.vtscansuite.ui.components.AppleIcons
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.theme.AmoledBlack
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurfaceHigh
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.GlassBorderSubtle
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintPurple
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.util.VT_API_KEY_URL
import com.quantum_prof.vtscansuite.ui.util.openUrl


// ====================================================================================
@Composable
fun SettingsScreen(
    apiKeySaved: Boolean,
    onSaveApiKey: (String) -> Unit,
    showHelp: Boolean,
    onSetShowHelp: (Boolean) -> Unit,
    askBeforeUpload: Boolean = true,
    onSetAskBeforeUpload: (Boolean) -> Unit = {},
    hideWebApks: Boolean = true,
    onSetHideWebApks: (Boolean) -> Unit = {},
    webApkCount: Int = 0,
    aiPrompt: String = "",
    onSetAiPrompt: (String) -> Unit = {},
    onResetAiPrompt: () -> Unit = {},
    geminiApiKeySaved: Boolean = false,
    onSaveGeminiApiKey: (String) -> Unit = {},
    selectedGeminiModel: String = GeminiReportAnalyzer.DEFAULT_MODEL,
    availableGeminiModels: List<GeminiModelInfo> = GeminiReportAnalyzer.DEFAULT_MODELS,
    geminiModelsLoading: Boolean = false,
    geminiTestState: GeminiTestState = GeminiTestState.Idle,
    onSelectGeminiModel: (String) -> Unit = {},
    onRefreshGeminiModels: (String?) -> Unit = {},
    onTestGeminiApi: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    var geminiKeyInput by remember { mutableStateOf("") }
    var geminiKeyVisible by remember { mutableStateOf(false) }
    var modelsExpanded by remember { mutableStateOf(false) }
    var promptDraft by remember { mutableStateOf(aiPrompt) }
    LaunchedEffect(aiPrompt) {
        promptDraft = aiPrompt
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            "Configuration",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
            color = AmoledTextPrimary
        )

        // API Key Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedTintedGlass(
                    tintColor = if (apiKeySaved) TintGreen else TintRed,
                    accentColor = if (apiKeySaved) AppleGreen else AppleRed,
                    shape = VetoShapes.Card
                ),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleCircleIconBadge(
                    icon = if (apiKeySaved) AppleIcons.ShieldCheck else AppleIcons.Key,
                    iconTint = if (apiKeySaved) AppleGreen else AppleRed,
                    containerColor = (if (apiKeySaved) AppleGreen else AppleRed).copy(alpha = 0.16f),
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column {
                    Text(
                        if (apiKeySaved) "API key configured" else "API key missing",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (apiKeySaved) AppleGreen else AppleRed
                    )
                    Text(
                        if (apiKeySaved) "Your scan requests are authorized." else "No scans can run without a key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
            }
        }

        OutlinedTextField(
            value = keyInput,
            onValueChange = { keyInput = it },
            label = { Text("Enter a new VirusTotal API key") },
            placeholder = { Text("Paste your key here…") },
            modifier = Modifier.fillMaxWidth(),
            shape = VetoShapes.Pill,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AmoledSurface,
                unfocusedContainerColor = AmoledSurface,
                focusedBorderColor = AppleBlue,
                unfocusedBorderColor = AmoledDivider,
                focusedTextColor = AmoledTextPrimary,
                unfocusedTextColor = AmoledTextPrimary
            ),
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (keyVisible) "Hide" else "Show",
                        tint = AmoledTextSecondary
                    )
                }
            }
        )

        FlatButton(
            text = "Save API key",
            icon = Icons.Default.Done,
            enabled = keyInput.isNotBlank(),
            onClick = {
                if (keyInput.isNotBlank()) {
                    onSaveApiKey(keyInput.trim())
                    keyInput = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Report display preferences
        Text(
            "Report display",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleCircleIconBadge(
                    icon = AppleIcons.Eye,
                    iconTint = AmoledTextPrimary,
                    containerColor = AppleBlue,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Show help icons",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AmoledTextPrimary
                    )
                    Text(
                        "Little “?” buttons on the results page that explain each section.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
                Switch(
                    checked = showHelp,
                    onCheckedChange = onSetShowHelp,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmoledTextPrimary,
                        checkedTrackColor = AppleGreen,
                        uncheckedThumbColor = AmoledTextSecondary,
                        uncheckedTrackColor = AmoledSurfaceHigh
                    )
                )
            }
        }

        // Upload behavior
        Text(
            "Uploads",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleCircleIconBadge(
                    icon = AppleIcons.Upload,
                    iconTint = AmoledTextPrimary,
                    containerColor = AppleOrange,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Ask before uploading",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AmoledTextPrimary
                    )
                    Text(
                        if (askBeforeUpload) {
                            "A file VirusTotal has never seen can only be analyzed by uploading it. " +
                                "You get asked first, every time."
                        } else {
                            "Unknown files are uploaded straight away, without asking. Uploads are " +
                                "shared with VirusTotal's partners and cannot be withdrawn."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (askBeforeUpload) AmoledTextSecondary else AppleRed
                    )
                }
                Switch(
                    checked = askBeforeUpload,
                    onCheckedChange = onSetAskBeforeUpload,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmoledTextPrimary,
                        checkedTrackColor = AppleGreen,
                        uncheckedThumbColor = AmoledTextSecondary,
                        uncheckedTrackColor = AmoledSurfaceHigh
                    )
                )
            }
        }

        // App list preferences
        Text(
            "App list",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleCircleIconBadge(
                    icon = AppleIcons.Globe,
                    iconTint = AmoledTextPrimary,
                    containerColor = ApplePurple,
                    size = 34.dp,
                    iconSize = 18.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Hide web app shortcuts",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AmoledTextPrimary
                    )
                    Text(
                        buildString {
                            append("Shortcuts Chrome creates for “add to home screen”. ")
                            append("They are not real apps and VirusTotal has nothing on them.")
                            if (webApkCount > 0) {
                                append(" Currently ")
                                append(if (hideWebApks) "hiding" else "showing")
                                append(" $webApkCount.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextSecondary
                    )
                }
                Switch(
                    checked = hideWebApks,
                    onCheckedChange = onSetHideWebApks,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmoledTextPrimary,
                        checkedTrackColor = AppleGreen,
                        uncheckedThumbColor = AmoledTextSecondary,
                        uncheckedTrackColor = AmoledSurfaceHigh
                    )
                )
            }
        }

        // Gemini AI Key (Optional)
        Text(
            "Gemini AI Key (Optional)",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppleCircleIconBadge(
                        icon = if (geminiApiKeySaved) AppleIcons.Sparkle else AppleIcons.Key,
                        iconTint = AmoledTextPrimary,
                        containerColor = if (geminiApiKeySaved) AppleGreen else ApplePurple,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Text(
                        text = if (geminiApiKeySaved) "Gemini key saved (encrypted)" else "No Gemini key configured",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary
                    )
                }
                Text(
                    "Used only for in-app report analysis via the floating AI button. Encrypted locally with Android Keystore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Enter Gemini API key") },
                    singleLine = true,
                    visualTransformation = if (geminiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { geminiKeyVisible = !geminiKeyVisible }) {
                            Icon(
                                imageVector = if (geminiKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = AmoledTextSecondary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = VetoShapes.Pill,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AmoledSurfaceHigh,
                        unfocusedContainerColor = AmoledSurfaceHigh,
                        focusedBorderColor = AppleBlue,
                        unfocusedBorderColor = AmoledDivider,
                        focusedTextColor = AmoledTextPrimary,
                        unfocusedTextColor = AmoledTextPrimary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlatOutlinedButton(
                        text = "Get Gemini key",
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        horizontalPadding = 12.dp,
                        onClick = { openUrl(context, "https://aistudio.google.com/apikey") },
                        modifier = Modifier.weight(1.25f)
                    )
                    FlatButton(
                        text = "Save",
                        icon = Icons.Default.Done,
                        horizontalPadding = 12.dp,
                        enabled = geminiKeyInput.isNotBlank(),
                        onClick = {
                            onSaveGeminiApiKey(geminiKeyInput)
                            geminiKeyInput = ""
                        },
                        modifier = Modifier.weight(0.75f)
                    )
                }

                // Test Gemini API button (works with typed key or saved key)
                val canTestGemini = (geminiKeyInput.isNotBlank() || geminiApiKeySaved) &&
                    geminiTestState !is GeminiTestState.Testing
                FlatOutlinedButton(
                    text = if (geminiTestState is GeminiTestState.Testing) "Testing Gemini API…" else "Test Gemini API",
                    icon = Icons.Default.Science,
                    enabled = canTestGemini,
                    contentColor = ApplePurple,
                    borderColor = ApplePurple.copy(alpha = 0.45f),
                    onClick = {
                        onTestGeminiApi(geminiKeyInput.takeIf { it.isNotBlank() })
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Live test status banner
                when (geminiTestState) {
                    is GeminiTestState.Testing -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(VetoShapes.Input)
                                .background(TintPurple)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ApplePurple,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = geminiTestState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmoledTextPrimary
                            )
                        }
                    }

                    is GeminiTestState.Success -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(VetoShapes.Input)
                                .background(TintGreen)
                                .border(
                                    BorderStroke(0.75.dp, AppleGreen.copy(alpha = 0.4f)),
                                    VetoShapes.Input
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Done,
                                contentDescription = null,
                                tint = AppleGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = geminiTestState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = AmoledTextPrimary
                                )
                                if (geminiTestState.modelCount > 0) {
                                    Text(
                                        text = "${geminiTestState.modelCount} available models loaded • Auto-retry & fallback active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AppleGreen
                                    )
                                }
                            }
                        }
                    }

                    is GeminiTestState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(VetoShapes.Input)
                                .background(TintRed)
                                .border(
                                    BorderStroke(0.75.dp, AppleRed.copy(alpha = 0.4f)),
                                    VetoShapes.Input
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = AppleRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = geminiTestState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmoledTextPrimary
                            )
                        }
                    }

                    GeminiTestState.Idle -> Unit
                }

                HorizontalDivider(thickness = 0.5.dp, color = GlassBorderSubtle)

                // Available Gemini models selector + refresh
                val activeModelInfo = availableGeminiModels.firstOrNull { it.id == selectedGeminiModel }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gemini model",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = AmoledTextPrimary
                        )
                        Text(
                            text = "Auto-retries when busy and switches model if unavailable",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmoledTextSecondary
                        )
                    }
                    IconButton(
                        enabled = (geminiKeyInput.isNotBlank() || geminiApiKeySaved) && !geminiModelsLoading,
                        onClick = {
                            onRefreshGeminiModels(geminiKeyInput.takeIf { it.isNotBlank() })
                            modelsExpanded = true
                        }
                    ) {
                        if (geminiModelsLoading) {
                            CircularProgressIndicator(
                                color = AppleBlue,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh available models",
                                tint = if (geminiKeyInput.isNotBlank() || geminiApiKeySaved) AppleBlue else AmoledTextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(VetoShapes.Input)
                        .background(AmoledSurfaceHigh)
                        .border(0.75.dp, GlassBorderSubtle, VetoShapes.Input)
                        .clickable { modelsExpanded = !modelsExpanded }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppleCircleIconBadge(
                        icon = AppleIcons.Sparkle,
                        iconTint = ApplePurple,
                        containerColor = TintPurple,
                        size = 32.dp,
                        iconSize = 16.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeModelInfo?.displayName ?: selectedGeminiModel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = AmoledTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selectedGeminiModel,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmoledTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${availableGeminiModels.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppleBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (modelsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (modelsExpanded) "Collapse models" else "Expand models",
                        tint = AmoledTextSecondary
                    )
                }

                AnimatedVisibility(visible = modelsExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(VetoShapes.Input)
                            .background(AmoledSurface)
                            .border(0.75.dp, GlassBorderSubtle, VetoShapes.Input),
                        verticalArrangement = Arrangement.Top
                    ) {
                        availableGeminiModels.forEachIndexed { index, model ->
                            val isSelected = model.id == selectedGeminiModel
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectGeminiModel(model.id)
                                        modelsExpanded = false
                                    }
                                    .background(if (isSelected) TintPurple.copy(alpha = 0.55f) else Color.Transparent)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = model.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = AmoledTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (model.isRecommended) {
                                            Text(
                                                text = "Recommended",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AppleOrange
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (model.description.isNotBlank()) {
                                            "${model.id} • ${model.description}"
                                        } else {
                                            model.id
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmoledTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = ApplePurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (index < availableGeminiModels.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = GlassBorderSubtle)
                            }
                        }
                    }
                }

                if (geminiApiKeySaved) {
                    TextButton(
                        onClick = {
                            onSaveGeminiApiKey("")
                            geminiKeyInput = ""
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Remove Gemini key", color = AppleRed)
                    }
                }
            }
        }

        // AI Report Prompt
        Text(
            "AI report prompt",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppleCircleIconBadge(
                        icon = AppleIcons.BubbleText,
                        iconTint = AmoledTextPrimary,
                        containerColor = AppleBlue,
                        size = 30.dp,
                        iconSize = 16.dp
                    )
                    Text(
                        "Export instructions",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary
                    )
                }
                Text(
                    "Instructions added at the top of exported or shared .md reports so an AI assistant explains the scan result and gives its assessment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    label = { Text("Prompt for AI") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    shape = VetoShapes.Input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AmoledSurfaceHigh,
                        unfocusedContainerColor = AmoledSurfaceHigh,
                        focusedBorderColor = AppleBlue,
                        unfocusedBorderColor = AmoledDivider,
                        focusedTextColor = AmoledTextPrimary,
                        unfocusedTextColor = AmoledTextPrimary
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onResetAiPrompt,
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Text(
                            "Reset default",
                            color = AmoledTextSecondary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlatButton(
                        text = "Save prompt",
                        icon = Icons.Default.Done,
                        horizontalPadding = 12.dp,
                        enabled = promptDraft.isNotBlank() && promptDraft.trim() != aiPrompt.trim(),
                        onClick = { onSetAiPrompt(promptDraft) },
                        modifier = Modifier.weight(1.05f)
                    )
                }
            }
        }

        // FAQ / Instructions
        Text(
            "How to get your key",
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.titleMedium,
            color = AmoledTextSecondary
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.Card),
            shape = VetoShapes.Card,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppleCircleIconBadge(
                        icon = AppleIcons.Info,
                        iconTint = AmoledTextPrimary,
                        containerColor = AppleOrange,
                        size = 30.dp,
                        iconSize = 16.dp
                    )
                    Text(
                        "Free VirusTotal account",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AmoledTextPrimary
                    )
                }
                Text(
                    "Create a free VirusTotal account, then open your profile menu (top-right) and choose “API key”. Copy the key shown there and paste it above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmoledTextPrimary
                )
                Text(
                    "Note: the free key allows up to 4 lookups per minute by default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmoledTextSecondary
                )
                FlatOutlinedButton(
                    text = "Get your API key",
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    onClick = { openUrl(context, VT_API_KEY_URL) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
