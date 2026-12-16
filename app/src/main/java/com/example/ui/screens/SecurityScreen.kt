package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SecurityEventRecord
import com.example.model.SecurityPosture
import com.example.model.UserProfile
import com.example.model.formatTimestamp
import com.example.model.parseEnumOrDefault
import com.example.security.DeviceSecurityPosture
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.TealLuminous

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityScreen(
    profile: UserProfile?,
    posture: DeviceSecurityPosture,
    securityEvents: List<SecurityEventRecord>,
    isWideLayout: Boolean,
    onUpdateSecuritySettings: (String, SecurityPosture, Boolean) -> Unit,
    onInspectPayload: (String) -> Unit,
    onTestAntiReplay: () -> Unit
) {
    var institutionName by remember(profile?.institutionName) {
        mutableStateOf(profile?.institutionName ?: "CampusCore International Academy")
    }
    var selectedPosture by remember(profile?.securityPosture) {
        mutableStateOf(parseEnumOrDefault(profile?.securityPosture, SecurityPosture.ENFORCED))
    }
    var flagSecureEnabled by remember(profile?.flagSecureEnabled) {
        mutableStateOf(profile?.flagSecureEnabled ?: true)
    }
    var firewallProbeInput by remember { mutableStateOf("' OR 1=1 --") }

    LaunchedEffect(profile?.institutionName, profile?.securityPosture, profile?.flagSecureEnabled) {
        profile?.let {
            institutionName = it.institutionName
            selectedPosture = parseEnumOrDefault(it.securityPosture, SecurityPosture.ENFORCED)
            flagSecureEnabled = it.flagSecureEnabled
        }
    }

    if (isWideLayout) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { SecurityHeroCard(posture = posture) }
                item { DevicePostureCard(posture = posture) }
                item {
                    SecurityPolicyCard(
                        institutionName = institutionName,
                        onInstitutionChange = { institutionName = it },
                        selectedPosture = selectedPosture,
                        onPostureSelect = { selectedPosture = it },
                        flagSecureEnabled = flagSecureEnabled,
                        onFlagSecureChange = { flagSecureEnabled = it },
                        onSave = { onUpdateSecuritySettings(institutionName, selectedPosture, flagSecureEnabled) }
                    )
                }
                item {
                    AttackFirewallSandboxCard(
                        probeInput = firewallProbeInput,
                        onProbeInputChange = { firewallProbeInput = it },
                        onRunInspection = { onInspectPayload(firewallProbeInput) },
                        onTestAntiReplay = onTestAntiReplay
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Immutable Security Audit Trail (${securityEvents.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (securityEvents.isEmpty()) {
                    item { EmptyAuditCard() }
                } else {
                    items(securityEvents, key = { it.id }) { event ->
                        SecurityAuditRow(event = event)
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { SecurityHeroCard(posture = posture) }
            item { DevicePostureCard(posture = posture) }
            item {
                SecurityPolicyCard(
                    institutionName = institutionName,
                    onInstitutionChange = { institutionName = it },
                    selectedPosture = selectedPosture,
                    onPostureSelect = { selectedPosture = it },
                    flagSecureEnabled = flagSecureEnabled,
                    onFlagSecureChange = { flagSecureEnabled = it },
                    onSave = { onUpdateSecuritySettings(institutionName, selectedPosture, flagSecureEnabled) }
                )
            }
            item {
                AttackFirewallSandboxCard(
                    probeInput = firewallProbeInput,
                    onProbeInputChange = { firewallProbeInput = it },
                    onRunInspection = { onInspectPayload(firewallProbeInput) },
                    onTestAntiReplay = onTestAntiReplay
                )
            }
            item {
                Text(
                    text = "Immutable Security Audit Trail (${securityEvents.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (securityEvents.isEmpty()) {
                item { EmptyAuditCard() }
            } else {
                items(securityEvents, key = { it.id }) { event ->
                    SecurityAuditRow(event = event)
                }
            }
        }
    }
}

@Composable
private fun SecurityHeroCard(posture: DeviceSecurityPosture) {
    Card(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_security_banner),
                contentDescription = stringResource(R.string.cd_security_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(NavyDeep.copy(alpha = 0.3f), NavyDeep.copy(alpha = 0.92f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldSuccess.copy(alpha = 0.28f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.GppGood, contentDescription = null, tint = TealLuminous, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CyberShield Posture: ${posture.scorePercent}% Hardened",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = "Zero-Trust Cyber Defense Console",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "APK Cert SHA-256: ${posture.signingCertSha256Prefix}",
                    style = MonoLabelStyle,
                    color = GoldBright
                )
            }
        }
    }
}

@Composable
private fun DevicePostureCard(posture: DeviceSecurityPosture) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Real-Time Hardware & Transport Checks", style = MaterialTheme.typography.titleMedium)
            }
            posture.checksSummary.forEach { check ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (check.passed) EmeraldSuccess else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = check.title, style = MaterialTheme.typography.bodyMedium)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (check.passed) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = check.status,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (check.passed) EmeraldSuccess else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecurityPolicyCard(
    institutionName: String,
    onInstitutionChange: (String) -> Unit,
    selectedPosture: SecurityPosture,
    onPostureSelect: (SecurityPosture) -> Unit,
    flagSecureEnabled: Boolean,
    onFlagSecureChange: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Institution Zero-Trust Policy", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(
                value = institutionName,
                onValueChange = onInstitutionChange,
                label = { Text("Institution Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("institution_name_input")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SecurityPosture.entries.forEach { posture ->
                    FilterChip(
                        selected = selectedPosture == posture,
                        onClick = { onPostureSelect(posture) },
                        label = { Text(posture.label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Screen Capture Shield (FLAG_SECURE)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Blocks screenshots & screen recording of sensitive tuition and API tokens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = flagSecureEnabled,
                    onCheckedChange = onFlagSecureChange,
                    modifier = Modifier.testTag("flag_secure_switch")
                )
            }
            Button(
                onClick = onSave,
                enabled = institutionName.trim().length in 2..100,
                modifier = Modifier.fillMaxWidth().testTag("save_security_policy_button")
            ) {
                Text("Apply & Sync Security Policy")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttackFirewallSandboxCard(
    probeInput: String,
    onProbeInputChange: (String) -> Unit,
    onRunInspection: () -> Unit,
    onTestAntiReplay: () -> Unit
) {
    val presetAttacks = listOf(
        "SQL Injection" to "' UNION SELECT * FROM users --",
        "NoSQL \$gt" to "{\"amount\": {\"\$gt\": 0}}",
        "XSS Script" to "<script>alert('xss')</script>",
        "Path Traversal" to "../../etc/passwd",
        "Clean Input" to "CS-401 Fall Semester Roster"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cyberattack Firewall & Anti-Replay Tester", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "Simulate SQLi, NoSQL operator injection, XSS, directory traversal, or duplicate replay nonces to verify real-time blocking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetAttacks.forEach { (label, payload) ->
                    FilterChip(
                        selected = probeInput == payload,
                        onClick = { onProbeInputChange(payload) },
                        label = { Text(label) }
                    )
                }
            }
            OutlinedTextField(
                value = probeInput,
                onValueChange = onProbeInputChange,
                label = { Text("Payload to Inspect") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("firewall_payload_input")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRunInspection,
                    enabled = probeInput.isNotBlank(),
                    modifier = Modifier.testTag("run_firewall_test_button")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inspect & Log")
                }
                FilledTonalButton(
                    onClick = onTestAntiReplay,
                    modifier = Modifier.testTag("test_anti_replay_button")
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Anti-Replay Nonce")
                }
            }
        }
    }
}

@Composable
private fun SecurityAuditRow(event: SecurityEventRecord) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (event.blocked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (event.blocked) Icons.Rounded.Shield else Icons.Rounded.GppGood,
                        contentDescription = null,
                        tint = if (event.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = event.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
                Text(
                    text = "${event.sourcePlatform}  •  ${event.severity}  •  ${formatTimestamp(event.createdAt)}  •  ${event.payloadDigest.take(12)}...",
                    style = MonoLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyAuditCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "No security events yet. Run a payload inspection or anti-replay test to verify immutable audit logging.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp)
        )
    }
}
