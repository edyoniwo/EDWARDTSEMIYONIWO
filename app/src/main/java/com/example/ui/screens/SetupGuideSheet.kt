package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MonoLabelStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupGuideSheet(
    isOnline: Boolean,
    databaseId: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "CampusCore Multi-Device, Offline & Online Setup Guide",
                style = MaterialTheme.typography.headlineSmall
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "FOUNDER, CENTRAL ADMIN & ENGINEER: EDWARD TSEMI YONIWO",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = GoldAccent
                    )
                    Text(
                        text = "Enterprise School Management • Tuition Payment Ledger • Cross-Platform API • Multi-Language AI • Zero-Trust Security",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            GuideSectionCard(
                icon = Icons.Rounded.CloudDone,
                title = "1. Online Cloud Mode (Real-Time Multi-Device Sync)",
                steps = listOf(
                    "Current Status: ${if (isOnline) "Connected — Live Cloud Sync Active" else "Offline — Local Disk Cache Active"}.",
                    "Sign in once with your Google Account via Jetpack Credential Manager on every device (Phone, Tablet, Chromebook, or Computer).",
                    "All Student, Course, Tuition Invoice, API Client, and Security Event writes stream in real time to your isolated enterprise Firestore database ($databaseId).",
                    "To connect an iOS SwiftUI companion app, open the API tab, tap '+ Key', copy the generated token once, and paste the Swift URLSession + HMAC-SHA256 snippet."
                )
            )

            GuideSectionCard(
                icon = Icons.Rounded.CloudOff,
                title = "2. Offline Operation & Zero-Loss Reconciliation",
                steps = listOf(
                    "First Launch Requirement: Sign in once while online so Google OIDC credentials and initial campus records cache securely on device disk.",
                    "Testing Offline Mode: Enable Airplane Mode or disconnect Wi-Fi. Notice the top status pill switch to 'Offline Cache'.",
                    "Continue enrolling students, updating course attendance, issuing invoices, or recording payments offline. Firestore PersistentCacheSettings persists every mutation locally and estimates server timestamps immediately.",
                    "Automatic Reconciliation: Reconnect to Wi-Fi/cellular—queued mutations automatically sync to the cloud and across your iOS, tablet, and desktop devices."
                )
            )

            GuideSectionCard(
                icon = Icons.Rounded.Devices,
                title = "3. Testing Across Phones, Tablets & Computers",
                steps = listOf(
                    "Phones (< 600dp): Uses compact bottom NavigationBar with adaptive Chips and vertically scrollable dialogs.",
                    "Foldables & Tablets (600–839dp): Automatically switches to a left NavigationRail for comfortable thumb & stylus reach.",
                    "Chromebooks, Desktops & Large Tablets (840dp+): Activates permanent NavigationRail + dual-column Bento/Master-Detail views across Overview, Academics, Payments, API Gateway, Security, and Translator.",
                    "Resizable Window / DeX Testing: Resize the app window or rotate orientation—every screen reflows dynamically without clipping or losing scroll state."
                )
            )

            GuideSectionCard(
                icon = Icons.Rounded.Api,
                title = "4. Cross-Platform REST API & iOS Integration",
                steps = listOf(
                    "Go to the API tab and run 'Live TLS 1.3 + HMAC Gateway Probe' to verify TLS 1.3 + OIDC JWKS key rotation.",
                    "Issue scoped API keys (students:read, courses:read, invoices:write) — raw secrets display once and only SHA-256 hashes are stored in the cloud.",
                    "Revoking a key permanently locks it via Firestore Terminal State Locking rules."
                )
            )

            GuideSectionCard(
                icon = Icons.Rounded.Security,
                title = "5. Cyberattack Defense Verification",
                steps = listOf(
                    "Open the Security tab to toggle FLAG_SECURE (blocks screenshots/recording of sensitive payment & token screens).",
                    "Run SQLi, NoSQL (\$gt), XSS (<script>), and Path Traversal (../) probes in the Firewall Sandbox — each attack is blocked and recorded to the immutable audit log.",
                    "Tap 'Test Anti-Replay Nonce' to verify duplicate X-Campus-Nonce requests within the 300-second window are rejected."
                )
            )

            GuideSectionCard(
                icon = Icons.Rounded.Translate,
                title = "6. Multi-Language AI Translator (18+ Languages)",
                steps = listOf(
                    "Tap the Translate icon in the top bar (or left NavigationRail on tablets/computers) to translate tuition notices, honor roll letters, and security alerts across 18+ languages.",
                    "All prompts are attested via Firebase App Check and pre-screened by the CyberShield Firewall before inference.",
                    "Online Connection Required for AI: Cloud neural translation streams responses while online; cached academic & ledger operations continue offline."
                )
            )

            GuideSectionCard(
                icon = Icons.Rounded.Devices,
                title = "7. Export, Download & Run on Your Computer",
                steps = listOf(
                    "Download ZIP or Push to GitHub from the AI Studio Settings / Share menu — the entire Android Studio Gradle project, google-services.json, firestore.rules, and unit tests are self-contained.",
                    "Open the unzipped folder in Android Studio (JDK 11+ / Android SDK 36) or run './gradlew assembleDebug' and './gradlew :app:testDebugUnitTest' from terminal.",
                    "Run directly on your Windows, macOS, or Linux computer via Android Studio's Desktop/Tablet/Phone emulators or Windows Subsystem for Android / ChromeOS.",
                    "Central Admin Control: Sign in with your Google Admin account to own and manage all Firestore records, API keys, and CyberShield policies across every device."
                )
            )

            Text(
                text = "Database ID: $databaseId",
                style = MonoLabelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Close Setup Guide")
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun GuideSectionCard(
    icon: ImageVector,
    title: String,
    steps: List<String>
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            steps.forEach { step ->
                Text(
                    text = "• $step",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
