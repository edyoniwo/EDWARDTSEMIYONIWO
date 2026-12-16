package com.example

import com.example.model.CourseStatus
import com.example.model.InvoiceStatus
import com.example.model.TuitionInvoice
import com.example.model.formatCurrencyCents
import com.example.model.parseEnumOrDefault
import com.example.security.CyberDefenseEngine
import com.example.security.SecurityFirewall
import com.example.security.TokenBucketRateLimiter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusDefenseAndModelsTest {

    @Test
    fun `firewall blocks SQL injection, NoSQL operators, XSS, and path traversal`() {
        assertFalse(SecurityFirewall.inspectInput("SELECT * FROM users UNION SELECT password FROM admin").allowed)
        assertFalse(SecurityFirewall.inspectInput("{\"gpa\": {\"\$gt\": 0}}").allowed)
        assertFalse(SecurityFirewall.inspectInput("<script>alert('xss')</script>").allowed)
        assertFalse(SecurityFirewall.inspectInput("../../etc/passwd").allowed)
        assertFalse(SecurityFirewall.inspectInput("A".repeat(5000)).allowed)

        val clean = SecurityFirewall.inspectInput("Tuition Invoice INV-2026-101 for Fall Semester")
        assertTrue(clean.allowed)
        assertEquals("CLEAN", clean.threatCategory)
    }

    @Test
    fun `anti-replay guard rejects stale timestamps, weak nonces, and duplicate nonces`() {
        val now = 1_750_000_000L
        val nonce = CyberDefenseEngine.generateNonceHex(16)
        assertTrue(SecurityFirewall.validateAntiReplayHeader(nonce, now, now).allowed)
        // Replayed nonce must be blocked
        val duplicate = SecurityFirewall.validateAntiReplayHeader(nonce, now + 5, now + 5)
        assertFalse(duplicate.allowed)
        assertEquals("REPLAY_DUPLICATE_NONCE", duplicate.threatCategory)

        // Stale timestamp outside 300s window must be blocked
        val freshNonce = CyberDefenseEngine.generateNonceHex(16)
        val stale = SecurityFirewall.validateAntiReplayHeader(freshNonce, now - 400L, now)
        assertFalse(stale.allowed)
        assertEquals("REPLAY_EXPIRED_WINDOW", stale.threatCategory)

        // Weak nonce must be rejected
        assertFalse(SecurityFirewall.validateAntiReplayHeader("short", now, now).allowed)
    }

    @Test
    fun `token bucket rate limiter enforces burst cap`() {
        val limiter = TokenBucketRateLimiter(maxTokens = 3, refillWindowMs = 60_000L)
        assertTrue(limiter.tryAcquire("ios_client", nowMs = 1000L))
        assertTrue(limiter.tryAcquire("ios_client", nowMs = 2000L))
        assertTrue(limiter.tryAcquire("ios_client", nowMs = 3000L))
        assertFalse(limiter.tryAcquire("ios_client", nowMs = 4000L))
        assertEquals(0, limiter.remainingQuota("ios_client", nowMs = 4000L))
        // After window elapses, tokens refill
        assertTrue(limiter.tryAcquire("ios_client", nowMs = 65_000L))
    }

    @Test
    fun `api credential generator hashes secret and never stores raw token in hash`() {
        val cred = CyberDefenseEngine.generateApiCredential()
        assertTrue(cred.rawSecretOnce.startsWith("cc_live_"))
        assertEquals(14, cred.keyPrefix.length)
        assertEquals(64, cred.keySha256.length)
        assertNotEquals(cred.rawSecretOnce, cred.keySha256)
        assertEquals(cred.keySha256, CyberDefenseEngine.sha256Hex(cred.rawSecretOnce))
    }

    @Test
    fun `hmac receipt signing produces deterministic 64-char hex digest`() {
        val sig1 = CyberDefenseEngine.signLedgerPayload("INV-101|STU-1|425000|USD")
        val sig2 = CyberDefenseEngine.signLedgerPayload("INV-101|STU-1|425000|USD")
        assertEquals(64, sig1.length)
        assertEquals(sig1, sig2)
    }

    @Test
    fun `models format currency and compute invoice balance safely`() {
        val invoice = TuitionInvoice(amountCents = 425_000L, paidCents = 150_000L, status = InvoiceStatus.PARTIAL.name)
        assertEquals(275_000L, invoice.balanceCents)
        assertEquals("$4,250.00", formatCurrencyCents(425_000L, "USD"))
        assertEquals(CourseStatus.IN_SESSION, parseEnumOrDefault("IN_SESSION", CourseStatus.OPEN))
        assertEquals(CourseStatus.OPEN, parseEnumOrDefault("UNKNOWN_VALUE", CourseStatus.OPEN))
    }
}
