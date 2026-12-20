package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ToolboxApp
import com.example.data.model.*
import com.example.ui.floating.ExpandedFloatingMenu
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MenuCustomizerScreen(
    prefs: ToolboxPreferences,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    val repo = remember { ToolboxApp.instance.preferences }
    val m = prefs.menu
    val enabledTools = remember(prefs.tools) { prefs.tools.filter { it.enabled }.sortedBy { it.order } }
    var previewExpanded by remember { mutableStateOf(true) }

    val iconBgs = listOf(0xF0EDEDEA, 0xF0FFFFFF, 0xE61C1C20, 0xD92D3648, 0xEEFEEBC8)
    val iconTints = listOf(0xFF111113L, 0xFFFFFFFFL, 0xFFE08B1AL, 0xFF3B6FD4L)
    val menuBgs = listOf(0x00000000L, 0x33000000L, 0x55FFFFFFL, 0x99111113L)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
                Text("Menu Layout & Style", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Live Interactive Preview
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFCED2D6))
            ) {
                ExpandedFloatingMenu(
                    enabledTools = enabledTools.take(8),
                    shortcut = prefs.shortcut,
                    menu = m.copy(iconSizeDp = m.iconSizeDp.coerceAtMost(48f)),
                    anchorOnRight = true,
                    isExpanded = previewExpanded,
                    compactPreview = true,
                    onCollapse = { previewExpanded = !previewExpanded },
                    onToolTap = {}
                )
                TextButton(
                    onClick = { previewExpanded = !previewExpanded },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                ) {
                    Text(if (previewExpanded) "Replay Close" else "Replay Open")
                }
            }
        }

        // Layout Mode selector
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Hybrid Layout Mode", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MenuLayoutMode.entries.forEach { mode ->
                            FilterChip(
                                selected = m.layoutMode == mode,
                                onClick = { scope.launch { repo.updateMenu({ it.copy(layoutMode = mode) }, m) } },
                                label = { Text(mode.label.substringBefore(" "), maxLines = 1) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Expansion Direction", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(ExpansionDirection.AUTO, ExpansionDirection.INWARD, ExpansionDirection.UP, ExpansionDirection.DOWN).forEach { dir ->
                            FilterChip(
                                selected = m.expansionDirection == dir,
                                onClick = { scope.launch { repo.updateMenu({ it.copy(expansionDirection = dir) }, m) } },
                                label = { Text(dir.label.substringBefore(" "), maxLines = 1) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Animation Style", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        AnimationStyle.entries.forEach { style ->
                            FilterChip(
                                selected = m.animationStyle == style,
                                onClick = { scope.launch { repo.updateMenu({ it.copy(animationStyle = style) }, m) } },
                                label = { Text(style.label.substringBefore(" "), maxLines = 1) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("Scroll Direction (Vertical)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ScrollDirection.entries.forEach { sd ->
                            FilterChip(
                                selected = m.scrollDirection == sd,
                                onClick = { scope.launch { repo.updateMenu({ it.copy(scrollDirection = sd) }, m) } },
                                label = { Text(sd.label) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dimensions & Colors Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                    LabeledSlider("Icon Size", "${m.iconSizeDp.roundToInt()} dp", m.iconSizeDp, 40f..60f) { v ->
                        scope.launch { repo.updateMenu({ it.copy(iconSizeDp = v) }, m) }
                    }
                    LabeledSlider("Icon Spacing", "${m.iconSpacingDp.roundToInt()} dp", m.iconSpacingDp, 4f..20f) { v ->
                        scope.launch { repo.updateMenu({ it.copy(iconSpacingDp = v) }, m) }
                    }
                    LabeledSlider("Animation Speed", "${m.animationSpeedMs} ms", m.animationSpeedMs.toFloat(), 140f..550f) { v ->
                        scope.launch { repo.updateMenu({ it.copy(animationSpeedMs = v.roundToInt()) }, m) }
                    }
                    LabeledSlider("Max Visible Icons (Vertical)", "${m.maxVisibleIcons}", m.maxVisibleIcons.toFloat(), 4f..12f) { v ->
                        scope.launch { repo.updateMenu({ it.copy(maxVisibleIcons = v.roundToInt()) }, m) }
                    }
                    LabeledSlider("Transparency", "${(m.transparency * 100).roundToInt()}%", m.transparency, 0.5f..1.0f) { v ->
                        scope.launch { repo.updateMenu({ it.copy(transparency = v) }, m) }
                    }
                    LabeledSlider("Border Width", "${String.format("%.1f", m.borderWidthDp)} dp", m.borderWidthDp, 0f..3f) { v ->
                        scope.launch { repo.updateMenu({ it.copy(borderWidthDp = v) }, m) }
                    }

                    Text("Icon Background", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        iconBgs.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        if (m.iconBgArgb == argb) 2.5.dp else 1.dp,
                                        if (m.iconBgArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        CircleShape
                                    )
                                    .clickable { scope.launch { repo.updateMenu({ it.copy(iconBgArgb = argb) }, m) } }
                            )
                        }
                    }

                    Text("Icon Tint", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        iconTints.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb.toInt()))
                                    .border(
                                        if (m.iconTintArgb == argb) 2.5.dp else 1.dp,
                                        if (m.iconTintArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        CircleShape
                                    )
                                    .clickable { scope.launch { repo.updateMenu({ it.copy(iconTintArgb = argb) }, m) } }
                            )
                        }
                    }

                    Text("Menu Backdrop", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        menuBgs.forEach { argb ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (argb == 0x00000000L) Color.Transparent else Color(argb.toInt()))
                                    .border(
                                        if (m.menuBgArgb == argb) 2.5.dp else 1.dp,
                                        if (m.menuBgArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        CircleShape
                                    )
                                    .clickable { scope.launch { repo.updateMenu({ it.copy(menuBgArgb = argb) }, m) } }
                            ) {
                                if (argb == 0x00000000L) Text("∅", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    ToggleRow("Icon Drop Shadows", m.shadowEnabled) { v ->
                        scope.launch { repo.updateMenu({ it.copy(shadowEnabled = v) }, m) }
                    }
                }
            }
        }
    }
}
