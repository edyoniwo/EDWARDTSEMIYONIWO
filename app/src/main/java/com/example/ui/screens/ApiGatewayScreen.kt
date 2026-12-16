package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.NoEncryption
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ApiClientPlatform
import com.example.model.ApiClientRecord
import com.example.model.ApiClientStatus
import com.example.model.parseEnumOrDefault
import com.example.network.CrossPlatformEndpointSpec
import com.example.network.LiveGatewayProbeResult
import com.example.security.IssuedApiCredential
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoLabelStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiGatewayScreen(
    apiClients: List<ApiClientRecord>,
    endpointSpecs: List<CrossPlatformEndpointSpec>,
    probeResult: LiveGatewayProbeResult?,
    isProbing: Boolean,
    issuedSecret: IssuedApiCredential?,
    isWideLayout: Boolean,
    onRunTlsProbe: () -> Unit,
    onIssueClient: (String, ApiClientPlatform, String, Int) -> Unit,
    onRevokeClient: (ApiClientRecord) -> Unit,
    onDismissIssuedSecret: () -> Unit
) {
    val context = LocalContext.current
    var showCreateClientDialog by remember { mutableStateOf(false) }
    var showSwiftCode by remember { mutableStateOf(true) }

    if (isWideLayout) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GatewayHeaderCard(
                        isProbing = isProbing,
                        probeResult = probeResult,
                        onOpenCreate = { showCreateClientDialog = true },
                        onRunTlsProbe = onRunTlsProbe
                    )
                }
                item {
                    Text("Registered API Clients (SHA-256 Hashed)", style = MaterialTheme.typography.titleMedium)
                }
                if (apiClients.isEmpty()) {
                    item { EmptyApiClientsCard() }
                } else {
                    items(apiClients, key = { it.id }) { client ->
                        ApiClientCard(client = client, onRevoke = { onRevokeClient(client) })
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    EndpointHeaderRow(
                        showSwiftCode = showSwiftCode,
                        onToggleSwift = { showSwiftCode = it }
                    )
                }
                items(endpointSpecs, key = { it.path }) { spec ->
                    EndpointSpecCard(
                        spec = spec,
                        showSwiftCode = showSwiftCode,
                        onCopy = { snippet ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("CampusCore API Snippet", snippet))
                        }
                    )
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GatewayHeaderCard(
                    isProbing = isProbing,
                    probeResult = probeResult,
                    onOpenCreate = { showCreateClientDialog = true },
                    onRunTlsProbe = onRunTlsProbe
                )
            }
            item {
                Text("Registered API Clients (SHA-256 Hashed)", style = MaterialTheme.typography.titleMedium)
            }
            if (apiClients.isEmpty()) {
                item { EmptyApiClientsCard() }
            } else {
                items(apiClients, key = { it.id }) { client ->
                    ApiClientCard(client = client, onRevoke = { onRevokeClient(client) })
                }
            }
            item {
                EndpointHeaderRow(
                    showSwiftCode = showSwiftCode,
                    onToggleSwift = { showSwiftCode = it }
                )
            }
            items(endpointSpecs, key = { it.path }) { spec ->
                EndpointSpecCard(
                    spec = spec,
                    showSwiftCode = showSwiftCode,
                    onCopy = { snippet ->
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("CampusCore API Snippet", snippet))
                    }
                )
            }
        }
    }

    if (showCreateClientDialog) {
        IssueApiClientDialog(
            onDismiss = { showCreateClientDialog = false },
            onConfirm = { name, platform, scopes, rpm ->
                onIssueClient(name, platform, scopes, rpm)
                showCreateClientDialog = false
            }
        )
    }

    issuedSecret?.let { cred ->
        AlertDialog(
            onDismissRequest = onDismissIssuedSecret,
            title = { Text("Copy API Secret Once") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CampusCore stores only the SHA-256 hash (${cred.keySha256.take(14)}...). Save this token now for your iOS/Android/Webhook client:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = cred.rawSecretOnce,
                            style = MonoLabelStyle,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("CampusCore API Key", cred.rawSecretOnce))
                        onDismissIssuedSecret()
                    }
                ) {
                    Text("Copy & Close")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissIssuedSecret) { Text("Done") }
            }
        )
    }
}

@Composable
private fun GatewayHeaderCard(
    isProbing: Boolean,
    probeResult: LiveGatewayProbeResult?,
    onOpenCreate: () -> Unit,
    onRunTlsProbe: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cross-Platform REST API Gateway", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Android Kotlin + iOS SwiftUI + SIS Webhooks  •  TLS 1.3 + HMAC-SHA256",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenCreate,
                    modifier = Modifier.testTag("issue_api_key_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Key")
                }
            }

            FilledTonalButton(
                onClick = onRunTlsProbe,
                enabled = !isProbing,
                modifier = Modifier.fillMaxWidth().testTag("run_tls_probe_button")
            ) {
                if (isProbing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isProbing) "Verifying TLS 1.3 OIDC JWKS..." else "Run Live TLS 1.3 + HMAC Gateway Probe")
            }

            probeResult?.let { res ->
                Surface(
                    color = if (res.success) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (res.success) "HTTP ${res.statusCode} OK (${res.latencyMs}ms)" else "Probe Offline (${res.latencyMs}ms)",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (res.success) EmeraldSuccess else MaterialTheme.colorScheme.error
                        )
                        Text(text = res.detail, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "X-Campus-Signature: ${res.hmacHeaderSample}  |  KID: ${res.primaryKeyId}",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyApiClientsCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "No API keys issued yet. Tap + Key to provision credentials for iOS SwiftUI, Android, or external SIS webhooks.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun ApiClientCard(
    client: ApiClientRecord,
    onRevoke: () -> Unit
) {
    val platform = parseEnumOrDefault(client.platform, ApiClientPlatform.IOS_SWIFT)
    val status = parseEnumOrDefault(client.status, ApiClientStatus.ACTIVE)
    val isRevoked = status == ApiClientStatus.REVOKED

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(client.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${platform.label}  •  ${client.rateLimitRpm} RPM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isRevoked) MaterialTheme.colorScheme.errorContainer else EmeraldSuccess.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isRevoked) MaterialTheme.colorScheme.error else EmeraldSuccess,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Prefix: ${client.keyPrefix}...  |  SHA256: ${client.keySha256.take(16)}...",
                style = MonoLabelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Scopes: ${client.scopesCsv}",
                style = MaterialTheme.typography.bodySmall
            )

            if (!isRevoked) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onRevoke) {
                        Icon(Icons.Rounded.NoEncryption, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Revoke Permanently")
                    }
                }
            }
        }
    }
}

@Composable
private fun EndpointHeaderRow(
    showSwiftCode: Boolean,
    onToggleSwift: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Cross-Platform Endpoint Specs", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = showSwiftCode, onClick = { onToggleSwift(true) }, label = { Text("iOS Swift") })
            FilterChip(selected = !showSwiftCode, onClick = { onToggleSwift(false) }, label = { Text("cURL") })
        }
    }
}

@Composable
private fun EndpointSpecCard(
    spec: CrossPlatformEndpointSpec,
    showSwiftCode: Boolean,
    onCopy: (String) -> Unit
) {
    val snippet = if (showSwiftCode) spec.swiftSnippet else spec.curlSnippet
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Api, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${spec.method}  ${spec.path}",
                    style = MonoLabelStyle.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(spec.summary, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Controls: ${spec.securityControls}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = snippet,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onCopy(snippet) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy API snippet", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IssueApiClientDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, ApiClientPlatform, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("iOS Campus Portal v2") }
    var platform by remember { mutableStateOf(ApiClientPlatform.IOS_SWIFT) }
    var scopes by remember { mutableStateOf("students:read,courses:read,invoices:write") }
    var rpmText by remember { mutableStateOf("600") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Issue Cross-Platform API Key") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Client Name") }, singleLine = true)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(ApiClientPlatform.IOS_SWIFT, ApiClientPlatform.ANDROID_KOTLIN, ApiClientPlatform.WEBHOOK_GATEWAY).forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.label.substringBefore(" ")) }
                        )
                    }
                }
                OutlinedTextField(value = scopes, onValueChange = { scopes = it }, label = { Text("Scopes (CSV)") }, singleLine = true)
                OutlinedTextField(value = rpmText, onValueChange = { rpmText = it }, label = { Text("Rate Limit (10-5000 RPM)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rpm = (rpmText.toIntOrNull() ?: 600).coerceIn(10, 5000)
                    onConfirm(name, platform, scopes, rpm)
                },
                enabled = name.trim().length >= 2 && scopes.trim().length >= 3
            ) {
                Text("Generate SHA-256 Key")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
