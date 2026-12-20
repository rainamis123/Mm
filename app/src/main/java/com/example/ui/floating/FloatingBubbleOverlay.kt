package com.example.ui.floating

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.rememberAsyncImagePainter
import com.example.data.model.*
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Reusable collapsed main circular floating button matching the solid obsidian sparkle pill
 * from the visual references, supporting gallery circular photos, size, color, border & shadow.
 */
@Composable
fun MainShortcutCircle(
    settings: ShortcutSettings,
    sizeOverrideDp: Float? = null,
    modifier: Modifier = Modifier
) {
    val sizeDp = (sizeOverrideDp ?: settings.sizeDp).dp
    val bgColor = Color(settings.bgColorArgb.toInt())
    val iconColor = Color(settings.iconColorArgb.toInt())
    val borderColor = Color(settings.borderColorArgb.toInt())
    val customFile = settings.customImagePath?.let { File(it) }?.takeIf { it.exists() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp)
            .graphicsLayer { alpha = settings.opacity }
            .then(
                if (settings.shadowEnabled) Modifier.shadow(10.dp, CircleShape, clip = false)
                else Modifier
            )
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (settings.borderWidthDp > 0f)
                    Modifier.border(settings.borderWidthDp.dp, borderColor, CircleShape)
                else Modifier
            )
    ) {
        if (customFile != null) {
            Image(
                painter = rememberAsyncImagePainter(model = customFile),
                contentDescription = "Custom floating shortcut icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = IconCatalog.resolve(settings.iconKey),
                contentDescription = "MyKit shortcut",
                tint = iconColor,
                modifier = Modifier.size(sizeDp * 0.48f)
            )
        }
    }
}

/**
 * Individual circular icon-only tool button matching the frosted alabaster reference pills.
 * Long-press displays an animated tooltip beside the icon without triggering the tool.
 */
@Composable
fun FloatingToolCircle(
    tool: ToolItemConfig,
    menuSettings: MenuSettings,
    tooltipOnLeft: Boolean,
    isTooltipVisible: Boolean,
    onTooltipChange: (Boolean) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconSize = menuSettings.iconSizeDp.dp
    val bg = Color(menuSettings.iconBgArgb.toInt())
    val tint = Color(menuSettings.iconTintArgb.toInt())
    val borderC = Color(menuSettings.borderColorArgb.toInt())
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else if (isTooltipVisible) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "tool_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.zIndex(if (isTooltipVisible) 10f else 1f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(iconSize.coerceAtLeast(48.dp))
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = menuSettings.transparency
                }
                .then(
                    if (menuSettings.shadowEnabled) Modifier.shadow(6.dp, CircleShape, clip = false)
                    else Modifier
                )
                .clip(CircleShape)
                .background(bg)
                .then(
                    if (menuSettings.borderWidthDp > 0f)
                        Modifier.border(menuSettings.borderWidthDp.dp, borderC, CircleShape)
                    else Modifier
                )
                .pointerInput(tool.toolId) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                            onTooltipChange(false)
                        },
                        onLongPress = {
                            onTooltipChange(true)
                        },
                        onTap = {
                            if (!isTooltipVisible) onTap()
                        }
                    )
                }
        ) {
            Icon(
                imageVector = IconCatalog.resolve(tool.activeIconKey),
                contentDescription = tool.toolId.title,
                tint = tint,
                modifier = Modifier.size((menuSettings.iconSizeDp * 0.44f).dp)
            )
        }

        // Animated Tooltip Pill shown ONLY during long-press
        AnimatedVisibility(
            visible = isTooltipVisible,
            enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.85f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.85f),
            modifier = Modifier.offset {
                val shift = with(this) { (iconSize / 2 + 72.dp).roundToPx() }
                IntOffset(if (tooltipOnLeft) -shift else shift, 0)
            }
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xEE111113),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = tool.toolId.title,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Center translucent close (×) button seen across all 3 reference screenshots.
 */
@Composable
fun FloatingClosePill(
    sizeDp: Dp = 42.dp,
    darkStyle: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (darkStyle) Color(0xB82D323E) else Color(0xCCE0E0DC)
    val fg = if (darkStyle) Color.White else Color(0xFF1A1A1D)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.coerceAtLeast(48.dp))
            .padding(3.dp)
            .shadow(4.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(bg)
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Collapse toolbox",
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Hybrid expanded floating menu supporting:
 * - Mode A: Circular / Radial Wheel (full ring or edge-aware half-arc like Xiaomi Quick Ball)
 *   with smooth touch rotation through all enabled tools.
 * - Mode B: Vertical Scrollable Stack (reference #1) with central close (×) & sparkle button,
 *   auto-clamped to screen boundaries.
 */
@Composable
fun ExpandedFloatingMenu(
    enabledTools: List<ToolItemConfig>,
    shortcut: ShortcutSettings,
    menu: MenuSettings,
    anchorOnRight: Boolean,
    isExpanded: Boolean,
    compactPreview: Boolean = false,
    onCollapse: () -> Unit,
    onToolTap: (ToolId) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedLayout = remember(menu.layoutMode, enabledTools.size, anchorOnRight, compactPreview) {
        when (menu.layoutMode) {
            MenuLayoutMode.CIRCULAR -> MenuLayoutMode.CIRCULAR
            MenuLayoutMode.VERTICAL -> MenuLayoutMode.VERTICAL
            MenuLayoutMode.AUTO -> {
                if (enabledTools.size <= 8 || compactPreview) MenuLayoutMode.CIRCULAR
                else MenuLayoutMode.VERTICAL
            }
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = when (menu.animationStyle) {
            AnimationStyle.SPRING_BOUNCE -> spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            AnimationStyle.SMOOTH_EASE -> tween(menu.animationSpeedMs)
            AnimationStyle.SNAPPY -> tween((menu.animationSpeedMs * 0.65f).roundToInt().coerceAtLeast(100))
        },
        label = "menu_expand_progress"
    )

    var tooltipTool by remember { mutableStateOf<ToolId?>(null) }

    val menuBgColor = Color(menu.menuBgArgb.toInt())
    val hasMenuBg = menuBgColor.alpha > 0.02f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.then(
            if (hasMenuBg) Modifier
                .clip(RoundedCornerShape(32.dp))
                .background(menuBgColor.copy(alpha = (menuBgColor.alpha * progress).coerceIn(0f, 1f)))
                .padding(8.dp)
            else Modifier
        )
    ) {
        if (resolvedLayout == MenuLayoutMode.CIRCULAR) {
            RadialWheelMenu(
                tools = enabledTools,
                shortcut = shortcut,
                menu = menu,
                progress = progress,
                anchorOnRight = anchorOnRight,
                halfArcMode = anchorOnRight && menu.expansionDirection == ExpansionDirection.INWARD,
                tooltipTool = tooltipTool,
                onTooltipChange = { tooltipTool = it },
                onCollapse = onCollapse,
                onToolTap = onToolTap
            )
        } else {
            VerticalScrollableMenu(
                tools = enabledTools,
                shortcut = shortcut,
                menu = menu,
                progress = progress,
                tooltipOnLeft = anchorOnRight,
                tooltipTool = tooltipTool,
                onTooltipChange = { tooltipTool = it },
                onCollapse = onCollapse,
                onToolTap = onToolTap
            )
        }
    }
}

@Composable
private fun RadialWheelMenu(
    tools: List<ToolItemConfig>,
    shortcut: ShortcutSettings,
    menu: MenuSettings,
    progress: Float,
    anchorOnRight: Boolean,
    halfArcMode: Boolean,
    tooltipTool: ToolId?,
    onTooltipChange: (ToolId?) -> Unit,
    onCollapse: () -> Unit,
    onToolTap: (ToolId) -> Unit
) {
    val density = LocalDensity.current
    val visibleCount = if (halfArcMode) minOf(tools.size, 6) else minOf(tools.size, 8)
    val radiusDp = (menu.iconSizeDp + menu.iconSpacingDp) * (if (halfArcMode) 1.55f else 1.48f)
    val radiusPx = with(density) { radiusDp.dp.toPx() }
    val boxSizeDp = ((radiusDp + menu.iconSizeDp) * 2.1f).dp

    var wheelAngleOffset by remember { mutableFloatStateOf(0f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(boxSizeDp)
            .pointerInput(tools.size) {
                detectDragGestures { change, drag ->
                    change.consume()
                    val delta = (drag.y * (if (anchorOnRight) -0.45f else 0.45f) + drag.x * 0.2f)
                    wheelAngleOffset += delta
                }
            }
    ) {
        // Tool icons around the center close button
        val displayTools = if (tools.isEmpty()) emptyList() else tools
        val stepDeg = if (halfArcMode) {
            168f / (visibleCount - 1).coerceAtLeast(1)
        } else {
            360f / visibleCount.coerceAtLeast(1)
        }

        // Determine which subset sits nearest the visible arc when > visibleCount
        val slotCount = if (halfArcMode) visibleCount else displayTools.size.coerceAtMost(8)
        val rotationSteps = (wheelAngleOffset / (360f / slotCount.coerceAtLeast(1))).roundToInt()

        for (slot in 0 until slotCount) {
            val toolIdx = if (displayTools.isEmpty()) 0 else {
                ((slot - rotationSteps) % displayTools.size + displayTools.size) % displayTools.size
            }
            val tool = displayTools.getOrNull(toolIdx) ?: continue
            val angleDeg = if (halfArcMode) {
                // Arc facing inward toward screen center
                val startDeg = if (anchorOnRight) 96f else -84f
                startDeg + slot * stepDeg + (wheelAngleOffset % stepDeg) * 0.15f
            } else {
                -90f + slot * (360f / slotCount) + wheelAngleOffset
            }
            val rad = angleDeg * (PI / 180.0)
            val tx = (cos(rad) * radiusPx * progress).roundToInt()
            val ty = (sin(rad) * radiusPx * progress).roundToInt()

            FloatingToolCircle(
                tool = tool,
                menuSettings = menu,
                tooltipOnLeft = cos(rad) >= 0,
                isTooltipVisible = tooltipTool == tool.toolId,
                onTooltipChange = { show -> onTooltipChange(if (show) tool.toolId else null) },
                onTap = { onToolTap(tool.toolId) },
                modifier = Modifier
                    .offset { IntOffset(tx, ty) }
                    .graphicsLayer {
                        alpha = progress.coerceIn(0f, 1f)
                        scaleX = 0.45f + 0.55f * progress
                        scaleY = 0.45f + 0.55f * progress
                    }
            )
        }

        // Center translucent Close (×) button (Reference #2 & #3)
        FloatingClosePill(
            sizeDp = 42.dp,
            darkStyle = halfArcMode,
            onClick = onCollapse,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = 0.6f + 0.4f * progress
                    scaleY = 0.6f + 0.4f * progress
                }
        )

        // Small page indicator pill when > 8 tools in circular wheel
        if (displayTools.size > slotCount) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC111113),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .alpha(progress)
            ) {
                Text(
                    text = "Drag to rotate • ${displayTools.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun VerticalScrollableMenu(
    tools: List<ToolItemConfig>,
    shortcut: ShortcutSettings,
    menu: MenuSettings,
    progress: Float,
    tooltipOnLeft: Boolean,
    tooltipTool: ToolId?,
    onTooltipChange: (ToolId?) -> Unit,
    onCollapse: () -> Unit,
    onToolTap: (ToolId) -> Unit
) {
    val orderedTools = remember(tools, menu.scrollDirection) {
        if (menu.scrollDirection == ScrollDirection.REVERSE) tools.reversed() else tools
    }
    val topHalf = orderedTools.take(orderedTools.size / 2)
    val bottomHalf = orderedTools.drop(orderedTools.size / 2)
    val itemSpanDp = menu.iconSizeDp + menu.iconSpacingDp
    val halfMaxHeight = (itemSpanDp * (menu.maxVisibleIcons / 2f).coerceAtLeast(2f)).dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(menu.iconSpacingDp.dp),
        modifier = Modifier
            .widthIn(min = (menu.iconSizeDp + 16f).dp)
            .graphicsLayer {
                alpha = progress.coerceIn(0f, 1f)
                scaleX = 0.72f + 0.28f * progress
                scaleY = 0.72f + 0.28f * progress
            }
    ) {
        if (topHalf.isNotEmpty()) {
            val topState = rememberLazyListState()
            LazyColumn(
                state = topState,
                verticalArrangement = Arrangement.spacedBy(menu.iconSpacingDp.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.heightIn(max = halfMaxHeight)
            ) {
                itemsIndexed(topHalf, key = { _, t -> t.toolId.name }) { _, tool ->
                    FloatingToolCircle(
                        tool = tool,
                        menuSettings = menu,
                        tooltipOnLeft = tooltipOnLeft,
                        isTooltipVisible = tooltipTool == tool.toolId,
                        onTooltipChange = { show -> onTooltipChange(if (show) tool.toolId else null) },
                        onTap = { onToolTap(tool.toolId) }
                    )
                }
            }
        }

        // Translucent Close (×) button centered right above the obsidian sparkle pill (exact Reference #1!)
        FloatingClosePill(sizeDp = 40.dp, onClick = onCollapse)

        Box(
            modifier = Modifier.pointerInput(Unit) { detectTapGestures(onTap = { onCollapse() }) }
        ) {
            MainShortcutCircle(settings = shortcut, sizeOverrideDp = menu.iconSizeDp.coerceAtLeast(48f))
        }

        if (bottomHalf.isNotEmpty()) {
            val bottomState = rememberLazyListState()
            LazyColumn(
                state = bottomState,
                verticalArrangement = Arrangement.spacedBy(menu.iconSpacingDp.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.heightIn(max = halfMaxHeight)
            ) {
                itemsIndexed(bottomHalf, key = { _, t -> t.toolId.name }) { _, tool ->
                    FloatingToolCircle(
                        tool = tool,
                        menuSettings = menu,
                        tooltipOnLeft = tooltipOnLeft,
                        isTooltipVisible = tooltipTool == tool.toolId,
                        onTooltipChange = { show -> onTooltipChange(if (show) tool.toolId else null) },
                        onTap = { onToolTap(tool.toolId) }
                    )
                }
            }
        }
    }
}
