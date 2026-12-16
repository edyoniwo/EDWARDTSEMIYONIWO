package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ApiClientPlatform
import com.example.model.ApiClientRecord
import com.example.model.ApiClientStatus
import com.example.model.CampusRole
import com.example.model.CourseRecord
import com.example.model.CourseStatus
import com.example.model.DevicePlatform
import com.example.model.EnrollmentStatus
import com.example.model.InvoiceCategory
import com.example.model.InvoiceStatus
import com.example.model.PaymentChannel
import com.example.model.ProgramLevel
import com.example.model.SecurityEventRecord
import com.example.model.SecurityEventType
import com.example.model.SecurityPosture
import com.example.model.SecuritySeverity
import com.example.model.StudentRecord
import com.example.model.TuitionInvoice
import com.example.model.UserProfile
import com.example.security.CyberDefenseEngine
import com.example.security.IssuedApiCredential
import com.example.security.SecurityFirewall
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CampusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(dbId)
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                instance.firestoreSettings = settings
            }
            return instance
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun assertFirewallClean(vararg fields: String) {
        for (value in fields) {
            val result = SecurityFirewall.inspectInput(value)
            require(result.allowed) { "${result.threatCategory}: ${result.detail}" }
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeStudents(userId: String): Flow<List<StudentRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/students"
        emitAll(
            db.collection("users").document(userId).collection("students")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(StudentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeCourses(userId: String): Flow<List<CourseRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/courses"
        emitAll(
            db.collection("users").document(userId).collection("courses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(CourseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeInvoices(userId: String): Flow<List<TuitionInvoice>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/invoices"
        emitAll(
            db.collection("users").document(userId).collection("invoices")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(TuitionInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeApiClients(userId: String): Flow<List<ApiClientRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/api_clients"
        emitAll(
            db.collection("users").document(userId).collection("api_clients")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(ApiClientRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSecurityEvents(userId: String): Flow<List<SecurityEventRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/security_events"
        emitAll(
            db.collection("users").document(userId).collection("security_events")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(SecurityEventRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureUserProfile(userId: String, displayName: String?, email: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (displayName?.takeIf { it.isNotBlank() } ?: "Campus Operator").take(80)
                val safeEmail = (email?.takeIf { it.contains("@") } ?: "operator@campuscore.edu").take(160)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "institutionName" to "CampusCore International Academy",
                    "role" to CampusRole.ADMIN.name,
                    "securityPosture" to SecurityPosture.ENFORCED.name,
                    "flagSecureEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                appendSecurityEventInternal(
                    uid = uid,
                    type = SecurityEventType.AUTH_VERIFIED,
                    severity = SecuritySeverity.INFO,
                    platform = "ANDROID",
                    summary = "Verified Google OIDC session initialized for $safeEmail",
                    digestSeed = "$uid:$safeEmail",
                    blocked = false
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSecuritySettings(
        userId: String,
        institutionName: String,
        securityPosture: SecurityPosture,
        flagSecureEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val trimmedInst = institutionName.trim()
            require(trimmedInst.length in 2..100) { "Institution name must be 2–100 characters" }
            assertFirewallClean(trimmedInst)
            db.collection("users").document(uid).update(
                mapOf(
                    "institutionName" to trimmedInst,
                    "securityPosture" to securityPosture.name,
                    "flagSecureEnabled" to flagSecureEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudent(
        userId: String,
        studentCode: String,
        fullName: String,
        department: String,
        programLevel: ProgramLevel,
        gpa: Double,
        attendanceRate: Int,
        enrollmentStatus: EnrollmentStatus,
        advisorName: String,
        devicePlatform: DevicePlatform
    ): Result<Unit> {
        var path = "users/$userId/students"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val code = studentCode.trim()
            val name = fullName.trim()
            val dept = department.trim()
            val advisor = advisorName.trim()
            require(code.length in 3..32) { "Student code must be 3–32 characters" }
            require(name.length in 2..80) { "Student name must be 2–80 characters" }
            require(dept.length in 2..60) { "Department must be 2–60 characters" }
            require(advisor.length in 2..80) { "Advisor name must be 2–80 characters" }
            require(gpa in 0.0..4.0) { "GPA must be between 0.0 and 4.0" }
            require(attendanceRate in 0..100) { "Attendance must be 0–100%" }
            assertFirewallClean(code, name, dept, advisor)

            val docRef = db.collection("users").document(uid).collection("students").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "studentCode" to code,
                    "fullName" to name,
                    "department" to dept,
                    "programLevel" to programLevel.name,
                    "gpa" to gpa,
                    "attendanceRate" to attendanceRate,
                    "enrollmentStatus" to enrollmentStatus.name,
                    "advisorName" to advisor,
                    "devicePlatform" to devicePlatform.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentProgress(
        userId: String,
        studentId: String,
        gpa: Double,
        attendanceRate: Int,
        enrollmentStatus: EnrollmentStatus
    ): Result<Unit> {
        val path = "users/$userId/students/$studentId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(studentId.isNotBlank()) { "Student ID required" }
            require(gpa in 0.0..4.0) { "GPA must be 0.0–4.0" }
            require(attendanceRate in 0..100) { "Attendance must be 0–100%" }
            db.collection("users").document(uid).collection("students").document(studentId)
                .update(
                    mapOf(
                        "gpa" to gpa,
                        "attendanceRate" to attendanceRate,
                        "enrollmentStatus" to enrollmentStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(userId: String, studentId: String): Result<Unit> {
        val path = "users/$userId/students/$studentId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).collection("students").document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addCourse(
        userId: String,
        courseCode: String,
        title: String,
        instructor: String,
        scheduleSlot: String,
        room: String,
        enrolledCount: Int,
        capacity: Int,
        status: CourseStatus
    ): Result<Unit> {
        var path = "users/$userId/courses"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val code = courseCode.trim()
            val cTitle = title.trim()
            val inst = instructor.trim()
            val slot = scheduleSlot.trim()
            val rm = room.trim()
            require(code.length in 2..24) { "Course code must be 2–24 chars" }
            require(cTitle.length in 2..100) { "Course title must be 2–100 chars" }
            require(inst.length in 2..80) { "Instructor must be 2–80 chars" }
            require(slot.length in 2..60) { "Schedule slot must be 2–60 chars" }
            require(rm.length in 1..40) { "Room must be 1–40 chars" }
            require(capacity in 1..1000) { "Capacity must be 1–1000" }
            require(enrolledCount in 0..capacity) { "Enrolled count cannot exceed capacity" }
            assertFirewallClean(code, cTitle, inst, slot, rm)

            val docRef = db.collection("users").document(uid).collection("courses").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "courseCode" to code,
                    "title" to cTitle,
                    "instructor" to inst,
                    "scheduleSlot" to slot,
                    "room" to rm,
                    "enrolledCount" to enrolledCount,
                    "capacity" to capacity,
                    "attendanceToday" to enrolledCount,
                    "status" to status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCourseAttendance(
        userId: String,
        course: CourseRecord,
        newAttendanceToday: Int,
        newStatus: CourseStatus
    ): Result<Unit> {
        val path = "users/$userId/courses/${course.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val bounded = newAttendanceToday.coerceIn(0, course.enrolledCount)
            db.collection("users").document(uid).collection("courses").document(course.id)
                .update(
                    mapOf(
                        "attendanceToday" to bounded,
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createInvoice(
        userId: String,
        invoiceNumber: String,
        studentId: String,
        studentName: String,
        category: InvoiceCategory,
        amountCents: Long,
        currency: String,
        dueDateLabel: String
    ): Result<Unit> {
        var path = "users/$userId/invoices"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val invNum = invoiceNumber.trim()
            val stuName = studentName.trim()
            val due = dueDateLabel.trim()
            require(invNum.length in 3..32) { "Invoice number must be 3–32 chars" }
            require(studentId.isNotBlank() && studentId.length <= 128) { "Valid student reference required" }
            require(stuName.length in 2..80) { "Student name must be 2–80 chars" }
            require(amountCents in 100L..100_000_000L) { "Amount must be between $1.00 and $1,000,000" }
            require(currency in listOf("USD", "EUR", "GBP")) { "Unsupported currency" }
            require(due.length in 2..40) { "Due date label must be 2–40 chars" }
            assertFirewallClean(invNum, stuName, due)

            val initialSig = CyberDefenseEngine.signLedgerPayload("$uid:$invNum:$amountCents:0:CREATED")
            val docRef = db.collection("users").document(uid).collection("invoices").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "invoiceNumber" to invNum,
                    "studentId" to studentId,
                    "studentName" to stuName,
                    "category" to category.name,
                    "amountCents" to amountCents,
                    "paidCents" to 0L,
                    "currency" to currency,
                    "paymentChannel" to PaymentChannel.PORTAL_CHECKOUT.name,
                    "receiptSignature" to initialSig,
                    "status" to InvoiceStatus.PENDING.name,
                    "dueDateLabel" to due,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordInvoicePayment(
        userId: String,
        invoice: TuitionInvoice,
        paymentCents: Long,
        channel: PaymentChannel
    ): Result<String> {
        val path = "users/$userId/invoices/${invoice.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(invoice.status != InvoiceStatus.PAID.name && invoice.status != InvoiceStatus.VOID.name) {
                "Invoice is already locked in terminal state (${invoice.status})."
            }
            require(paymentCents > 0L) { "Payment amount must be greater than zero." }
            val newPaid = (invoice.paidCents + paymentCents).coerceAtMost(invoice.amountCents)
            val newStatus = if (newPaid >= invoice.amountCents) InvoiceStatus.PAID else InvoiceStatus.PARTIAL
            val signature = CyberDefenseEngine.signLedgerPayload(
                "$uid:${invoice.invoiceNumber}:${invoice.studentId}:$newPaid:${channel.name}:${newStatus.name}"
            )
            db.collection("users").document(uid).collection("invoices").document(invoice.id)
                .update(
                    mapOf(
                        "paidCents" to newPaid,
                        "paymentChannel" to channel.name,
                        "receiptSignature" to signature,
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            appendSecurityEventInternal(
                uid = uid,
                type = SecurityEventType.HMAC_VERIFIED,
                severity = SecuritySeverity.INFO,
                platform = "ANDROID",
                summary = "Signed ${invoice.invoiceNumber} (${newStatus.label}) via ${channel.label}",
                digestSeed = signature,
                blocked = false
            )
            Result.success(signature)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun voidInvoice(userId: String, invoice: TuitionInvoice): Result<Unit> {
        val path = "users/$userId/invoices/${invoice.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(invoice.status != InvoiceStatus.PAID.name && invoice.status != InvoiceStatus.VOID.name) {
                "Cannot void an invoice in terminal state (${invoice.status})."
            }
            val signature = CyberDefenseEngine.signLedgerPayload(
                "$uid:${invoice.invoiceNumber}:${invoice.studentId}:${invoice.paidCents}:VOID"
            )
            db.collection("users").document(uid).collection("invoices").document(invoice.id)
                .update(
                    mapOf(
                        "status" to InvoiceStatus.VOID.name,
                        "receiptSignature" to signature,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            appendSecurityEventInternal(
                uid = uid,
                type = SecurityEventType.HMAC_VERIFIED,
                severity = SecuritySeverity.WARN,
                platform = "ANDROID",
                summary = "Voided invoice ${invoice.invoiceNumber} with HMAC audit seal",
                digestSeed = signature,
                blocked = false
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createApiClient(
        userId: String,
        name: String,
        platform: ApiClientPlatform,
        scopesCsv: String,
        rateLimitRpm: Int
    ): Result<IssuedApiCredential> {
        var path = "users/$userId/api_clients"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanName = name.trim()
            val cleanScopes = scopesCsv.trim()
            require(cleanName.length in 2..60) { "Client name must be 2–60 chars" }
            require(cleanScopes.length in 3..200) { "Scopes must be 3–200 chars" }
            require(rateLimitRpm in 10..5000) { "Rate limit must be 10–5000 RPM" }
            assertFirewallClean(cleanName, cleanScopes)

            val issued = CyberDefenseEngine.generateApiCredential()
            val docRef = db.collection("users").document(uid).collection("api_clients").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "platform" to platform.name,
                    "keyPrefix" to issued.keyPrefix,
                    "keySha256" to issued.keySha256,
                    "scopesCsv" to cleanScopes,
                    "rateLimitRpm" to rateLimitRpm,
                    "status" to ApiClientStatus.ACTIVE.name,
                    "lastUsedLabel" to "Issued now",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            appendSecurityEventInternal(
                uid = uid,
                type = SecurityEventType.TOKEN_ROTATED,
                severity = SecuritySeverity.INFO,
                platform = "API_GATEWAY",
                summary = "Issued SHA-256 scoped key ${issued.keyPrefix}... for $cleanName (${platform.label})",
                digestSeed = issued.keySha256,
                blocked = false
            )
            Result.success(issued)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeApiClient(userId: String, client: ApiClientRecord): Result<Unit> {
        val path = "users/$userId/api_clients/${client.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(client.status != ApiClientStatus.REVOKED.name) { "Client is already revoked" }
            db.collection("users").document(uid).collection("api_clients").document(client.id)
                .update(
                    mapOf(
                        "status" to ApiClientStatus.REVOKED.name,
                        "lastUsedLabel" to "Revoked",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            appendSecurityEventInternal(
                uid = uid,
                type = SecurityEventType.TOKEN_ROTATED,
                severity = SecuritySeverity.WARN,
                platform = "API_GATEWAY",
                summary = "Permanently revoked API client ${client.name} (${client.keyPrefix}...)",
                digestSeed = client.keySha256,
                blocked = false
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logSecurityEvent(
        userId: String,
        type: SecurityEventType,
        severity: SecuritySeverity,
        platform: String,
        summary: String,
        digestSeed: String,
        blocked: Boolean
    ): Result<Unit> {
        val path = "users/$userId/security_events"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            appendSecurityEventInternal(uid, type, severity, platform, summary, digestSeed, blocked)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendSecurityEventInternal(
        uid: String,
        type: SecurityEventType,
        severity: SecuritySeverity,
        platform: String,
        summary: String,
        digestSeed: String,
        blocked: Boolean
    ) {
        val safeSummary = summary.trim().take(200).ifBlank { "Security telemetry event" }
        val safePlatform = if (platform in listOf("ANDROID", "IOS", "API_GATEWAY")) platform else "ANDROID"
        val digest = if (digestSeed.matches(Regex("^[a-fA-F0-9]{64}$"))) {
            digestSeed.lowercase()
        } else {
            CyberDefenseEngine.sha256Hex(digestSeed)
        }
        db.collection("users").document(uid).collection("security_events").document()
            .set(
                mapOf(
                    "userId" to uid,
                    "eventType" to type.name,
                    "severity" to severity.name,
                    "sourcePlatform" to safePlatform,
                    "summary" to safeSummary,
                    "payloadDigest" to digest,
                    "blocked" to blocked,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun seedCampusStarterData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val existingStudents = db.collection("users").document(uid).collection("students").limit(1).get().await()
            if (!existingStudents.isEmpty) {
                return Result.success(Unit)
            }
            val batch = db.batch()

            val stu1 = db.collection("users").document(uid).collection("students").document("stu_demo_01")
            val stu2 = db.collection("users").document(uid).collection("students").document("stu_demo_02")
            val stu3 = db.collection("users").document(uid).collection("students").document("stu_demo_03")

            batch.set(stu1, mapOf(
                "userId" to uid,
                "studentCode" to "STU-2026-101",
                "fullName" to "Amara Okafor",
                "department" to "Cybersecurity & AI",
                "programLevel" to ProgramLevel.GRADUATE.name,
                "gpa" to 3.94,
                "attendanceRate" to 98,
                "enrollmentStatus" to EnrollmentStatus.HONORS.name,
                "advisorName" to "Dr. E. T. Yoniwo",
                "devicePlatform" to DevicePlatform.CROSS_PLATFORM.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            batch.set(stu2, mapOf(
                "userId" to uid,
                "studentCode" to "STU-2026-102",
                "fullName" to "Liam Chen",
                "department" to "Software Engineering",
                "programLevel" to ProgramLevel.UNDERGRAD.name,
                "gpa" to 3.72,
                "attendanceRate" to 94,
                "enrollmentStatus" to EnrollmentStatus.ACTIVE.name,
                "advisorName" to "Prof. Elena Rostova",
                "devicePlatform" to DevicePlatform.IOS.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            batch.set(stu3, mapOf(
                "userId" to uid,
                "studentCode" to "STU-2026-103",
                "fullName" to "Sofia Alvarez",
                "department" to "Applied Mathematics",
                "programLevel" to ProgramLevel.UNDERGRAD.name,
                "gpa" to 3.85,
                "attendanceRate" to 97,
                "enrollmentStatus" to EnrollmentStatus.HONORS.name,
                "advisorName" to "Prof. Alan Sato",
                "devicePlatform" to DevicePlatform.ANDROID.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            val crs1 = db.collection("users").document(uid).collection("courses").document("crs_demo_01")
            val crs2 = db.collection("users").document(uid).collection("courses").document("crs_demo_02")
            batch.set(crs1, mapOf(
                "userId" to uid,
                "courseCode" to "SEC-410",
                "title" to "Zero-Trust Cloud Architecture",
                "instructor" to "Dr. Edward Yoniwo",
                "scheduleSlot" to "Mon / Wed 09:00",
                "room" to "CYBER-101",
                "enrolledCount" to 44,
                "capacity" to 48,
                "attendanceToday" to 43,
                "status" to CourseStatus.IN_SESSION.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            batch.set(crs2, mapOf(
                "userId" to uid,
                "courseCode" to "MOB-320",
                "title" to "Cross-Platform Mobile Systems (Android & iOS)",
                "instructor" to "Prof. Priya Nair",
                "scheduleSlot" to "Tue / Thu 11:30",
                "room" to "ENG-204",
                "enrolledCount" to 36,
                "capacity" to 40,
                "attendanceToday" to 34,
                "status" to CourseStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            val inv1 = db.collection("users").document(uid).collection("invoices").document("inv_demo_01")
            val inv2 = db.collection("users").document(uid).collection("invoices").document("inv_demo_02")
            batch.set(inv1, mapOf(
                "userId" to uid,
                "invoiceNumber" to "INV-2026-4401",
                "studentId" to "stu_demo_01",
                "studentName" to "Amara Okafor",
                "category" to InvoiceCategory.TUITION.name,
                "amountCents" to 480000L,
                "paidCents" to 240000L,
                "currency" to "USD",
                "paymentChannel" to PaymentChannel.CARD_TOKEN.name,
                "receiptSignature" to CyberDefenseEngine.signLedgerPayload("$uid:INV-2026-4401:240000"),
                "status" to InvoiceStatus.PARTIAL.name,
                "dueDateLabel" to "2026-10-30",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            batch.set(inv2, mapOf(
                "userId" to uid,
                "invoiceNumber" to "INV-2026-4402",
                "studentId" to "stu_demo_02",
                "studentName" to "Liam Chen",
                "category" to InvoiceCategory.LAB_FEE.name,
                "amountCents" to 75000L,
                "paidCents" to 0L,
                "currency" to "USD",
                "paymentChannel" to PaymentChannel.PORTAL_CHECKOUT.name,
                "receiptSignature" to CyberDefenseEngine.signLedgerPayload("$uid:INV-2026-4402:0"),
                "status" to InvoiceStatus.PENDING.name,
                "dueDateLabel" to "2026-11-10",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            val api1 = db.collection("users").document(uid).collection("api_clients").document("api_demo_ios")
            val iosCred = CyberDefenseEngine.generateApiCredential()
            batch.set(api1, mapOf(
                "userId" to uid,
                "name" to "CampusCore iOS SwiftUI Client",
                "platform" to ApiClientPlatform.IOS_SWIFT.name,
                "keyPrefix" to iosCred.keyPrefix,
                "keySha256" to iosCred.keySha256,
                "scopesCsv" to "students:read,courses:read,invoices:read",
                "rateLimitRpm" to 1200,
                "status" to ApiClientStatus.ACTIVE.name,
                "lastUsedLabel" to "Synced",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))

            batch.commit().await()

            appendSecurityEventInternal(
                uid = uid,
                type = SecurityEventType.HMAC_VERIFIED,
                severity = SecuritySeverity.INFO,
                platform = "ANDROID",
                summary = "Provisioned starter campus workspace & cross-platform iOS API client",
                digestSeed = iosCred.keySha256,
                blocked = false
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
