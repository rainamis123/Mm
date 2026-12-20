package com.example.ui.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ToolboxApp
import com.example.data.db.PasteboxItem
import com.example.data.model.ToolboxPreferences
import com.example.util.MediaStoreHelper
import kotlinx.coroutines.launch

@Composable
fun PasteboxTool(prefs: ToolboxPreferences) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { ToolboxApp.instance.database.pasteboxDao() }
    val allItems by dao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())

    var search by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var toast by remember { mutableStateOf<String?>(null) }

    val categories = listOf("All", "General", "Work", "Links", "Notes")

    fun grabClipboard() {
        val clip = MediaStoreHelper.readClipboardText(context)
        if (!clip.isNullOrBlank()) {
            scope.launch {
                if (dao.countExact(clip) == 0) {
                    dao.insert(PasteboxItem(content = clip, category = prefs.pasteboxDefaultCategory))
                    toast = "Saved clipboard clip"
                } else {
                    toast = "Clip already in Pastebox"
                }
            }
        } else {
            toast = "Clipboard is empty or restricted until focused."
        }
    }

    LaunchedEffect(prefs.pasteboxAutoGrabOnOpen) {
        if (prefs.pasteboxAutoGrabOnOpen) {
            grabClipboard()
        }
    }

    val filtered = remember(allItems, search, selectedCategory) {
        allItems.filter { item ->
            val catOk = selectedCategory == "All" || item.category == selectedCategory
            val qOk = search.isBlank() || item.content.contains(search, ignoreCase = true)
            catOk && qOk
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Manual Add / Grab row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Add clip…") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        val txt = draft.trim()
                        draft = ""
                        scope.launch {
                            dao.insert(PasteboxItem(content = txt, category = prefs.pasteboxDefaultCategory))
                            toast = "Saved clip"
                        }
                    } else grabClipboard()
                }
            ) {
                Icon(
                    if (draft.isNotBlank()) Icons.Rounded.Add else Icons.Rounded.ContentPasteGo,
                    contentDescription = if (draft.isNotBlank()) "Save clip" else "Grab clipboard"
                )
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search clips…") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, maxLines = 1) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().height(120.dp)
            ) {
                Text(
                    "No saved clips yet. Tap Grab Clipboard or Share text from any app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.content, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                                Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                scope.launch { dao.update(item.copy(pinned = !item.pinned)) }
                            }) {
                                Icon(
                                    if (item.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (item.pinned) "Unpin" else "Pin",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = {
                                MediaStoreHelper.copyText(context, item.content, "Pastebox")
                                toast = "Copied!"
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy clip", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { scope.launch { dao.delete(item) } }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete clip", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        toast?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            "Android 10+ blocks silent background clipboard capture. Clips are captured on tap, manual paste, Share, or text-selection toolbar.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
    }
}
