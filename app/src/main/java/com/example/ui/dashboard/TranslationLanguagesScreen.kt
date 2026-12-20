package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ToolboxApp
import com.example.data.model.ToolboxPreferences
import com.example.data.prefs.TranslationEngine
import com.example.ui.theme.EmeraldActive
import kotlinx.coroutines.launch

@Composable
fun TranslationLanguagesScreen(
    prefs: ToolboxPreferences,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }

    var search by remember { mutableStateOf("") }
    var downloaded by remember { mutableStateOf<Set<String>>(emptySet()) }
    var busyLang by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        downloaded = TranslationEngine.getDownloadedModels()
    }

    val filtered = remember(search) {
        TranslationEngine.supportedLanguages.filter {
            search.isBlank() ||
                it.name.contains(search, ignoreCase = true) ||
                it.nativeName.contains(search, ignoreCase = true) ||
                it.code.contains(search, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Languages & Packs", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Default Pair + Swap card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                    Text("Default Translation Pair", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Source", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(TranslationEngine.displayName(prefs.translateSourceLang), style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(onClick = {
                            val newSrc = prefs.translateTargetLang
                            val newDst = if (prefs.translateSourceLang == "auto") "en" else prefs.translateSourceLang
                            scope.launch {
                                repo.saveToolPrefs {
                                    transSource(newSrc)
                                    transTarget(newDst)
                                    transAutoDetect(false)
                                }
                            }
                        }) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap languages")
                        }
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                            Text("Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(TranslationEngine.displayName(prefs.translateTargetLang), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    OutlinedButton(
                        onClick = { scope.launch { ToolboxApp.instance.database.translationHistoryDao().clearAll(); statusMsg = "Translation history cleared." } },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Clear Translation History") }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                placeholder = { Text("Search Bangla, English, Arabic, Hindi…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            statusMsg?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }

        items(filtered, key = { it.code }) { lang ->
            val isInstalled = downloaded.contains(lang.code)
            val isBusy = busyLang == lang.code
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lang.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${lang.nativeName} • ${if (isInstalled) "Offline ready" else "~30 MB pack"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isInstalled) EmeraldActive else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        scope.launch {
                            repo.saveToolPrefs { transTarget(lang.code) }
                            statusMsg = "Default target set to ${lang.name}"
                        }
                    }) {
                        Text(if (prefs.translateTargetLang == lang.code) "Target ✓" else "Set Target")
                    }
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp).padding(2.dp), strokeWidth = 2.dp)
                    } else if (isInstalled) {
                        IconButton(onClick = {
                            busyLang = lang.code
                            scope.launch {
                                TranslationEngine.deleteModel(lang.code)
                                downloaded = TranslationEngine.getDownloadedModels()
                                statusMsg = "Removed ${lang.name} offline pack"
                                busyLang = null
                            }
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove pack")
                        }
                    } else {
                        IconButton(onClick = {
                            busyLang = lang.code
                            statusMsg = "Downloading ${lang.name} offline model…"
                            scope.launch {
                                TranslationEngine.downloadModel(lang.code)
                                    .onSuccess {
                                        downloaded = TranslationEngine.getDownloadedModels()
                                        statusMsg = "${lang.name} ready offline"
                                    }
                                    .onFailure { err -> statusMsg = "Download failed: ${err.message}" }
                                busyLang = null
                            }
                        }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Download offline pack")
                        }
                    }
                }
            }
        }
    }
}
