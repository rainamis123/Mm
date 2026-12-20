package com.example.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ToolboxApp
import com.example.data.model.IconCatalog
import com.example.data.model.ToolId
import com.example.data.model.ToolboxPreferences
import com.example.service.CaptureBridge
import com.example.service.FloatingToolboxService
import com.example.ui.floating.ExpandedFloatingMenu
import com.example.ui.floating.MainShortcutCircle
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.EmeraldActive
import com.example.util.PermissionsHelper
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    prefs: ToolboxPreferences,
    onOpenDrawer: () -> Unit,
    onOpenTool: (ToolId) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenShortcutCustomizer: () -> Unit,
    onOpenMenuCustomizer: () -> Unit,
    onOpenLanguages: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val serviceRunning by CaptureBridge.serviceRunning.collectAsStateWithLifecycle()
    val hasOverlay = PermissionsHelper.hasOverlay(context)
    val enabledTools = remember(prefs.tools) { prefs.tools.filter { it.enabled }.sortedBy { it.order } }
    var previewExpanded by remember { mutableStateOf(true) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        Icons.Rounded.Menu,
                        contentDescription = "Open navigation menu",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("MyKit", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${enabledTools.size} of 18 tools active",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenPermissions,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        if (hasOverlay) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                        contentDescription = "Permissions",
                        tint = if (hasOverlay) EmeraldActive else AmberWarm
                    )
                }
            }
        }

        // Hero Service Control Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(18.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (serviceRunning) "Floating Shortcut Active" else "Floating Shortcut Off",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (!hasOverlay) "Grant 'Display over other apps' to float over any app."
                            else if (serviceRunning) "Drag anywhere on screen. Tap to open your wheel or vertical menu."
                            else "Toggle on to summon your persistent circular toolbox.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = serviceRunning,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (!PermissionsHelper.hasOverlay(context)) {
                                    onOpenPermissions()
                                } else {
                                    scope.launch { ToolboxApp.instance.preferences.setServiceEnabled(true) }
                                    FloatingToolboxService.start(context)
                                }
                            } else {
                                scope.launch { ToolboxApp.instance.preferences.setServiceEnabled(false) }
                                FloatingToolboxService.stop(context)
                            }
                        }
                    )
                }
            }
        }

        // Live Interactive Floating Menu Preview
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("Live Floating Preview", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${prefs.menu.layoutMode.label} • Tap button to toggle • Long-press icon for label",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { previewExpanded = !previewExpanded }) {
                            Text(if (previewExpanded) "Collapse" else "Expand")
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (previewExpanded) 276.dp else 110.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFCED2D6))
                    ) {
                        if (previewExpanded) {
                            ExpandedFloatingMenu(
                                enabledTools = enabledTools.take(8),
                                shortcut = prefs.shortcut,
                                menu = prefs.menu.copy(iconSizeDp = 42f, iconSpacingDp = 8f),
                                anchorOnRight = false,
                                isExpanded = true,
                                compactPreview = true,
                                onCollapse = { previewExpanded = false },
                                onToolTap = { onOpenTool(it) }
                            )
                        } else {
                            Box(modifier = Modifier.clickable { previewExpanded = true }) {
                                MainShortcutCircle(settings = prefs.shortcut)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenShortcutCustomizer,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Shortcut Icon") }
                        OutlinedButton(
                            onClick = onOpenMenuCustomizer,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Menu Layout") }
                    }
                }
            }
        }

        // Quick Action Strip: Night Mode & Translation Packs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (prefs.nightModeEnabled) AmberWarm.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        .clickable {
                            if (!prefs.nightModeEnabled && !hasOverlay) onOpenPermissions()
                            else scope.launch {
                                ToolboxApp.instance.preferences.saveNightMode(enabled = !prefs.nightModeEnabled)
                            }
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Icon(
                            Icons.Rounded.Bedtime,
                            null,
                            tint = if (prefs.nightModeEnabled) AmberWarm else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Night Mode", style = MaterialTheme.typography.labelLarge)
                            Text(
                                if (prefs.nightModeEnabled) "Active" else "Off",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        .clickable { onOpenLanguages() }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.Translate, null)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Languages", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "EN / বাংলা +",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Quick Launch Grid Header
        item {
            Text(
                "All 18 Tools",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 3-column circular minimalist tool launch grid
        val rows = prefs.tools.sortedBy { it.order }.chunked(3)
        rows.forEach { rowItems ->
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEach { cfg ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                                .clickable { onOpenTool(cfg.toolId) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Icon(
                                        IconCatalog.resolve(cfg.activeIconKey),
                                        contentDescription = cfg.toolId.title,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    cfg.toolId.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
