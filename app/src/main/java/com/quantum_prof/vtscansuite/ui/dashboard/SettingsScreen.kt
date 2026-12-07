// ui/dashboard/SettingsScreen.kt
package com.quantum_prof.vtscansuite.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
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
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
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
    onSaveGeminiApiKey: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    var geminiKeyInput by remember { mutableStateOf("") }
    var geminiKeyVisible by remember { mutableStateOf(false) }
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
                Icon(
                    if (apiKeySaved) Icons.Default.Done else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (apiKeySaved) AppleGreen else AppleRed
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
            shape = VetoShapes.Input,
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (geminiApiKeySaved) Icons.Default.VerifiedUser else Icons.Default.Key,
                        contentDescription = null,
                        tint = if (geminiApiKeySaved) AppleGreen else AppleBlue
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
                    FlatOutlinedButton(
                        text = "Get Gemini key",
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        onClick = { openUrl(context, "https://aistudio.google.com/apikey") },
                        modifier = Modifier.weight(1f)
                    )
                    FlatButton(
                        text = "Save",
                        icon = Icons.Default.Done,
                        enabled = geminiKeyInput.isNotBlank(),
                        onClick = {
                            onSaveGeminiApiKey(geminiKeyInput)
                            geminiKeyInput = ""
                        },
                        modifier = Modifier.weight(1f)
                    )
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
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset default", color = AmoledTextSecondary, fontWeight = FontWeight.Medium)
                    }
                    FlatButton(
                        text = "Save prompt",
                        icon = Icons.Default.Done,
                        enabled = promptDraft.isNotBlank() && promptDraft.trim() != aiPrompt.trim(),
                        onClick = { onSetAiPrompt(promptDraft) },
                        modifier = Modifier.weight(1f)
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
