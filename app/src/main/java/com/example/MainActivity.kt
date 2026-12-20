package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.db.PasteboxItem
import com.example.data.model.ToolId
import com.example.data.model.ToolboxPreferences
import com.example.service.FloatingToolboxService
import com.example.service.OverlayActionActivity
import com.example.ui.dashboard.*
import com.example.ui.floating.FloatingToolPopupShell
import com.example.ui.theme.FloatingToolboxTheme
import com.example.ui.tools.*
import com.example.util.ApkShareHelper
import com.example.util.PermissionsHelper
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    CUSTOMIZE("Customize", Icons.Rounded.AutoAwesome),
    TOOLS("Tools", Icons.Rounded.Widgets),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

private sealed class SubScreen {
    data object None : SubScreen()
    data object ShortcutCustomizer : SubScreen()
    data object MenuCustomizer : SubScreen()
    data object Permissions : SubScreen()
    data object Languages : SubScreen()
    data object AboutApp : SubScreen()
    data object AboutDeveloper : SubScreen()
    data object PrivacyPolicy : SubScreen()
    data class ToolSettings(val toolId: ToolId) : SubScreen()
}

class MainActivity : ComponentActivity() {

    private var incomingSharedText by mutableStateOf<String?>(null)
    private var openTranslateImmediately by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val prefs by ToolboxApp.instance.preferences.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = ToolboxPreferences()
            )
            var currentTab by remember { mutableStateOf(MainTab.HOME) }
            var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
            var customizeMode by remember { mutableIntStateOf(0) } // 0 = shortcut, 1 = menu
            var inAppPopupTool by remember { mutableStateOf<ToolId?>(null) }

            // Handle ACTION_PROCESS_TEXT opening directly into Translate/Copy popup
            LaunchedEffect(openTranslateImmediately, incomingSharedText) {
                if (openTranslateImmediately && !incomingSharedText.isNullOrBlank()) {
                    inAppPopupTool = ToolId.TEXT_TRANSLATE
                    openTranslateImmediately = false
                }
            }

            fun openTool(toolId: ToolId) {
                when (toolId) {
                    ToolId.FULL_SCREENSHOT -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_CAPTURE_FULL)
                    ToolId.SELECTION_SCREENSHOT -> {
                        if (PermissionsHelper.hasOverlay(this)) {
                            FloatingToolboxService.startSelectionScreenshot(this)
                        } else {
                            OverlayActionActivity.launch(this, OverlayActionActivity.MODE_CAPTURE_SELECT)
                        }
                    }
                    ToolId.QR_SCANNER -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_QR)
                    ToolId.MUSIC_SEARCH -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_MUSIC)
                    ToolId.SPEED_METER -> OverlayActionActivity.launch(this, OverlayActionActivity.MODE_SPEED)
                    ToolId.TORCH -> {
                        TorchController.toggle(this, prefs.torchBrightness)
                            .onFailure { Toast.makeText(this, it.message ?: "Flashlight unavailable", Toast.LENGTH_SHORT).show() }
                        inAppPopupTool = ToolId.TORCH
                    }
                    else -> inAppPopupTool = toolId
                }
            }

            FloatingToolboxTheme(themeMode = prefs.themeMode) {
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val drawerScope = rememberCoroutineScope()

                BackHandler(enabled = drawerState.isOpen) {
                    drawerScope.launch { drawerState.close() }
                }

                fun closeDrawerAnd(action: () -> Unit) {
                    drawerScope.launch {
                        drawerState.close()
                        action()
                    }
                }

                fun shareMyKitApk() {
                    drawerScope.launch {
                        ApkShareHelper.shareInstalledApk(this@MainActivity)
                    }
                }

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = subScreen is SubScreen.None && inAppPopupTool == null,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            drawerContentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .testTag("mykit_navigation_drawer")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 16.dp)
                            ) {
                                // Drawer Header with official uploaded MyKit logo
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                            .padding(4.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.mykit_logo),
                                            contentDescription = "MyKit logo",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "MyKit",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Floating Utility Toolbox",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                )

                                // 1. Home
                                NavigationDrawerItem(
                                    label = { Text("Home") },
                                    icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                                    selected = subScreen is SubScreen.None && currentTab == MainTab.HOME,
                                    onClick = {
                                        closeDrawerAnd {
                                            subScreen = SubScreen.None
                                            currentTab = MainTab.HOME
                                        }
                                    },
                                    modifier = Modifier.testTag("drawer_home")
                                )
                                // 2. All Tools
                                NavigationDrawerItem(
                                    label = { Text("All Tools") },
                                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                                    selected = subScreen is SubScreen.None && currentTab == MainTab.TOOLS,
                                    onClick = {
                                        closeDrawerAnd {
                                            subScreen = SubScreen.None
                                            currentTab = MainTab.TOOLS
                                        }
                                    },
                                    modifier = Modifier.testTag("drawer_all_tools")
                                )
                                // 3. Customize Tools
                                NavigationDrawerItem(
                                    label = { Text("Customize Tools") },
                                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                                    selected = subScreen is SubScreen.None && currentTab == MainTab.CUSTOMIZE && customizeMode == 1,
                                    onClick = {
                                        closeDrawerAnd {
                                            subScreen = SubScreen.None
                                            currentTab = MainTab.CUSTOMIZE
                                            customizeMode = 1
                                        }
                                    },
                                    modifier = Modifier.testTag("drawer_customize_tools")
                                )
                                // 4. Floating Shortcut Settings
                                NavigationDrawerItem(
                                    label = { Text("Floating Shortcut Settings") },
                                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                    selected = subScreen is SubScreen.ShortcutCustomizer,
                                    onClick = {
                                        closeDrawerAnd { subScreen = SubScreen.ShortcutCustomizer }
                                    },
                                    modifier = Modifier.testTag("drawer_shortcut_settings")
                                )
                                // 5. Appearance Settings
                                NavigationDrawerItem(
                                    label = { Text("Appearance Settings") },
                                    icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                    selected = subScreen is SubScreen.None && currentTab == MainTab.SETTINGS,
                                    onClick = {
                                        closeDrawerAnd {
                                            subScreen = SubScreen.None
                                            currentTab = MainTab.SETTINGS
                                        }
                                    },
                                    modifier = Modifier.testTag("drawer_appearance_settings")
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                )

                                // 6. About App
                                NavigationDrawerItem(
                                    label = { Text("About App") },
                                    icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                    selected = subScreen is SubScreen.AboutApp,
                                    onClick = { closeDrawerAnd { subScreen = SubScreen.AboutApp } },
                                    modifier = Modifier.testTag("drawer_about_app")
                                )
                                // 7. About Developer
                                NavigationDrawerItem(
                                    label = { Text("About Developer") },
                                    icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    selected = subScreen is SubScreen.AboutDeveloper,
                                    onClick = { closeDrawerAnd { subScreen = SubScreen.AboutDeveloper } },
                                    modifier = Modifier.testTag("drawer_about_developer")
                                )
                                // 8. Privacy Policy
                                NavigationDrawerItem(
                                    label = { Text("Privacy Policy") },
                                    icon = { Icon(Icons.Rounded.Policy, contentDescription = null) },
                                    selected = subScreen is SubScreen.PrivacyPolicy,
                                    onClick = { closeDrawerAnd { subScreen = SubScreen.PrivacyPolicy } },
                                    modifier = Modifier.testTag("drawer_privacy_policy")
                                )
                                // 9. Share App
                                NavigationDrawerItem(
                                    label = { Text("Share App") },
                                    icon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    selected = false,
                                    onClick = { closeDrawerAnd { shareMyKitApk() } },
                                    modifier = Modifier.testTag("drawer_share_app")
                                )
                            }
                        }
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            containerColor = MaterialTheme.colorScheme.background,
                            bottomBar = {
                                if (subScreen is SubScreen.None) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 0.dp
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            NavigationBarItem(
                                                selected = currentTab == tab,
                                                onClick = { currentTab = tab },
                                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                                label = { Text(tab.label) }
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                Crossfade(targetState = subScreen, label = "sub_screen") { sub ->
                                    when (sub) {
                                        SubScreen.ShortcutCustomizer -> ShortcutCustomizerScreen(
                                            prefs = prefs,
                                            onBack = { subScreen = SubScreen.None }
                                        )
                                        SubScreen.MenuCustomizer -> MenuCustomizerScreen(
                                            prefs = prefs,
                                            onBack = { subScreen = SubScreen.None }
                                        )
                                        SubScreen.Permissions -> PermissionsScreen(
                                            onBack = { subScreen = SubScreen.None }
                                        )
                                        SubScreen.Languages -> TranslationLanguagesScreen(
                                            prefs = prefs,
                                            onBack = { subScreen = SubScreen.None }
                                        )
                                        SubScreen.AboutApp -> AboutAppScreen(
                                            onBack = { subScreen = SubScreen.None },
                                            onShareApp = { shareMyKitApk() }
                                        )
                                        SubScreen.AboutDeveloper -> AboutDeveloperScreen(
                                            onBack = { subScreen = SubScreen.None }
                                        )
                                        SubScreen.PrivacyPolicy -> PrivacyPolicyScreen(
                                            onBack = { subScreen = SubScreen.None }
                                        )
                                        is SubScreen.ToolSettings -> ToolSettingsScreen(
                                            toolId = sub.toolId,
                                            prefs = prefs,
                                            onBack = { subScreen = SubScreen.None },
                                            onOpenLanguages = { subScreen = SubScreen.Languages }
                                        )
                                        SubScreen.None -> {
                                            when (currentTab) {
                                                MainTab.HOME -> DashboardScreen(
                                                    prefs = prefs,
                                                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                                                    onOpenTool = ::openTool,
                                                    onOpenPermissions = { subScreen = SubScreen.Permissions },
                                                    onOpenShortcutCustomizer = { subScreen = SubScreen.ShortcutCustomizer },
                                                    onOpenMenuCustomizer = { subScreen = SubScreen.MenuCustomizer },
                                                    onOpenLanguages = { subScreen = SubScreen.Languages }
                                                )
                                                MainTab.CUSTOMIZE -> Column(modifier = Modifier.fillMaxSize()) {
                                                    TabRow(selectedTabIndex = customizeMode) {
                                                        Tab(
                                                            selected = customizeMode == 0,
                                                            onClick = { customizeMode = 0 },
                                                            text = { Text("Shortcut Icon") }
                                                        )
                                                        Tab(
                                                            selected = customizeMode == 1,
                                                            onClick = { customizeMode = 1 },
                                                            text = { Text("Menu Layout") }
                                                        )
                                                    }
                                                    if (customizeMode == 0) ShortcutCustomizerScreen(prefs = prefs)
                                                    else MenuCustomizerScreen(prefs = prefs)
                                                }
                                                MainTab.TOOLS -> ToolManagerScreen(
                                                    prefs = prefs,
                                                    onOpenToolSettings = { subScreen = SubScreen.ToolSettings(it) },
                                                    onOpenTool = ::openTool
                                                )
                                                MainTab.SETTINGS -> SettingsHomeScreen(
                                                    prefs = prefs,
                                                    onOpenPermissions = { subScreen = SubScreen.Permissions },
                                                    onOpenLanguages = { subScreen = SubScreen.Languages },
                                                    onOpenShortcutCustomizer = { subScreen = SubScreen.ShortcutCustomizer },
                                                    onOpenMenuCustomizer = { subScreen = SubScreen.MenuCustomizer },
                                                    onOpenAboutApp = { subScreen = SubScreen.AboutApp },
                                                    onOpenAboutDeveloper = { subScreen = SubScreen.AboutDeveloper },
                                                    onOpenPrivacyPolicy = { subScreen = SubScreen.PrivacyPolicy },
                                                    onShareApp = { shareMyKitApk() }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                    // In-app floating popup preview/runner for launching any tool directly
                    inAppPopupTool?.let { tool ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .clickable { inAppPopupTool = null }
                                .padding(16.dp)
                        ) {
                            Box(modifier = Modifier.clickable(enabled = false) {}) {
                                FloatingToolPopupShell(
                                    toolId = tool,
                                    onClose = {
                                        inAppPopupTool = null
                                        incomingSharedText = null
                                    }
                                ) {
                                    when (tool) {
                                        ToolId.CALCULATOR -> CalculatorTool(prefs)
                                        ToolId.TEXT_SELECT_COPY -> TextSelectionTranslateTool(
                                            prefs = prefs,
                                            initialText = incomingSharedText.orEmpty(),
                                            startInTranslateMode = false,
                                            onRequestScreenOcr = {
                                                inAppPopupTool = null
                                                OverlayActionActivity.launch(this@MainActivity, OverlayActionActivity.MODE_CAPTURE_OCR)
                                            }
                                        )
                                        ToolId.TEXT_TRANSLATE -> TextSelectionTranslateTool(
                                            prefs = prefs,
                                            initialText = incomingSharedText.orEmpty(),
                                            startInTranslateMode = true,
                                            onRequestScreenOcr = {
                                                inAppPopupTool = null
                                                OverlayActionActivity.launch(this@MainActivity, OverlayActionActivity.MODE_CAPTURE_TRANSLATE)
                                            }
                                        )
                                        ToolId.TORCH -> TorchTool(prefs)
                                        ToolId.TIMER -> TimerTool(prefs)
                                        ToolId.SCREEN_LOCK -> ScreenLockTool(prefs)
                                        ToolId.NIGHT_MODE -> NightModeTool(prefs)
                                        ToolId.COMPASS -> CompassTool(prefs)
                                        ToolId.RULER -> RulerTool(prefs)
                                        ToolId.COLOR_DETECTOR -> ColorDetectorTool(
                                            prefs = prefs,
                                            startInCameraMode = prefs.colorDefaultCamera,
                                            onRequestScreenPick = {
                                                inAppPopupTool = null
                                                OverlayActionActivity.launch(this@MainActivity, OverlayActionActivity.MODE_CAPTURE_COLOR)
                                            }
                                        )
                                        ToolId.PASTEBOX -> PasteboxTool(prefs)
                                        ToolId.TEMPERATURE -> TemperatureTool(prefs)
                                        ToolId.METAL_DETECTOR -> MetalDetectorTool(prefs)
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                    if (!shared.isNullOrBlank()) {
                        lifecycleScope.launch {
                            ToolboxApp.instance.database.pasteboxDao().insert(
                                PasteboxItem(content = shared, category = "General")
                            )
                        }
                        Toast.makeText(this, "Saved to Pastebox", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim()
                if (!text.isNullOrBlank()) {
                    incomingSharedText = text
                    openTranslateImmediately = true
                }
            }
        }
    }
}
