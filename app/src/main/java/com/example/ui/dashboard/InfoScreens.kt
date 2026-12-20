package com.example.ui.dashboard

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R

@Composable
private fun InfoTopBar(
    title: String,
    onBack: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("info_back_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun InfoCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun AboutAppScreen(
    onBack: () -> Unit,
    onShareApp: () -> Unit
) {
    BackHandler { onBack() }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("about_app_screen")
    ) {
        item { InfoTopBar(title = "About App", onBack = onBack) }

        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(26.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 20.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                            .padding(8.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mykit_logo),
                            contentDescription = "MyKit logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("MyKit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        item {
            InfoCard {
                Text("About MyKit", style = MaterialTheme.typography.titleLarge)
                Text(
                    "MyKit is an all-in-one floating utility application designed to make everyday smartphone tasks easier, faster, and more convenient.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "It brings a collection of useful tools together in one place, allowing users to access essential utilities through a customizable floating shortcut without constantly switching between applications.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "From calculators, screen tools, screenshots, timers, rulers, compasses and QR scanning to other practical utilities, MyKit aims to provide a simple and efficient experience with a clean interface and customizable controls.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "The application is developed with the goal of making everyday smartphone interactions more convenient through useful technology and thoughtful design.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Feature Compatibility Notice", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Some features may not work on every Android device. Availability and functionality may depend on device hardware, Android version, supported sensors, system permissions, manufacturer restrictions, and external service availability.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Certain tools may require additional permissions or initial setup before they can be used.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "We continuously aim to improve compatibility, performance, stability, and the overall user experience.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Text(
                "A small collection of useful tools, designed to make everyday life easier.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        item {
            Button(
                onClick = onShareApp,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("about_share_apk_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share MyKit APK")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun AboutDeveloperScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("about_developer_screen")
    ) {
        item { InfoTopBar(title = "About Developer", onBack = onBack) }

        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(26.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 26.dp, horizontal = 20.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = "M",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Miju", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Hobbyist Vibe Coder",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            InfoCard {
                Text("About the Developer", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Hello! I'm Miju, a hobbyist Vibe Coder who enjoys exploring new ideas, building creative projects, and solving everyday problems through technology.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "MyKit is one of my personal projects, created from a passion for making useful and practical applications that simplify everyday smartphone experiences.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "I believe that even a small idea can become something meaningful when creativity and technology come together.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "I continuously try to improve my projects, learn new things, and make them more useful for everyone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Your feedback, suggestions, and support are always appreciated.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Thank you for using MyKit! ❤️",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val contactEmail = "rainamis123@gmail.com"

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("privacy_policy_screen")
    ) {
        item { InfoTopBar(title = "Privacy Policy", onBack = onBack) }

        item {
            InfoCard {
                Text("Privacy Policy — MyKit", style = MaterialTheme.typography.titleLarge)
                Text(
                    "MyKit respects your privacy and is committed to protecting your personal information. This Privacy Policy explains how the application handles information, permissions, device features, and user data.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            PolicySection(
                title = "1. Information We Collect",
                body = "MyKit is primarily a utility application.\n\nDepending on the features you use, the application may access certain device information and resources, including:\n" +
                    "• Device hardware sensors (such as magnetometer, orientation, and ambient temperature sensors where available).\n" +
                    "• Camera access for QR scanning and camera color detection.\n" +
                    "• Microphone access for music recognition when you tap to record a short sample.\n" +
                    "• Location information for GPS-based speed measurement and optional outdoor weather lookup.\n" +
                    "• Clipboard information when you actively use Pastebox or supported text-copy features.\n" +
                    "• Screen content when you explicitly activate supported screenshot, selection screenshot, color picker, or screen text recognition features.\n" +
                    "• Application preferences, customization settings, and an optional user-provided AudD API token.\n\n" +
                    "Data such as saved Pastebox entries, tool preferences, and calculation, translation, QR scan, and screenshot metadata are stored locally on your device using Android Room and DataStore. Captured screenshots you choose to save are written to your device's Pictures/FloatingToolbox folder via MediaStore. Note that Android Auto Backup is enabled by default in the app manifest and may back up local preferences or database records to your Google account depending on your device settings.\n\n" +
                    "MyKit does not include advertising or analytics SDKs and does not collect unnecessary personal information."
            )
        }

        item {
            PolicySection(
                title = "2. How We Use Information",
                body = "Information and device permissions are used only to provide the relevant application features, including:\n" +
                    "• Operating the floating shortcut.\n" +
                    "• Running utility tools.\n" +
                    "• Capturing screenshots when requested.\n" +
                    "• Recognizing QR codes and screen text on-device.\n" +
                    "• Detecting colors.\n" +
                    "• Measuring speed and optional outdoor weather.\n" +
                    "• Accessing supported hardware sensors.\n" +
                    "• Translating selected text.\n" +
                    "• Managing saved clipboard entries.\n" +
                    "• Saving user preferences and customization settings."
            )
        }

        item {
            PolicySection(
                title = "3. Information Sharing",
                body = "MyKit does not sell, rent, or trade users' personal information.\n\n" +
                    "Information is not intentionally shared with third parties unless necessary to provide a feature explicitly requested by the user.\n\n" +
                    "When you use specific optional online features, relevant data is sent directly to the corresponding external service provider:\n" +
                    "• Online translation (MyMemory API — api.mymemory.translated.net): sends the text and language pair when online translation is used.\n" +
                    "• Music recognition (AudD API — api.audd.io or your configured endpoint): sends a short audio sample and your configured API token only when you tap to identify music.\n" +
                    "• Outdoor weather (Open-Meteo API — api.open-meteo.com): sends your current latitude and longitude when you open Temperature with Outdoor Weather enabled and grant location permission.\n" +
                    "• Google ML Kit: barcode scanning, OCR, and language identification run on-device; offline translation downloads language model packs through Google Play services when requested.\n\n" +
                    "Those services process relevant information according to their own privacy policies."
            )
        }

        item {
            PolicySection(
                title = "4. Screen Content and Clipboard Privacy",
                body = "Certain features require access to screen content or clipboard information.\n\n" +
                    "Screen capture and text recognition occur only when you explicitly activate the relevant feature and grant the required permissions.\n\n" +
                    "Clipboard information is accessed only through supported, user-initiated Android interactions (such as opening Pastebox, pasting, or sharing text to MyKit).\n\n" +
                    "MyKit does not continuously monitor screen content, keystrokes, passwords, or clipboard activity in the background."
            )
        }

        item {
            PolicySection(
                title = "5. Permissions",
                body = "MyKit may request permissions such as:\n" +
                    "• Display over other apps.\n" +
                    "• Camera.\n" +
                    "• Microphone.\n" +
                    "• Location (foreground only).\n" +
                    "• Notifications (for floating service controls and timer alerts).\n" +
                    "• Modify system settings (only for optional Night Mode extra dim).\n" +
                    "• Accessibility Service (only where enabled for user-triggered Screen Lock, silent screenshots, or visible text extraction).\n" +
                    "• Device administration (only if you enable the fallback screen-lock method).\n" +
                    "• Internet and network state (for optional online translation, music search, weather, and ML Kit model downloads).\n\n" +
                    "Each permission is used only for its intended functionality. You can manage or revoke permissions at any time through Android Settings. Revoking certain permissions may disable the corresponding features."
            )
        }

        item {
            PolicySection(
                title = "6. Data Security",
                body = "We take reasonable measures to protect information handled by the application. Local data remains on your device wherever possible, and shared files (such as screenshots and exported APKs) are provided securely through Android FileProvider with temporary read permissions.\n\n" +
                    "However, no method of electronic storage or internet transmission can guarantee absolute security."
            )
        }

        item {
            PolicySection(
                title = "7. Children's Privacy",
                body = "MyKit is not specifically designed to collect personal information from children under the age of 13. We do not knowingly collect personal information from children under 13."
            )
        }

        item {
            PolicySection(
                title = "8. Third-Party Services",
                body = "Optional features rely on third-party services or APIs (Google ML Kit, MyMemory Translation API, AudD Music Recognition API or your custom endpoint, and Open-Meteo Weather API). These services have their own privacy policies and data-handling practices. Please review the relevant third-party privacy policies when using those features."
            )
        }

        item {
            PolicySection(
                title = "9. Changes to This Privacy Policy",
                body = "We may update this Privacy Policy when application features, permissions, or data-handling practices change. Updated versions will be made available within the application."
            )
        }

        item {
            InfoCard {
                Text("10. Contact Us", style = MaterialTheme.typography.titleMedium)
                Text(
                    "If you have questions, concerns, or requests regarding this Privacy Policy or your privacy, please contact:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val mailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$contactEmail")).apply {
                                putExtra(Intent.EXTRA_SUBJECT, "MyKit Privacy Inquiry")
                            }
                            runCatching { context.startActivity(mailIntent) }.onFailure {
                                Toast.makeText(context, "Email: $contactEmail", Toast.LENGTH_LONG).show()
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .heightIn(min = 24.dp)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Email: $contactEmail",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    InfoCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
