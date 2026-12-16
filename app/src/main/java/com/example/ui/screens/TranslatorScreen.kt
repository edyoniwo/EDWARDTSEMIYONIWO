package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.CampusTranslationTemplate
import com.example.ui.TranslationHistoryItem
import com.example.ui.TranslatorUiState
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoLabelStyle

@Composable
fun TranslatorScreen(
    uiState: TranslatorUiState,
    history: List<TranslationHistoryItem>,
    sourceLanguages: List<String>,
    targetLanguages: List<String>,
    quickTemplates: List<CampusTranslationTemplate>,
    isOnline: Boolean,
    isWideLayout: Boolean,
    onTranslate: (sourceText: String, sourceLang: String, targetLang: String) -> Unit,
    onReset: () -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    var sourceLanguage by rememberSaveable { mutableStateOf("Auto-Detect") }
    var targetLanguage by rememberSaveable { mutableStateOf("French") }
    var sourceText by rememberSaveable {
        mutableStateOf(
            "Welcome to CampusCore. All tuition receipts, academic records, and parent alerts sync securely across phones, tablets, desktops, and iOS."
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TranslatorHeaderCard(isOnline = isOnline)
        }

        item {
            if (isWideLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    TranslatorInputPanel(
                        sourceText = sourceText,
                        sourceLanguage = sourceLanguage,
                        targetLanguage = targetLanguage,
                        sourceLanguages = sourceLanguages,
                        targetLanguages = targetLanguages,
                        quickTemplates = quickTemplates,
                        isLoading = uiState is TranslatorUiState.Loading || uiState is TranslatorUiState.Streaming,
                        onSourceTextChange = { sourceText = it },
                        onSourceLanguageChange = { sourceLanguage = it },
                        onTargetLanguageChange = { targetLanguage = it },
                        onSwapLanguages = {
                            if (sourceLanguage != "Auto-Detect") {
                                val prevSource = sourceLanguage
                                sourceLanguage = targetLanguage
                                targetLanguage = prevSource
                            }
                        },
                        onTranslateClick = { onTranslate(sourceText, sourceLanguage, targetLanguage) },
                        modifier = Modifier.weight(1f)
                    )
                    TranslatorOutputPanel(
                        uiState = uiState,
                        targetLanguage = targetLanguage,
                        onRetry = { onTranslate(sourceText, sourceLanguage, targetLanguage) },
                        onReset = onReset,
                        onCopyFeedback = onCopyFeedback,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TranslatorInputPanel(
                        sourceText = sourceText,
                        sourceLanguage = sourceLanguage,
                        targetLanguage = targetLanguage,
                        sourceLanguages = sourceLanguages,
                        targetLanguages = targetLanguages,
                        quickTemplates = quickTemplates,
                        isLoading = uiState is TranslatorUiState.Loading || uiState is TranslatorUiState.Streaming,
                        onSourceTextChange = { sourceText = it },
                        onSourceLanguageChange = { sourceLanguage = it },
                        onTargetLanguageChange = { targetLanguage = it },
                        onSwapLanguages = {
                            if (sourceLanguage != "Auto-Detect") {
                                val prevSource = sourceLanguage
                                sourceLanguage = targetLanguage
                                targetLanguage = prevSource
                            }
                        },
                        onTranslateClick = { onTranslate(sourceText, sourceLanguage, targetLanguage) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TranslatorOutputPanel(
                        uiState = uiState,
                        targetLanguage = targetLanguage,
                        onRetry = { onTranslate(sourceText, sourceLanguage, targetLanguage) },
                        onReset = onReset,
                        onCopyFeedback = onCopyFeedback,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Session Translations",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            items(history, key = { it.id }) { item ->
                HistoryTranslationCard(
                    item = item,
                    onCopyFeedback = onCopyFeedback
                )
            }
        }
    }
}

@Composable
private fun TranslatorHeaderCard(isOnline: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "Multi-Language Translator",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Multi-Language Campus Translator",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Powered by Firebase AI Logic + App Check • Protected by CyberShield Firewall",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isOnline) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Offline mode active: cached campus records remain editable, while cloud neural translation requires an internet connection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TranslatorInputPanel(
    sourceText: String,
    sourceLanguage: String,
    targetLanguage: String,
    sourceLanguages: List<String>,
    targetLanguages: List<String>,
    quickTemplates: List<CampusTranslationTemplate>,
    isLoading: Boolean,
    onSourceTextChange: (String) -> Unit,
    onSourceLanguageChange: (String) -> Unit,
    onTargetLanguageChange: (String) -> Unit,
    onSwapLanguages: () -> Unit,
    onTranslateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sourceMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var targetMenuExpanded by rememberSaveable { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Language Pair & Source Notice",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = sourceMenuExpanded,
                    onExpandedChange = { sourceMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = sourceLanguage,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("From") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("translator_source_dropdown"),
                        singleLine = true
                    )
                    ExposedDropdownMenu(
                        expanded = sourceMenuExpanded,
                        onDismissRequest = { sourceMenuExpanded = false }
                    ) {
                        sourceLanguages.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text(lang) },
                                onClick = {
                                    onSourceLanguageChange(lang)
                                    sourceMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSwapLanguages,
                    enabled = sourceLanguage != "Auto-Detect",
                    modifier = Modifier.testTag("translator_swap_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Swap source and target languages"
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = targetMenuExpanded,
                    onExpandedChange = { targetMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = targetLanguage,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("To") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("translator_target_dropdown"),
                        singleLine = true
                    )
                    ExposedDropdownMenu(
                        expanded = targetMenuExpanded,
                        onDismissRequest = { targetMenuExpanded = false }
                    ) {
                        targetLanguages.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text(lang) },
                                onClick = {
                                    onTargetLanguageChange(lang)
                                    targetMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "Campus Quick Templates",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickTemplates.forEach { template ->
                    AssistChip(
                        onClick = { onSourceTextChange(template.text) },
                        label = { Text(template.title) }
                    )
                }
            }

            OutlinedTextField(
                value = sourceText,
                onValueChange = onSourceTextChange,
                label = { Text("Campus notice, parent letter, or syllabus text") },
                minLines = 4,
                maxLines = 8,
                trailingIcon = {
                    if (sourceText.isNotEmpty()) {
                        IconButton(onClick = { onSourceTextChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear source text"
                            )
                        }
                    }
                },
                supportingText = {
                    Text("${sourceText.length} / 4096 chars • Pre-screened by CyberShield Firewall")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("translator_source_input")
            )

            Button(
                onClick = onTranslateClick,
                enabled = !isLoading && sourceText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("translate_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Translating securely...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Translate to $targetLanguage")
                }
            }
        }
    }
}

@Composable
private fun TranslatorOutputPanel(
    uiState: TranslatorUiState,
    targetLanguage: String,
    onRetry: () -> Unit,
    onReset: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Translated Output ($targetLanguage)",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldSuccess.copy(alpha = 0.14f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "App Check",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess
                        )
                    }
                }
            }

            when (uiState) {
                TranslatorUiState.Idle -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Select a language pair and tap Translate to stream verified multi-language institutional messages in real time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                TranslatorUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 18.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Attesting App Check & streaming neural translation...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is TranslatorUiState.Streaming -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.text,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is TranslatorUiState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = uiState.translatedText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.sourceLanguage} -> ${uiState.targetLanguage}  •  Model: ${uiState.modelUsed}",
                                style = MonoLabelStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(uiState.translatedText))
                                onCopyFeedback("Translated text copied to clipboard.")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("translator_copy_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Output")
                        }
                        OutlinedButton(onClick = onReset) {
                            Text("Clear")
                        }
                    }
                }
                is TranslatorUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            OutlinedButton(onClick = onRetry) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Translation")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTranslationCard(
    item: TranslationHistoryItem,
    onCopyFeedback: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${item.sourceLanguage} -> ${item.targetLanguage}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.translatedText,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = item.sourceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(item.translatedText))
                    onCopyFeedback("Copied translation from history.")
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy translation"
                )
            }
        }
    }
}
