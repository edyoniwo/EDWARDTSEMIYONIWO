package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Locale

enum class CampusRole(val label: String) {
    ADMIN("System Admin"),
    REGISTRAR("Registrar"),
    FACULTY("Faculty"),
    STUDENT("Student")
}

enum class SecurityPosture(val label: String) {
    ENFORCED("Zero-Trust Enforced"),
    ELEVATED("Elevated Shield"),
    STANDARD("Standard")
}

enum class ProgramLevel(val label: String) {
    UNDERGRAD("Undergraduate"),
    GRADUATE("Graduate"),
    DIPLOMA("Diploma"),
    FELLOW("Research Fellow")
}

enum class EnrollmentStatus(val label: String) {
    ACTIVE("Active"),
    HONORS("Honors"),
    ON_LEAVE("On Leave"),
    PROBATION("Academic Review")
}

enum class DevicePlatform(val label: String) {
    ANDROID("Android"),
    IOS("iOS"),
    CROSS_PLATFORM("Android + iOS")
}

enum class CourseStatus(val label: String) {
    OPEN("Open"),
    IN_SESSION("In Session"),
    COMPLETED("Completed")
}

enum class InvoiceCategory(val label: String) {
    TUITION("Tuition"),
    LAB_FEE("Lab & Tech Fee"),
    LIBRARY("Library"),
    HOSTEL("Campus Housing"),
    SCHOLARSHIP_CREDIT("Scholarship Adjustment")
}

enum class PaymentChannel(val label: String) {
    PORTAL_CHECKOUT("Web/Mobile Checkout"),
    CARD_TOKEN("Tokenized Card"),
    ACH_EXTERNAL("ACH Bank Clearing"),
    BURSAR_RECEIPT("Bursar Desk Receipt")
}

enum class InvoiceStatus(val label: String) {
    PENDING("Pending"),
    PARTIAL("Partial"),
    PAID("Paid"),
    VOID("Voided")
}

enum class ApiClientPlatform(val label: String) {
    IOS_SWIFT("iOS (SwiftUI)"),
    ANDROID_KOTLIN("Android (Kotlin)"),
    WEB_PORTAL("Web Portal"),
    WEBHOOK_GATEWAY("SIS Webhook")
}

enum class ApiClientStatus(val label: String) {
    ACTIVE("Active"),
    REVOKED("Revoked")
}

enum class SecurityEventType(val label: String) {
    AUTH_VERIFIED("Auth Verified"),
    RATE_LIMIT_BLOCK("Rate Limit Triggered"),
    HMAC_VERIFIED("HMAC Receipt Signed"),
    TAMPER_BLOCKED("Attack Blocked"),
    TOKEN_ROTATED("API Key Issued/Revoked"),
    API_REQUEST("API Gateway Probe")
}

enum class SecuritySeverity(val label: String) {
    INFO("Info"),
    WARN("Warning"),
    CRITICAL("Critical")
}

inline fun <reified T : Enum<T>> parseEnumOrDefault(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val institutionName: String = "Pacific Tech Academy",
    val role: String = CampusRole.ADMIN.name,
    val securityPosture: String = SecurityPosture.ENFORCED.name,
    val flagSecureEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentCode: String = "",
    val fullName: String = "",
    val department: String = "",
    val programLevel: String = ProgramLevel.UNDERGRAD.name,
    val gpa: Double = 3.5,
    val attendanceRate: Int = 95,
    val enrollmentStatus: String = EnrollmentStatus.ACTIVE.name,
    val advisorName: String = "",
    val devicePlatform: String = DevicePlatform.CROSS_PLATFORM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseCode: String = "",
    val title: String = "",
    val instructor: String = "",
    val scheduleSlot: String = "",
    val room: String = "",
    val enrolledCount: Int = 0,
    val capacity: Int = 40,
    val attendanceToday: Int = 0,
    val status: String = CourseStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TuitionInvoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val category: String = InvoiceCategory.TUITION.name,
    val amountCents: Long = 0L,
    val paidCents: Long = 0L,
    val currency: String = "USD",
    val paymentChannel: String = PaymentChannel.PORTAL_CHECKOUT.name,
    val receiptSignature: String = "",
    val status: String = InvoiceStatus.PENDING.name,
    val dueDateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val balanceCents: Long get() = (amountCents - paidCents).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class ApiClientRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val platform: String = ApiClientPlatform.IOS_SWIFT.name,
    val keyPrefix: String = "",
    val keySha256: String = "",
    val scopesCsv: String = "",
    val rateLimitRpm: Int = 300,
    val status: String = ApiClientStatus.ACTIVE.name,
    val lastUsedLabel: String = "Never",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SecurityEventRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = SecurityEventType.AUTH_VERIFIED.name,
    val severity: String = SecuritySeverity.INFO.name,
    val sourcePlatform: String = "ANDROID",
    val summary: String = "",
    val payloadDigest: String = "",
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun formatCurrencyCents(cents: Long, currencyCode: String = "USD"): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    runCatching { formatter.currency = Currency.getInstance(currencyCode) }
    return formatter.format(cents / 100.0)
}

fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Just now"
    return SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(date)
}
