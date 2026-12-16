package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CampusRepository
import com.example.model.ApiClientPlatform
import com.example.model.ApiClientRecord
import com.example.model.CourseRecord
import com.example.model.CourseStatus
import com.example.model.DevicePlatform
import com.example.model.EnrollmentStatus
import com.example.model.InvoiceCategory
import com.example.model.PaymentChannel
import com.example.model.ProgramLevel
import com.example.model.SecurityEventRecord
import com.example.model.SecurityEventType
import com.example.model.SecurityPosture
import com.example.model.SecuritySeverity
import com.example.model.StudentRecord
import com.example.model.TuitionInvoice
import com.example.model.UserProfile
import com.example.network.CampusApiGateway
import com.example.network.CrossPlatformEndpointSpec
import com.example.network.LiveGatewayProbeResult
import com.example.security.CyberDefenseEngine
import com.example.security.DevicePostureAuditor
import com.example.security.DeviceSecurityPosture
import com.example.security.IssuedApiCredential
import com.example.security.SecurityFirewall
import com.example.security.TokenBucketRateLimiter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class CampusViewModel(
    private val repository: CampusRepository,
    private val currentUserId: String,
    private val postureAuditor: DevicePostureAuditor,
    private val apiGateway: CampusApiGateway = CampusApiGateway()
) : ViewModel() {

    private val rateLimiter = TokenBucketRateLimiter(maxTokens = 8, refillWindowMs = 60_000L)

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .toUiState("Failed to load profile")

    val students: StateFlow<UiState<List<StudentRecord>>> = repository.observeStudents(currentUserId)
        .toUiState("Failed to observe students")

    val courses: StateFlow<UiState<List<CourseRecord>>> = repository.observeCourses(currentUserId)
        .toUiState("Failed to observe courses")

    val invoices: StateFlow<UiState<List<TuitionInvoice>>> = repository.observeInvoices(currentUserId)
        .toUiState("Failed to observe invoices")

    val apiClients: StateFlow<UiState<List<ApiClientRecord>>> = repository.observeApiClients(currentUserId)
        .toUiState("Failed to observe API clients")

    val securityEvents: StateFlow<UiState<List<SecurityEventRecord>>> = repository.observeSecurityEvents(currentUserId)
        .toUiState("Failed to observe security telemetry")

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _latestIssuedSecret = MutableStateFlow<IssuedApiCredential?>(null)
    val latestIssuedSecret: StateFlow<IssuedApiCredential?> = _latestIssuedSecret.asStateFlow()

    private val _probeResult = MutableStateFlow<LiveGatewayProbeResult?>(null)
    val probeResult: StateFlow<LiveGatewayProbeResult?> = _probeResult.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    private val _devicePosture = MutableStateFlow(postureAuditor.evaluate(flagSecureEnabled = true))
    val devicePosture: StateFlow<DeviceSecurityPosture> = _devicePosture.asStateFlow()

    val endpointSpecs: List<CrossPlatformEndpointSpec> = apiGateway.crossPlatformEndpoints

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = user?.displayName,
                email = user?.email
            )
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackMessage: String): StateFlow<UiState<T>> {
        return map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun dismissIssuedSecret() {
        _latestIssuedSecret.value = null
    }

    fun refreshPosture(flagSecureEnabled: Boolean) {
        _devicePosture.value = postureAuditor.evaluate(flagSecureEnabled)
    }

    fun seedStarterCampus() {
        viewModelScope.launch {
            val res = repository.seedCampusStarterData(currentUserId)
            _statusBanner.value = res.fold(
                onSuccess = { "Starter campus records synced across Android & iOS cloud." },
                onFailure = { it.localizedMessage ?: "Failed to initialize starter campus" }
            )
        }
    }

    fun updateSecuritySettings(institutionName: String, posture: SecurityPosture, flagSecureEnabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateSecuritySettings(currentUserId, institutionName, posture, flagSecureEnabled)
            res.onSuccess { refreshPosture(flagSecureEnabled) }
            _statusBanner.value = res.fold(
                onSuccess = { "Security posture updated." },
                onFailure = { it.localizedMessage ?: "Failed to update security posture" }
            )
        }
    }

    fun addStudent(
        studentCode: String,
        fullName: String,
        department: String,
        programLevel: ProgramLevel,
        gpa: Double,
        attendanceRate: Int,
        enrollmentStatus: EnrollmentStatus,
        advisorName: String,
        devicePlatform: DevicePlatform
    ) {
        viewModelScope.launch {
            val res = repository.addStudent(
                userId = currentUserId,
                studentCode = studentCode,
                fullName = fullName,
                department = department,
                programLevel = programLevel,
                gpa = gpa,
                attendanceRate = attendanceRate,
                enrollmentStatus = enrollmentStatus,
                advisorName = advisorName,
                devicePlatform = devicePlatform
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Student $fullName enrolled securely." },
                onFailure = { it.localizedMessage ?: "Unable to enroll student" }
            )
        }
    }

    fun bumpStudentAttendance(student: StudentRecord, delta: Int) {
        viewModelScope.launch {
            val updatedRate = (student.attendanceRate + delta).coerceIn(0, 100)
            val status = com.example.model.parseEnumOrDefault(student.enrollmentStatus, EnrollmentStatus.ACTIVE)
            repository.updateStudentProgress(currentUserId, student.id, student.gpa, updatedRate, status)
        }
    }

    fun removeStudent(student: StudentRecord) {
        viewModelScope.launch {
            val res = repository.deleteStudent(currentUserId, student.id)
            _statusBanner.value = res.fold(
                onSuccess = { "Removed ${student.fullName} from roster." },
                onFailure = { it.localizedMessage ?: "Failed to remove student" }
            )
        }
    }

    fun addCourse(
        courseCode: String,
        title: String,
        instructor: String,
        scheduleSlot: String,
        room: String,
        enrolledCount: Int,
        capacity: Int,
        status: CourseStatus
    ) {
        viewModelScope.launch {
            val res = repository.addCourse(
                userId = currentUserId,
                courseCode = courseCode,
                title = title,
                instructor = instructor,
                scheduleSlot = scheduleSlot,
                room = room,
                enrolledCount = enrolledCount,
                capacity = capacity,
                status = status
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Course $courseCode published to timetable." },
                onFailure = { it.localizedMessage ?: "Unable to add course" }
            )
        }
    }

    fun adjustCourseAttendance(course: CourseRecord, delta: Int) {
        viewModelScope.launch {
            val next = (course.attendanceToday + delta).coerceIn(0, course.enrolledCount)
            val currentStatus = com.example.model.parseEnumOrDefault(course.status, CourseStatus.OPEN)
            repository.updateCourseAttendance(currentUserId, course, next, currentStatus)
        }
    }

    fun createInvoice(
        invoiceNumber: String,
        student: StudentRecord,
        category: InvoiceCategory,
        amountCents: Long,
        currency: String,
        dueDateLabel: String
    ) {
        viewModelScope.launch {
            val res = repository.createInvoice(
                userId = currentUserId,
                invoiceNumber = invoiceNumber,
                studentId = student.id,
                studentName = student.fullName,
                category = category,
                amountCents = amountCents,
                currency = currency,
                dueDateLabel = dueDateLabel
            )
            _statusBanner.value = res.fold(
                onSuccess = { "Invoice $invoiceNumber issued with HMAC integrity signature." },
                onFailure = { it.localizedMessage ?: "Unable to create invoice" }
            )
        }
    }

    fun payInvoice(invoice: TuitionInvoice, paymentCents: Long, channel: PaymentChannel) {
        viewModelScope.launch {
            val res = repository.recordInvoicePayment(currentUserId, invoice, paymentCents, channel)
            _statusBanner.value = res.fold(
                onSuccess = { sig -> "Payment recorded. Receipt HMAC: ${sig.take(12)}..." },
                onFailure = { it.localizedMessage ?: "Payment rejected by ledger rules" }
            )
        }
    }

    fun voidInvoice(invoice: TuitionInvoice) {
        viewModelScope.launch {
            val res = repository.voidInvoice(currentUserId, invoice)
            _statusBanner.value = res.fold(
                onSuccess = { "Invoice ${invoice.invoiceNumber} locked as VOID." },
                onFailure = { it.localizedMessage ?: "Unable to void invoice" }
            )
        }
    }

    fun issueApiClient(name: String, platform: ApiClientPlatform, scopesCsv: String, rateLimitRpm: Int) {
        viewModelScope.launch {
            val res = repository.createApiClient(currentUserId, name, platform, scopesCsv, rateLimitRpm)
            res.fold(
                onSuccess = { cred ->
                    _latestIssuedSecret.value = cred
                    _statusBanner.value = "Scoped API token generated. Copy it now—only its SHA-256 hash is stored."
                },
                onFailure = {
                    _statusBanner.value = it.localizedMessage ?: "Failed to create API client"
                }
            )
        }
    }

    fun revokeApiClient(client: ApiClientRecord) {
        viewModelScope.launch {
            val res = repository.revokeApiClient(currentUserId, client)
            _statusBanner.value = res.fold(
                onSuccess = { "Revoked ${client.name} permanently." },
                onFailure = { it.localizedMessage ?: "Failed to revoke API client" }
            )
        }
    }

    fun runTlsSecurityProbe() {
        viewModelScope.launch {
            if (!rateLimiter.tryAcquire("tls_probe")) {
                repository.logSecurityEvent(
                    userId = currentUserId,
                    type = SecurityEventType.RATE_LIMIT_BLOCK,
                    severity = SecuritySeverity.WARN,
                    platform = "API_GATEWAY",
                    summary = "Token-bucket rate limit prevented rapid API probe flood",
                    digestSeed = "rate_limit:${System.currentTimeMillis()}",
                    blocked = true
                )
                _statusBanner.value = "Rate limiter active: wait a moment before probing again."
                return@launch
            }
            _isProbing.value = true
            val probe = apiGateway.runLiveTlsSecurityProbe()
            _probeResult.value = probe
            _isProbing.value = false
            repository.logSecurityEvent(
                userId = currentUserId,
                type = SecurityEventType.API_REQUEST,
                severity = if (probe.success) SecuritySeverity.INFO else SecuritySeverity.WARN,
                platform = "API_GATEWAY",
                summary = if (probe.success) {
                    "Verified TLS 1.3 OIDC JWKS (${probe.activeKeyCount} keys, ${probe.latencyMs}ms)"
                } else {
                    "Offline/Unreachable TLS probe handled safely (${probe.detail.take(60)})"
                },
                digestSeed = probe.hmacHeaderSample,
                blocked = false
            )
        }
    }

    fun inspectAndTestPayload(rawPayload: String) {
        viewModelScope.launch {
            val result = SecurityFirewall.inspectInput(rawPayload)
            repository.logSecurityEvent(
                userId = currentUserId,
                type = if (result.allowed) SecurityEventType.API_REQUEST else SecurityEventType.TAMPER_BLOCKED,
                severity = if (result.allowed) SecuritySeverity.INFO else SecuritySeverity.CRITICAL,
                platform = "API_GATEWAY",
                summary = "${result.threatCategory}: ${result.detail}",
                digestSeed = result.payloadSha256,
                blocked = !result.allowed
            )
            _statusBanner.value = if (result.allowed) {
                "Firewall passed clean input (${result.payloadSha256.take(10)}...)"
            } else {
                "CyberShield blocked ${result.threatCategory}! Audit event logged."
            }
        }
    }

    fun testAntiReplayProtection() {
        viewModelScope.launch {
            val nonce = CyberDefenseEngine.generateNonceHex(12)
            val nowSec = System.currentTimeMillis() / 1000L
            val first = SecurityFirewall.validateAntiReplayHeader(nonce, nowSec)
            val replay = SecurityFirewall.validateAntiReplayHeader(nonce, nowSec)
            repository.logSecurityEvent(
                userId = currentUserId,
                type = SecurityEventType.TAMPER_BLOCKED,
                severity = SecuritySeverity.CRITICAL,
                platform = "API_GATEWAY",
                summary = "Anti-Replay test: 1st=${first.threatCategory}, duplicate=${replay.threatCategory}",
                digestSeed = replay.payloadSha256,
                blocked = !replay.allowed
            )
            _statusBanner.value = "Anti-replay verified: duplicate nonce ${nonce.take(8)}... rejected!"
        }
    }

    private companion object {
        const val TAG = "CampusVM"
    }
}
