package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ToolboxApp
import com.example.data.db.TranslationHistoryItem
import com.example.data.model.ToolboxPreferences
import com.example.data.prefs.TranslationEngine
import com.example.service.ToolboxAccessibilityService
import com.example.util.MediaStoreHelper
import kotlinx.coroutines.launch

/**
 * Combined Screen Text Selection & Copy + Translation tool.
 * Supports:
 * 1. Region OCR capture (works on images, games, PDFs, non-selectable apps)
 * 2. Accessibility visible-node text read (instant when Accessibility is active)
 * 3. Clipboard / ACTION_PROCESS_TEXT direct intake
 * 4. Offline ML Kit Translation + auto-language detection + online MyMemory fallback
 */
@Composable
fun TextSelectionTranslateTool(
    prefs: ToolboxPreferences,
    initialText: String = "",
    startInTranslateMode: Boolean = false,
    onRequestScreenOcr: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val historyDao = remember { ToolboxApp.instance.database.translationHistoryDao() }
    val history by historyDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    var sourceText by remember(initialText) { mutableStateOf(initialText) }
    var translatedText by remember { mutableStateOf("") }
    var detectedLang by remember { mutableStateOf<String?>(null) }
    var srcLang by remember(prefs.translateSourceLang) {
        mutableStateOf(if (prefs.translateAutoDetect) "auto" else prefs.translateSourceLang)
    }
    var dstLang by remember(prefs.translateTargetLang) { mutableStateOf(prefs.translateTargetLang) }
    var isWorking by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showTranslatePane by remember(startInTranslateMode) { mutableStateOf(startInTranslateMode) }
    var showHistory by remember { mutableStateOf(false) }
    var pickLangFor by remember { mutableStateOf<String?>(null) } // "src" or "dst"

    fun runTranslation() {
        if (sourceText.isBlank()) {
            feedback = "Enter or capture text first."
            return
        }
        scope.launch {
            isWorking = true
            feedback = null
            TranslationEngine.translate(
                text = sourceText,
                sourceCode = srcLang,
                targetCode = dstLang,
                preferOffline = prefs.translatePreferOffline,
                provider = prefs.translateProvider
            ).onSuccess { (out, resolvedSrc) ->
                translatedText = out
                detectedLang = resolvedSrc
                if (prefs.translateHistoryEnabled && out.isNotBlank()) {
                    historyDao.insert(
                        TranslationHistoryItem(
                            sourceText = sourceText,
                            translatedText = out,
                            sourceLang = resolvedSrc,
                            targetLang = dstLang
                        )
                    )
                }
            }.onFailure { err ->
                feedback = "Translation failed: ${err.message}. Try downloading the offline language pack or check internet."
            }
            isWorking = false
        }
    }

    LaunchedEffect(initialText, startInTranslateMode) {
        if (initialText.isNotBlank() && prefs.textSelectAutoCopy) {
            MediaStoreHelper.copyText(context, initialText, "Extracted Text")
            feedback = "Auto-copied extracted text"
        }
        if (initialText.isNotBlank() && startInTranslateMode) {
            runTranslation()
        }
    }

    if (pickLangFor != null) {
        Text(
            if (pickLangFor == "src") "Select Source Language" else "Select Target Language",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp)) {
            if (pickLangFor == "src") {
                item {
                    ListItem(
                        headlineContent = { Text("Auto Detect") },
                        trailingContent = {
                            if (srcLang == "auto") Icon(Icons.Rounded.Check, null)
                        },
                        modifier = Modifier.clickable {
                            srcLang = "auto"
                            pickLangFor = null
                        }
                    )
                }
            }
            items(TranslationEngine.supportedLanguages, key = { it.code }) { lang ->
                val selected = if (pickLangFor == "src") srcLang == lang.code else dstLang == lang.code
                ListItem(
                    headlineContent = { Text(lang.name) },
                    supportingContent = { Text(lang.nativeName) },
                    trailingContent = { if (selected) Icon(Icons.Rounded.Check, null) },
                    modifier = Modifier.clickable {
                        if (pickLangFor == "src") srcLang = lang.code else dstLang = lang.code
                        pickLangFor = null
                    }
                )
            }
        }
        TextButton(onClick = { pickLangFor = null }) { Text("Back") }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mode tabs: Copy / Translate
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !showTranslatePane && !showHistory,
                onClick = { showTranslatePane = false; showHistory = false },
                label = { Text("Select & Copy") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            FilterChip(
                selected = showTranslatePane && !showHistory,
                onClick = { showTranslatePane = true; showHistory = false },
                label = { Text("Translate") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            if (prefs.translateHistoryEnabled) {
                IconButton(onClick = { showHistory = !showHistory }) {
                    Icon(Icons.Rounded.History, contentDescription = "Translation history")
                }
            }
        }

        if (showHistory) {
            if (history.isEmpty()) {
                Text(
                    "No translations yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    "${TranslationEngine.displayName(item.sourceLang)} → ${TranslationEngine.displayName(item.targetLang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(item.sourceText, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                Text(item.translatedText, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            return@Column
        }

        // Capture Actions Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onRequestScreenOcr,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Rounded.CropFree, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Screen OCR", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val a11y = ToolboxAccessibilityService.instance
                    if (a11y != null) {
                        val txt = a11y.extractVisibleScreenText()
                        if (txt.isNotBlank()) {
                            sourceText = txt
                            feedback = "Extracted visible text"
                        } else {
                            feedback = "No readable text nodes on this screen; try Screen OCR."
                        }
                    } else {
                        val clip = MediaStoreHelper.readClipboardText(context)
                        if (!clip.isNullOrBlank()) {
                            sourceText = clip
                            feedback = "Pasted from clipboard"
                        } else {
                            feedback = "Enable Accessibility for node text, or use Screen OCR."
                        }
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Rounded.ContentPaste, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (ToolboxAccessibilityService.instance != null) "Read Screen" else "Paste", maxLines = 1)
            }
        }

        // Editable selectable text field
        OutlinedTextField(
            value = sourceText,
            onValueChange = { sourceText = it },
            label = { Text("Selected / Extracted Text") },
            placeholder = { Text("Tap Screen OCR, Read Screen, or type/paste text…") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        if (!showTranslatePane) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (sourceText.isNotBlank()) {
                            MediaStoreHelper.copyText(context, sourceText, "Copied Text")
                            feedback = "Copied to clipboard"
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = {
                        showTranslatePane = true
                        if (sourceText.isNotBlank()) runTranslation()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Translate")
                }
            }
        } else {
            // Language selector row with Swap button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = { pickLangFor = "src" },
                    label = { Text(TranslationEngine.displayName(srcLang), maxLines = 1) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
                IconButton(
                    onClick = {
                        val realSrc = if (srcLang == "auto") (detectedLang ?: "en") else srcLang
                        srcLang = dstLang
                        dstLang = realSrc
                    }
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap languages")
                }
                AssistChip(
                    onClick = { pickLangFor = "dst" },
                    label = { Text(TranslationEngine.displayName(dstLang), maxLines = 1) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }

            Button(
                onClick = { runTranslation() },
                enabled = !isWorking && sourceText.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                if (isWorking) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Translating…")
                } else {
                    Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Translate Now")
                }
            }

            if (translatedText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        detectedLang?.let {
                            Text(
                                "Detected: ${TranslationEngine.displayName(it)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(translatedText, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                MediaStoreHelper.copyText(context, translatedText, "Translation")
                                feedback = "Translation copied"
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Translation")
                        }
                    }
                }
            }
        }

        feedback?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            "Note: Some banking/DRM apps (FLAG_SECURE) or custom canvases block text reading and screenshots. You can also highlight text in any app and pick 'MyKit' from Android's toolbar.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
    }
}
