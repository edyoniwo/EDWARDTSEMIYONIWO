package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.security.SecurityFirewall
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "TranslatorViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface TranslatorUiState {
    data object Idle : TranslatorUiState
    data object Loading : TranslatorUiState
    data class Streaming(val text: String) : TranslatorUiState
    data class Success(
        val translatedText: String,
        val sourceLanguage: String,
        val targetLanguage: String,
        val modelUsed: String
    ) : TranslatorUiState
    data class Error(val message: String) : TranslatorUiState
}

data class TranslationHistoryItem(
    val id: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val sourceText: String,
    val translatedText: String
)

data class CampusTranslationTemplate(
    val title: String,
    val text: String
)

class TranslatorViewModel : ViewModel() {

    val sourceLanguages: List<String> = listOf(
        "Auto-Detect",
        "English",
        "French",
        "Spanish",
        "Arabic",
        "Mandarin Chinese",
        "Portuguese",
        "German",
        "Yoruba",
        "Igbo",
        "Hausa",
        "Swahili",
        "Hindi",
        "Japanese",
        "Korean",
        "Italian",
        "Dutch",
        "Russian",
        "Turkish"
    )

    val targetLanguages: List<String> = sourceLanguages.filterNot { it == "Auto-Detect" }

    val quickTemplates: List<CampusTranslationTemplate> = listOf(
        CampusTranslationTemplate(
            title = "Tuition Notice",
            text = "Dear Parent/Guardian, Tuition Invoice INV-2026-101 ($4,250.00) is due October 15. Verified digital receipts are protected with CampusCore HMAC-SHA256 signatures."
        ),
        CampusTranslationTemplate(
            title = "Honor Roll",
            text = "Congratulations! Based on an outstanding 3.92 GPA and 98% attendance, the student has been placed on the Dean's Honor Roll for Fall 2026."
        ),
        CampusTranslationTemplate(
            title = "Attendance Alert",
            text = "Academic Advisory: Recent course attendance dropped below 85%. Please meet with your Faculty Advisor this week to keep coursework on track."
        ),
        CampusTranslationTemplate(
            title = "CyberShield Alert",
            text = "Security Notice: CampusCore CyberShield blocked an unauthorized API probe. All student records and payment ledgers remain encrypted and intact."
        )
    )

    private val sharedSystemInstruction = content {
        text(
            "You are the CampusCore Institutional Multi-Language Translator (founded by EDWARD TSEMI YONIWO). " +
                "Translate the user's text accurately, naturally, and respectfully for school administration, parents, students, and cross-platform API teams. " +
                "Preserve proper nouns, student codes, invoice numbers, amounts, currency symbols, dates, and technical identifiers exactly. " +
                "Output ONLY the translated text without commentary, markdown wrappers, or preamble."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<TranslatorUiState>(TranslatorUiState.Idle)
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    private val _history = MutableStateFlow<List<TranslationHistoryItem>>(emptyList())
    val history: StateFlow<List<TranslationHistoryItem>> = _history.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: GenerativeModel, modelLabel: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primaryModel, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary translation model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary translation model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, "gemini-3.5-flash-lite")
        }
    }

    fun translate(
        rawSourceText: String,
        sourceLanguage: String,
        targetLanguage: String
    ) {
        val trimmed = rawSourceText.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = TranslatorUiState.Error("Enter text or select a campus template to translate.")
            return
        }

        // Route input through CyberShield firewall before sending to AI
        val inspection = SecurityFirewall.inspectInput(trimmed)
        if (!inspection.allowed) {
            _uiState.value = TranslatorUiState.Error(
                "CyberShield Firewall blocked ${inspection.threatCategory}: ${inspection.detail}"
            )
            return
        }

        val prompt = buildString {
            if (sourceLanguage == "Auto-Detect") {
                append("Detect the source language automatically and translate the following text into $targetLanguage:\n\n")
            } else {
                append("Translate the following text from $sourceLanguage to $targetLanguage:\n\n")
            }
            append(trimmed)
        }

        viewModelScope.launch {
            _uiState.value = TranslatorUiState.Loading
            try {
                val (translated, modelLabel) = runWithFallback { model, label ->
                    _uiState.value = TranslatorUiState.Loading
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = TranslatorUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString().trim() to label
                }

                if (translated.isNotBlank()) {
                    _uiState.value = TranslatorUiState.Success(
                        translatedText = translated,
                        sourceLanguage = sourceLanguage,
                        targetLanguage = targetLanguage,
                        modelUsed = modelLabel
                    )
                    val entry = TranslationHistoryItem(
                        id = System.currentTimeMillis().toString(),
                        sourceLanguage = sourceLanguage,
                        targetLanguage = targetLanguage,
                        sourceText = trimmed,
                        translatedText = translated
                    )
                    _history.value = (listOf(entry) + _history.value).take(10)
                } else {
                    _uiState.value = TranslatorUiState.Error("Translation returned empty output.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translation timed out after fallback attempt", e)
                _uiState.value = TranslatorUiState.Error(
                    "Translation timed out. Check internet connectivity and retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI translation failed", e)
                _uiState.value = TranslatorUiState.Error(
                    e.localizedMessage ?: "Translation failed. Verify internet connection and App Check configuration."
                )
            }
        }
    }

    fun reset() {
        _uiState.value = TranslatorUiState.Idle
    }
}
