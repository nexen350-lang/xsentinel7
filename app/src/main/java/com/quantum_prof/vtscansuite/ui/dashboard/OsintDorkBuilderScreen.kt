package com.quantum_prof.vtscansuite.ui.dashboard

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.offline.DorkEngine
import com.quantum_prof.vtscansuite.offline.DorkExportItem
import com.quantum_prof.vtscansuite.offline.GeneratedDork
import com.quantum_prof.vtscansuite.offline.OfflinePreferencesStore
import com.quantum_prof.vtscansuite.offline.OsintDorkBuilder
import com.quantum_prof.vtscansuite.offline.SavedDorkBookmark
import com.quantum_prof.vtscansuite.ui.components.AppleCircleIconBadge
import com.quantum_prof.vtscansuite.ui.components.AppleIcons
import com.quantum_prof.vtscansuite.ui.components.FlatOutlinedButton
import com.quantum_prof.vtscansuite.ui.components.frostedGlass
import com.quantum_prof.vtscansuite.ui.components.frostedTintedGlass
import com.quantum_prof.vtscansuite.ui.theme.AmoledDivider
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurface
import com.quantum_prof.vtscansuite.ui.theme.AmoledSurfaceHigh
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextMuted
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextPrimary
import com.quantum_prof.vtscansuite.ui.theme.AmoledTextSecondary
import com.quantum_prof.vtscansuite.ui.theme.AppleBlue
import com.quantum_prof.vtscansuite.ui.theme.AppleGreen
import com.quantum_prof.vtscansuite.ui.theme.AppleOrange
import com.quantum_prof.vtscansuite.ui.theme.ApplePurple
import com.quantum_prof.vtscansuite.ui.theme.AppleRed
import com.quantum_prof.vtscansuite.ui.theme.TintBlue
import com.quantum_prof.vtscansuite.ui.theme.TintGreen
import com.quantum_prof.vtscansuite.ui.theme.TintOrange
import com.quantum_prof.vtscansuite.ui.theme.TintPurple
import com.quantum_prof.vtscansuite.ui.theme.TintRed
import com.quantum_prof.vtscansuite.ui.theme.VetoShapes
import com.quantum_prof.vtscansuite.ui.util.openUrl
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OsintDorkBuilderScreen() {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(OfflinePreferencesStore.loadDorkSettings(context)) }
    var recents by remember { mutableStateOf(OfflinePreferencesStore.loadRecentDorkTargets(context)) }
    var bookmarks by remember { mutableStateOf(OfflinePreferencesStore.loadDorkBookmarks(context)) }

    var showBookmarksTab by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var bookmarkSearch by remember { mutableStateOf("") }
    var pendingBookmark by remember { mutableStateOf<GeneratedDork?>(null) }
    var noteDraft by remember { mutableStateOf("") }

    var selectedEngine by remember { mutableStateOf(DorkEngine.GOOGLE) }
    var targetInput by remember { mutableStateOf("") }
    var keywordInput by remember { mutableStateOf("") }
    var selectedFileTypes by remember { mutableStateOf(setOf("pdf")) }
    var useExactMatch by remember { mutableStateOf(settings.defaultExactMatch) }
    var excludeWww by remember { mutableStateOf(settings.defaultExcludeWww) }

    val (engineAccent, engineTint) = engineColors(selectedEngine)

    val customDork = remember(
        selectedEngine,
        targetInput,
        keywordInput,
        selectedFileTypes,
        useExactMatch,
        excludeWww
    ) {
        OsintDorkBuilder.buildCustomQuery(
            engine = selectedEngine,
            rawTarget = targetInput,
            extraKeyword = keywordInput,
            selectedFileTypes = selectedFileTypes,
            useExactMatch = useExactMatch,
            excludeWww = excludeWww
        )
    }

    val templateDorks = remember(
        selectedEngine,
        targetInput,
        keywordInput,
        selectedFileTypes,
        excludeWww
    ) {
        OsintDorkBuilder.generateForEngine(
            engine = selectedEngine,
            rawTarget = targetInput,
            extraKeyword = keywordInput,
            selectedFileTypes = selectedFileTypes,
            excludeWww = excludeWww
        )
    }

    fun recordRecentIfValid() {
        val clean = targetInput.trim()
        if (clean.length >= 2) {
            recents = OfflinePreferencesStore.pushRecentDorkTarget(context, clean)
        }
    }

    fun isBookmarked(dork: GeneratedDork): Boolean =
        bookmarks.any { it.engine == dork.engine.name && it.query.equals(dork.query, ignoreCase = true) }

    if (showSettings) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = sheetState,
            containerColor = AmoledSurface,
            contentColor = AmoledTextPrimary,
            shape = VetoShapes.Sheet
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "OSINT Dork Builder Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AmoledTextPrimary
                )
                OfflineSettingSwitchRow(
                    title = "Default exclude www",
                    subtitle = "Automatically add -site:www.target on Google",
                    checked = settings.defaultExcludeWww,
                    onCheckedChange = {
                        settings = settings.copy(defaultExcludeWww = it)
                        excludeWww = it
                        OfflinePreferencesStore.saveDorkSettings(context, settings)
                    }
                )
                OfflineSettingSwitchRow(
                    title = "Default exact quotes",
                    subtitle = "Wrap custom target/keyword in double quotes",
                    checked = settings.defaultExactMatch,
                    onCheckedChange = {
                        settings = settings.copy(defaultExactMatch = it)
                        useExactMatch = it
                        OfflinePreferencesStore.saveDorkSettings(context, settings)
                    }
                )
                if (recents.isNotEmpty()) {
                    FlatOutlinedButton(
                        text = "Clear recent targets (${recents.size})",
                        icon = Icons.Default.Close,
                        contentColor = AppleOrange,
                        borderColor = AppleOrange.copy(alpha = 0.4f),
                        onClick = {
                            OfflinePreferencesStore.clearRecentDorkTargets(context)
                            recents = emptyList()
                            Toast.makeText(context, "Recent targets cleared", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (bookmarks.isNotEmpty()) {
                    FlatOutlinedButton(
                        text = "Clear all bookmarks (${bookmarks.size})",
                        icon = Icons.Default.Delete,
                        contentColor = AppleRed,
                        borderColor = AppleRed.copy(alpha = 0.4f),
                        onClick = {
                            OfflinePreferencesStore.clearDorkBookmarks(context)
                            bookmarks = emptyList()
                            Toast.makeText(context, "Bookmarks cleared", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    pendingBookmark?.let { dorkToSave ->
        AlertDialog(
            onDismissRequest = {
                pendingBookmark = null
                noteDraft = ""
            },
            containerColor = AmoledSurface,
            titleContentColor = AmoledTextPrimary,
            textContentColor = AmoledTextSecondary,
            title = { Text("Save bookmark", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${dorkToSave.title} (${dorkToSave.engine.label})",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmoledTextPrimary
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Optional note") },
                        placeholder = { Text("e.g. Q1 audit check", color = AmoledTextMuted) },
                        singleLine = true,
                        shape = VetoShapes.Input,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppleBlue,
                            unfocusedBorderColor = AmoledDivider,
                            focusedTextColor = AmoledTextPrimary,
                            unfocusedTextColor = AmoledTextPrimary,
                            focusedContainerColor = AmoledSurfaceHigh,
                            unfocusedContainerColor = AmoledSurfaceHigh
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val bm = SavedDorkBookmark(
                            id = UUID.randomUUID().toString(),
                            title = dorkToSave.title,
                            engine = dorkToSave.engine.name,
                            query = dorkToSave.query,
                            searchUrl = dorkToSave.searchUrl,
                            note = noteDraft.trim()
                        )
                        bookmarks = OfflinePreferencesStore.saveDorkBookmark(context, bm)
                        recordRecentIfValid()
                        Toast.makeText(context, "Saved to bookmarks", Toast.LENGTH_SHORT).show()
                        pendingBookmark = null
                        noteDraft = ""
                    }
                ) {
                    Text("Save", color = AppleBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBookmark = null; noteDraft = "" }) {
                    Text("Cancel", color = AmoledTextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mode tabs + settings button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill(
                label = "Builder (8)",
                selected = !showBookmarksTab,
                onClick = { showBookmarksTab = false }
            )
            FilterPill(
                label = "Bookmarks (${bookmarks.size})",
                selected = showBookmarksTab,
                onClick = { showBookmarksTab = true }
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { showSettings = true },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(AmoledSurface)
                    .border(0.6.dp, AmoledDivider, CircleShape)
            ) {
                Icon(AppleIcons.Sliders, contentDescription = "Settings", tint = AmoledTextPrimary, modifier = Modifier.size(18.dp))
            }
        }

        if (showBookmarksTab) {
            BookmarksView(
                bookmarks = bookmarks,
                searchQuery = bookmarkSearch,
                onSearchChange = { bookmarkSearch = it },
                onCopy = { q -> copyOfflineText(context, "OSINT Dork", q, "Query copied") },
                onOpen = { url -> openUrl(context, url) },
                onDelete = { id ->
                    bookmarks = OfflinePreferencesStore.deleteDorkBookmark(context, id)
                    Toast.makeText(context, "Bookmark removed", Toast.LENGTH_SHORT).show()
                },
                onExportAll = {
                    val exportItems = bookmarks.map { bm ->
                        DorkExportItem(
                            title = bm.title,
                            engineLabel = DorkEngine.entries.firstOrNull { it.name == bm.engine }?.label ?: bm.engine,
                            query = bm.query,
                            searchUrl = bm.searchUrl,
                            note = bm.note
                        )
                    }
                    shareOfflineText(
                        context = context,
                        title = "Export OSINT Bookmarks",
                        text = OsintDorkBuilder.exportBookmarksMarkdown(exportItems)
                    )
                }
            )
            return@Column
        }

        // Engine selector pills (all 8)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DorkEngine.entries.forEach { engine ->
                FilterPill(
                    label = engine.label,
                    selected = selectedEngine == engine,
                    onClick = { selectedEngine = engine }
                )
            }
        }

        // Recent targets strip
        if (recents.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "RECENT TARGETS",
                    color = AmoledTextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recents.forEach { recent ->
                        FilterPill(
                            label = recent.take(26),
                            selected = targetInput.equals(recent, ignoreCase = true),
                            onClick = { targetInput = recent }
                        )
                    }
                }
            }
        }

        // Inputs & options card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(shape = VetoShapes.HeroCard)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppleCircleIconBadge(
                    icon = AppleIcons.Search,
                    iconTint = AmoledTextPrimary,
                    containerColor = engineAccent,
                    size = 36.dp,
                    iconSize = 18.dp,
                    borderColor = Color.White.copy(alpha = 0.18f)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedEngine.label,
                        color = AmoledTextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = selectedEngine.subtitle,
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            OutlinedTextField(
                value = targetInput,
                onValueChange = { targetInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Target domain, email, or name") },
                placeholder = {
                    Text(
                        when (selectedEngine) {
                            DorkEngine.SHODAN, DorkEngine.CENSYS -> "example.com or Acme Corp"
                            DorkEngine.PASTES -> "name@example.com or domain"
                            DorkEngine.REDDIT, DorkEngine.LINKEDIN -> "Acme Corp or example.com"
                            else -> "example.com"
                        },
                        color = AmoledTextMuted
                    )
                },
                singleLine = true,
                shape = VetoShapes.Pill,
                trailingIcon = {
                    if (targetInput.isNotEmpty()) {
                        IconButton(onClick = { targetInput = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val pasted = readClipboardText(context)
                                if (!pasted.isNullOrBlank()) {
                                    targetInput = pasted.trim()
                                } else {
                                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste", tint = engineAccent)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = engineAccent,
                    unfocusedBorderColor = AmoledDivider,
                    focusedTextColor = AmoledTextPrimary,
                    unfocusedTextColor = AmoledTextPrimary,
                    focusedContainerColor = AmoledSurface,
                    unfocusedContainerColor = AmoledSurface
                )
            )

            OutlinedTextField(
                value = keywordInput,
                onValueChange = { keywordInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (selectedEngine == DorkEngine.WAYBACK) "Optional path (e.g. robots.txt)" else "Optional keyword or operator") },
                placeholder = { Text("login, dashboard, invoice…", color = AmoledTextMuted) },
                singleLine = true,
                shape = VetoShapes.Pill,
                trailingIcon = {
                    if (keywordInput.isNotEmpty()) {
                        IconButton(onClick = { keywordInput = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = engineAccent,
                    unfocusedBorderColor = AmoledDivider,
                    focusedTextColor = AmoledTextPrimary,
                    unfocusedTextColor = AmoledTextPrimary,
                    focusedContainerColor = AmoledSurface,
                    unfocusedContainerColor = AmoledSurface
                )
            )

            // Quick operator chips
            if (selectedEngine != DorkEngine.WAYBACK) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "QUICK OPERATORS",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OsintDorkBuilder.quickOperators.forEach { op ->
                            CompactTagClickable(label = op, color = engineAccent) {
                                keywordInput = if (keywordInput.isBlank()) op else "${keywordInput.trim()} $op"
                            }
                        }
                    }
                }
            }

            // Google filetype pills
            if (selectedEngine == DorkEngine.GOOGLE) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "FILE TYPES",
                        color = AmoledTextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OsintDorkBuilder.fileTypeOptions.forEach { ext ->
                            val active = ext in selectedFileTypes
                            FilterPill(
                                label = ".$ext",
                                selected = active,
                                onClick = {
                                    selectedFileTypes = if (active && selectedFileTypes.size > 1) {
                                        selectedFileTypes - ext
                                    } else if (active) {
                                        selectedFileTypes
                                    } else {
                                        selectedFileTypes + ext
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (selectedEngine != DorkEngine.WAYBACK) {
                OfflineSettingSwitchRow(
                    title = "Exact quotes for custom query",
                    subtitle = "Wrap target & keyword cleanly",
                    checked = useExactMatch,
                    onCheckedChange = { useExactMatch = it }
                )
            }
            if (selectedEngine == DorkEngine.GOOGLE) {
                OfflineSettingSwitchRow(
                    title = "Exclude www subdomain",
                    subtitle = "Focus subdomain discovery away from www",
                    checked = excludeWww,
                    onCheckedChange = { excludeWww = it }
                )
            }
        }

        // Live custom query card
        if (customDork.query.isNotEmpty()) {
            DorkQueryCard(
                dork = customDork,
                accentColor = engineAccent,
                tintColor = engineTint,
                highlighted = true,
                saved = isBookmarked(customDork),
                onToggleBookmark = {
                    val existing = bookmarks.firstOrNull {
                        it.engine == customDork.engine.name && it.query.equals(customDork.query, ignoreCase = true)
                    }
                    if (existing != null) {
                        bookmarks = OfflinePreferencesStore.deleteDorkBookmark(context, existing.id)
                        Toast.makeText(context, "Bookmark removed", Toast.LENGTH_SHORT).show()
                    } else {
                        pendingBookmark = customDork
                    }
                },
                onCopy = {
                    recordRecentIfValid()
                    copyOfflineText(context, "OSINT Dork", customDork.query, "Query copied")
                },
                onShare = {
                    recordRecentIfValid()
                    shareOfflineText(context, "Share query", "${customDork.title}\n${customDork.query}\n\n${customDork.searchUrl}")
                },
                onOpen = {
                    recordRecentIfValid()
                    openUrl(context, customDork.searchUrl)
                }
            )
        }

        // Bulk pack export header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TEMPLATES (${templateDorks.size})",
                color = AmoledTextSecondary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactTagClickable(label = "Copy pack", color = engineAccent) {
                    recordRecentIfValid()
                    val pack = OsintDorkBuilder.exportPackMarkdown(selectedEngine, targetInput, templateDorks)
                    copyOfflineText(context, "${selectedEngine.label} Pack", pack, "Markdown pack copied")
                }
                CompactTagClickable(label = "Share pack", color = AppleBlue) {
                    recordRecentIfValid()
                    val pack = OsintDorkBuilder.exportPackMarkdown(selectedEngine, targetInput, templateDorks)
                    shareOfflineText(context, "Share ${selectedEngine.label} Query Pack", pack)
                }
            }
        }

        templateDorks.forEach { dork ->
            DorkQueryCard(
                dork = dork,
                accentColor = engineAccent,
                tintColor = engineTint,
                highlighted = false,
                saved = isBookmarked(dork),
                onToggleBookmark = {
                    val existing = bookmarks.firstOrNull {
                        it.engine == dork.engine.name && it.query.equals(dork.query, ignoreCase = true)
                    }
                    if (existing != null) {
                        bookmarks = OfflinePreferencesStore.deleteDorkBookmark(context, existing.id)
                        Toast.makeText(context, "Bookmark removed", Toast.LENGTH_SHORT).show()
                    } else {
                        pendingBookmark = dork
                    }
                },
                onCopy = {
                    recordRecentIfValid()
                    copyOfflineText(context, "OSINT Dork", dork.query, "Query copied")
                },
                onShare = {
                    recordRecentIfValid()
                    shareOfflineText(context, "Share query", "${dork.title} (${dork.engine.label})\n${dork.query}\n\n${dork.searchUrl}")
                },
                onOpen = {
                    recordRecentIfValid()
                    openUrl(context, dork.searchUrl)
                }
            )
        }

        Text(
            text = "All queries are generated locally offline. Use responsibly for public-data research and defensive asset audits.",
            color = AmoledTextSecondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BookmarksView(
    bookmarks: List<SavedDorkBookmark>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onCopy: (String) -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onExportAll: () -> Unit
) {
    val filtered = remember(bookmarks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) bookmarks
        else bookmarks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.query.contains(q, ignoreCase = true) ||
                it.note.contains(q, ignoreCase = true) ||
                it.engine.contains(q, ignoreCase = true)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search saved queries or notes…", color = AmoledTextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AmoledTextSecondary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = AmoledTextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = VetoShapes.Pill,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppleBlue,
                unfocusedBorderColor = AmoledDivider,
                focusedTextColor = AmoledTextPrimary,
                unfocusedTextColor = AmoledTextPrimary,
                focusedContainerColor = AmoledSurface,
                unfocusedContainerColor = AmoledSurface
            )
        )

        if (bookmarks.isNotEmpty()) {
            FlatOutlinedButton(
                text = "Export all as Markdown (${bookmarks.size})",
                icon = Icons.Default.Share,
                onClick = onExportAll,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(shape = VetoShapes.Card)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (bookmarks.isEmpty()) {
                        "No saved bookmarks yet. Tap the bookmark icon on any query card to save it offline."
                    } else {
                        "No bookmarks match your search."
                    },
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            filtered.forEach { bm ->
                val engine = DorkEngine.entries.firstOrNull { it.name == bm.engine } ?: DorkEngine.GOOGLE
                val (accent, _) = engineColors(engine)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlass(shape = VetoShapes.Card)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = bm.title,
                            color = AmoledTextPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CompactTag(engine.label, accent)
                        IconButton(onClick = { onDelete(bm.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AppleRed, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (bm.note.isNotBlank()) {
                        Text(
                            text = bm.note,
                            color = AmoledTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    SelectionContainer {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(VetoShapes.Input)
                                .background(Color.Black.copy(alpha = 0.4f))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = bm.query,
                                color = accent,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DorkActionPill(
                            label = "Copy",
                            icon = Icons.Default.ContentCopy,
                            tint = AmoledTextPrimary,
                            containerColor = AmoledSurfaceHigh,
                            onClick = { onCopy(bm.query) },
                            modifier = Modifier.weight(1f)
                        )
                        if (bm.searchUrl.isNotBlank()) {
                            DorkActionPill(
                                label = "Open",
                                icon = Icons.AutoMirrored.Filled.OpenInNew,
                                tint = AmoledTextPrimary,
                                containerColor = accent,
                                onClick = { onOpen(bm.searchUrl) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DorkQueryCard(
    dork: GeneratedDork,
    accentColor: Color,
    tintColor: Color,
    highlighted: Boolean,
    saved: Boolean,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onOpen: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (highlighted) {
                    Modifier.frostedTintedGlass(
                        tintColor = tintColor,
                        accentColor = accentColor,
                        shape = VetoShapes.Card,
                        borderWidth = 0.9.dp
                    )
                } else {
                    Modifier.frostedGlass(shape = VetoShapes.Card)
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = dork.title,
                    color = AmoledTextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dork.description,
                    color = AmoledTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onToggleBookmark, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (saved) "Remove bookmark" else "Save bookmark",
                    tint = if (saved) accentColor else AmoledTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        SelectionContainer {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(VetoShapes.Input)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.08f), VetoShapes.Input)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = dork.query,
                    color = accentColor,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DorkActionPill(
                label = "Copy",
                icon = Icons.Default.ContentCopy,
                tint = AmoledTextPrimary,
                containerColor = AmoledSurfaceHigh,
                onClick = onCopy,
                modifier = Modifier.weight(1f)
            )
            DorkActionPill(
                label = "Share",
                icon = Icons.Default.Share,
                tint = AmoledTextPrimary,
                containerColor = AmoledSurfaceHigh,
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
            DorkActionPill(
                label = "Open",
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                tint = AmoledTextPrimary,
                containerColor = accentColor,
                onClick = onOpen,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DorkActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactTagClickable(label: String, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

private fun engineColors(engine: DorkEngine): Pair<Color, Color> = when (engine) {
    DorkEngine.GOOGLE -> AppleBlue to TintBlue
    DorkEngine.GITHUB -> ApplePurple to TintPurple
    DorkEngine.SHODAN -> AppleOrange to TintOrange
    DorkEngine.CENSYS -> AppleGreen to TintGreen
    DorkEngine.PASTES -> AppleRed to TintRed
    DorkEngine.REDDIT -> Color(0xFFFF6932) to Color(0x28FF6932)
    DorkEngine.WAYBACK -> Color(0xFF64D2FF) to Color(0x2664D2FF)
    DorkEngine.LINKEDIN -> Color(0xFF5E5CE6) to Color(0x285E5CE6)
}

private fun readClipboardText(context: Context): String? = runCatching {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
}.getOrNull()
