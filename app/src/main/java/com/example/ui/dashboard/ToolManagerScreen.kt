package com.example.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ToolboxApp
import com.example.data.model.IconCatalog
import com.example.data.model.ToolId
import com.example.data.model.ToolboxPreferences
import com.example.ui.theme.AmberWarm
import kotlinx.coroutines.launch

@Composable
fun ToolManagerScreen(
    prefs: ToolboxPreferences,
    onOpenToolSettings: (ToolId) -> Unit,
    onOpenTool: (ToolId) -> Unit
) {
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }
    val ordered = remember(prefs.tools) { prefs.tools.sortedBy { it.order } }
    var iconPickerFor by remember { mutableStateOf<ToolId?>(null) }

    // Custom Icon Picker Dialog
    iconPickerFor?.let { toolId ->
        val keys = IconCatalog.toolIcons.keys.toList()
        AlertDialog(
            onDismissRequest = { iconPickerFor = null },
            title = { Text("Icon for ${toolId.title}") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(keys, key = { it }) { key ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    val updated = ordered.map {
                                        if (it.toolId == toolId) it.copy(customIconKey = key) else it
                                    }
                                    scope.launch { repo.saveTools(updated) }
                                    iconPickerFor = null
                                }
                        ) {
                            Icon(IconCatalog.resolve(key), contentDescription = key)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = ordered.map {
                        if (it.toolId == toolId) it.copy(customIconKey = null) else it
                    }
                    scope.launch { repo.saveTools(updated) }
                    iconPickerFor = null
                }) { Text("Restore Default") }
            },
            dismissButton = {
                TextButton(onClick = { iconPickerFor = null }) { Text("Close") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Manage Tools", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Reorder, hide, favorite, swap icons, or customize each tool. Disabled tools immediately disappear from the floating menu.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }

        itemsIndexed(ordered, key = { _, t -> t.toolId.name }) { idx, cfg ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { iconPickerFor = cfg.toolId }
                        ) {
                            Icon(IconCatalog.resolve(cfg.activeIconKey), contentDescription = "Change icon")
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenTool(cfg.toolId) }
                        ) {
                            Text(cfg.toolId.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                cfg.toolId.shortDescription,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Switch(
                            checked = cfg.enabled,
                            onCheckedChange = { checked ->
                                val updated = ordered.map {
                                    if (it.toolId == cfg.toolId) it.copy(enabled = checked) else it
                                }
                                scope.launch { repo.saveTools(updated) }
                            }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Row {
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val mutable = ordered.toMutableList()
                                    val temp = mutable[idx - 1]
                                    mutable[idx - 1] = mutable[idx]
                                    mutable[idx] = temp
                                    val reindexed = mutable.mapIndexed { i, t -> t.copy(order = i) }
                                    scope.launch { repo.saveTools(reindexed) }
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                enabled = idx < ordered.lastIndex,
                                onClick = {
                                    val mutable = ordered.toMutableList()
                                    val temp = mutable[idx + 1]
                                    mutable[idx + 1] = mutable[idx]
                                    mutable[idx] = temp
                                    val reindexed = mutable.mapIndexed { i, t -> t.copy(order = i) }
                                    scope.launch { repo.saveTools(reindexed) }
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                val updated = ordered.map {
                                    if (it.toolId == cfg.toolId) it.copy(isFavorite = !it.isFavorite) else it
                                }
                                scope.launch { repo.saveTools(updated) }
                            }) {
                                Icon(
                                    if (cfg.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (cfg.isFavorite) AmberWarm else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Row {
                            TextButton(onClick = { iconPickerFor = cfg.toolId }) { Text("Icon") }
                            TextButton(onClick = { onOpenToolSettings(cfg.toolId) }) { Text("Settings") }
                        }
                    }
                }
            }
        }
    }
}
