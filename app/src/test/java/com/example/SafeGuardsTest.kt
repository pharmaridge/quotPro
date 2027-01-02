// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.util.SafeGuards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeGuardsTest {

    @Test
    fun sanitizePlainText_stripsControlCharsAndCapsLength() {
        val out = SafeGuards.sanitizePlainText("Hello\u0000\u0007\nWorld" + "x".repeat(200), maxLength = 20)
        assertEquals(20, out.length)
        assertTrue(out.startsWith("Hello World"))
    }

    @Test
    fun sanitizeWhatsAppDigits_normalizesLocalNigerianNumbers() {
        assertEquals("2347043979846", SafeGuards.sanitizeWhatsAppDigits("0704-397-9846"))
        assertEquals("2347043979846", SafeGuards.sanitizeWhatsAppDigits("+234 704 397 9846"))
        assertEquals("2348012345678", SafeGuards.sanitizeWhatsAppDigits("8012345678"))
        assertEquals("", SafeGuards.sanitizeWhatsAppDigits("not-a-phone"))
    }

    @Test
    fun buildSafeWhatsAppUrl_encodesMessageAndRejectsInvalidPhone() {
        val url = SafeGuards.buildSafeWhatsAppUrl("07043979846", "Hello SiteSabi & Admin")
        assertNotNull(url)
        assertTrue(url!!.startsWith("https://wa.me/2347043979846?text="))
        assertNull(SafeGuards.buildSafeWhatsAppUrl("123", "hi"))
    }

    @Test
    fun buildSafeTelUri_blocksScriptAndEmptyInputs() {
        assertEquals("tel:+2347019923947", SafeGuards.buildSafeTelUri("+234 701 992 3947"))
        assertNull(SafeGuards.buildSafeTelUri("javascript:alert(1)"))
        assertNull(SafeGuards.buildSafeTelUri("   "))
    }

    @Test
    fun validateSafeWebUrl_allowlistsHttpAndHttpsOnly() {
        assertEquals("https://sitesabi.com/about", SafeGuards.validateSafeWebUrl(" https://sitesabi.com/about "))
        assertEquals("http://example.com", SafeGuards.validateSafeWebUrl("http://example.com"))
        assertNull(SafeGuards.validateSafeWebUrl("javascript:alert(1)"))
        assertNull(SafeGuards.validateSafeWebUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(SafeGuards.validateSafeWebUrl("file:///etc/passwd"))
        assertNull(SafeGuards.validateSafeWebUrl("intent://evil/#Intent;end"))
        assertNull(SafeGuards.validateSafeWebUrl("https://"))
    }

    @Test
    fun parseNonNegativeFinite_handlesCommasAndRejectsNegativesOrNaN() {
        assertEquals(12500.5, SafeGuards.parseNonNegativeFinite("12,500.50")!!, 0.001)
        assertNull(SafeGuards.parseNonNegativeFinite("-50"))
        assertNull(SafeGuards.parseNonNegativeFinite("NaN"))
        assertNull(SafeGuards.parseNonNegativeFinite("Infinity"))
        assertNull(SafeGuards.parseNonNegativeFinite("999999999999999"))
    }

    @Test
    fun sanitizeFilename_preventsPathTraversal() {
        val out = SafeGuards.sanitizeFilename("../../etc/passwd?.pdf")
        assertTrue(!out.contains(".."))
        assertTrue(!out.contains("/"))
        assertTrue(!out.contains("\\"))
        assertEquals("sitesabi-export", SafeGuards.sanitizeFilename("///..."))
    }

    @Test
    fun friendlyOperationalError_redactsSecretsAndSqlInternals() {
        val fallback = "Unable to complete request."
        assertEquals(fallback, SafeGuards.friendlyOperationalError("JWT eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9", fallback))
        assertEquals(fallback, SafeGuards.friendlyOperationalError("ERROR: service_role key rejected", fallback))
        assertEquals(fallback, SafeGuards.friendlyOperationalError("SQLSTATE 42501 permission denied", fallback))
        assertEquals("Network unavailable. Check your connection.", SafeGuards.friendlyOperationalError("Network unavailable. Check your connection.", fallback))
    }
}
