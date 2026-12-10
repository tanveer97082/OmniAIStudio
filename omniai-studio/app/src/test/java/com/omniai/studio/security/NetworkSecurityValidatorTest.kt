package com.omniai.studio.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkSecurityValidatorTest {

    @Test
    fun httpsRemoteEndpointIsValid() {
        val result = NetworkSecurityValidator.validateEndpointUrl("https://api.example.com/v1")
        assertTrue(result.isValid)
        assertEquals("https://api.example.com/v1", result.normalizedUrl)
    }

    @Test
    fun httpLocalhostIsAllowed() {
        assertTrue(NetworkSecurityValidator.validateEndpointUrl("http://localhost:8080/v1").isValid)
    }

    @Test
    fun httpLoopbackIpIsAllowed() {
        assertTrue(NetworkSecurityValidator.validateEndpointUrl("http://127.0.0.1:11434").isValid)
    }

    @Test
    fun httpRemoteHostIsRejected() {
        val result = NetworkSecurityValidator.validateEndpointUrl("http://api.example.com/v1")
        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun unsupportedSchemeIsRejected() {
        assertFalse(NetworkSecurityValidator.validateEndpointUrl("ftp://example.com/file").isValid)
    }

    @Test
    fun emptyUrlIsRejected() {
        assertFalse(NetworkSecurityValidator.validateEndpointUrl("   ").isValid)
    }

    @Test
    fun malformedUrlIsRejected() {
        assertFalse(NetworkSecurityValidator.validateEndpointUrl("https://[invalid").isValid)
    }

    @Test
    fun missingHostIsRejected() {
        assertFalse(NetworkSecurityValidator.validateEndpointUrl("https://").isValid)
    }

    @Test
    fun trailingSlashIsNormalizedAway() {
        val result = NetworkSecurityValidator.validateEndpointUrl("https://api.example.com/v1/")
        assertTrue(result.isValid)
        assertEquals("https://api.example.com/v1", result.normalizedUrl)
    }

    @Test
    fun schemeComparisonIsCaseInsensitive() {
        assertTrue(NetworkSecurityValidator.validateEndpointUrl("HTTPS://api.example.com").isValid)
    }
}
