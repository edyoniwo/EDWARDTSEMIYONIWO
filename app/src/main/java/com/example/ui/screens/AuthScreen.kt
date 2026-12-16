package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.TealLuminous

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyObsidian, NavyDeep, Color(0xFF0E2B4F))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWide = maxWidth >= 800.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 36.dp, vertical = 28.dp)
                    .widthIn(max = 1040.dp)
                    .align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    AuthBrandingHeader(centered = false)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    AuthCapabilitiesCard()
                    GoogleSignInButton(
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> authError = msg }
                    )
                    AuthErrorBanner(authError)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp)
                    .widthIn(max = 520.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AuthBrandingHeader(centered = true)
                Spacer(modifier = Modifier.height(20.dp))
                AuthCapabilitiesCard()
                Spacer(modifier = Modifier.height(22.dp))
                GoogleSignInButton(
                    onAuthSuccess = {
                        authError = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> authError = msg }
                )
                AuthErrorBanner(authError)
            }
        }
    }
}

@Composable
private fun AuthBrandingHeader(centered: Boolean) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(horizontalAlignment = alignment) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF092241),
            shadowElevation = 12.dp,
            modifier = Modifier
                .size(96.dp)
                .border(2.dp, GoldBright.copy(alpha = 0.65f), CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_campus_emblem),
                contentDescription = stringResource(R.string.cd_campus_emblem),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = TealLuminous.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, TealLuminous.copy(alpha = 0.4f))
        ) {
            Text(
                text = stringResource(R.string.tagline_cross_platform),
                style = MaterialTheme.typography.labelMedium,
                color = TealLuminous,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.sign_in_headline),
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
            textAlign = textAlign
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.sign_in_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFCBD5E1),
            textAlign = textAlign
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GoldBright.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = alignment
            ) {
                Text(
                    text = "FOUNDED & ARCHITECTED BY",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "EDWARD TSEMI YONIWO",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun AuthCapabilitiesCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF102A4C)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AuthFeatureRow(
                icon = Icons.Rounded.Sync,
                title = "Phones, Tablets, Computers & iOS Cloud Sync",
                subtitle = "Persistent Firestore offline cache works offline and syncs automatically."
            )
            AuthFeatureRow(
                icon = Icons.Rounded.Payments,
                title = "Cryptographic Tuition & Fee Ledger",
                subtitle = "HMAC-SHA256 signed receipts with immutable settlement locking."
            )
            AuthFeatureRow(
                icon = Icons.Rounded.Api,
                title = "Cross-Platform REST API Gateway",
                subtitle = "SHA-256 scoped tokens, OpenAPI specs for Swift/Kotlin, TLS 1.3."
            )
            AuthFeatureRow(
                icon = Icons.Rounded.Security,
                title = "Zero-Trust CyberShield Defense",
                subtitle = "SQLi/NoSQL/XSS firewall, anti-replay nonces, & FLAG_SECURE."
            )
        }
    }
}

@Composable
private fun AuthErrorBanner(authError: String?) {
    if (authError != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            color = Color(0xFF450A0A),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = authError,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFECACA),
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = TealLuminous.copy(alpha = 0.16f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TealLuminous,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8)
            )
        }
    }
}
