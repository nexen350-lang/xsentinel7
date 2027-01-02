// ui/intro/IntroScreen.kt
package com.quantum_prof.vtscansuite.ui.intro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantum_prof.vtscansuite.ui.components.FlatButton
import com.quantum_prof.vtscansuite.ui.components.ambientSlateBackdrop
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.util.VT_API_KEY_URL
import com.quantum_prof.vtscansuite.ui.util.openUrl
import kotlinx.coroutines.delay

/**
 * Splash / onboarding screen. Plays a short entrance animation and either
 * continues automatically when an API key is already saved or shows API key onboarding.
 */
@Composable
fun IntroScreen(
    apiKeySaved: Boolean,
    onSaveApiKey: (String) -> Unit,
    onContinue: () -> Unit
) {
    val logoScale = remember { Animatable(0.55f) }
    var showContent by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        )
        showContent = true
    }
    val titleAlpha = animateFloatAsState(
        targetValue = if (showContent) 1f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "titleAlpha"
    )

    val infinite = rememberInfiniteTransition(label = "intro")
    val ring = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "ring"
    )

    LaunchedEffect(showContent, apiKeySaved) {
        if (showContent && apiKeySaved) {
            delay(550)
            onContinue()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .ambientSlateBackdrop()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))

        // Flat radar rings + dark green circle shield-check icon
        Box(modifier = Modifier.size(164.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val maxR = size.minDimension / 2f
                val count = 3
                val ringPhase = ring.value
                for (i in 0 until count) {
                    val p = (ringPhase + i.toFloat() / count) % 1f
                    drawCircle(
                        color = AppleGreen,
                        radius = maxR * (0.45f + p * 0.55f),
                        style = Stroke(width = 2.dp.toPx()),
                        alpha = (1f - p) * 0.35f
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        val s = logoScale.value
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(TintGreen)
                    .border(0.5.dp, AmoledDivider, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = AppleGreen,
                    modifier = Modifier.size(46.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier.graphicsLayer { alpha = titleAlpha.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Sentinel",
                fontSize = 32.sp,
                fontWeight = FontWeight.Medium,
                color = AmoledTextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "The native, open source\nVirusTotal client.",
                style = MaterialTheme.typography.bodyLarge,
                color = AmoledTextSecondary,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.weight(1f))

        if (!apiKeySaved) {
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(400)) + slideInVertically(tween(450)) { it / 3 }
            ) {
                ApiKeyOnboarding(onSaveApiKey = onSaveApiKey, onContinue = onContinue)
            }
        }
    }
}

@Composable
private fun ApiKeyOnboarding(
    onSaveApiKey: (String) -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    var key by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Add your free VirusTotal API key to start scanning. Create a free account, open your profile menu (top-right) and choose “API key”, then paste it below.",
            style = MaterialTheme.typography.bodyMedium,
            color = AmoledTextSecondary,
            textAlign = TextAlign.Center
        )
        TextButton(
            onClick = { openUrl(context, VT_API_KEY_URL) }
        ) {
            Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = AppleBlue
            )
            Spacer(Modifier.width(8.dp))
            Text("Get your API key", fontWeight = FontWeight.Medium, color = AppleBlue)
        }
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text("VirusTotal API key") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = VetoShapes.Input,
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
                Row {
                    IconButton(onClick = { keyVisible = !keyVisible }) {
                        Icon(
                            if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (keyVisible) "Hide key" else "Show key",
                            tint = AmoledTextSecondary
                        )
                    }
                    if (key.isNotEmpty()) {
                        IconButton(onClick = { key = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = AmoledTextSecondary)
                        }
                    }
                }
            }
        )
        FlatButton(
            text = "Get started",
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            enabled = key.isNotBlank(),
            onClick = {
                onSaveApiKey(key.trim())
                onContinue()
            },
            modifier = Modifier.fillMaxWidth()
        )
        TextButton(onClick = onContinue) {
            Text("Skip for now", color = AmoledTextSecondary, fontWeight = FontWeight.Normal)
        }
    }
}
