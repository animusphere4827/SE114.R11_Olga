package com.example.ophelia_phamrsolone.repository

import com.example.ophelia_phamrsolone.api.dto.AuthRequestDto
import com.example.ophelia_phamrsolone.api.dto.RegisterUserRequestDto
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class AuthValidationTest {
    private val repo = AuthRepository.getInstance()

    @Test fun emailMatchesBackendLimits() {
        assertEquals("food@example.com", repo.normalizeEmail("  Food@Example.COM "))
        val email = "a".repeat(242) + "@example.com"
        assertNull(repo.validate(email, "123456"))
        assertNotNull(repo.validate("x$email", "123456"))
        assertNotNull(repo.validate("food@local", "123456"))
    }

    @Test fun passwordBoundaries() {
        for (length in listOf(5, 6, 72, 73)) {
            val error = repo.validate("food@example.com", "x".repeat(length))
            assertEquals(length in 6..72, error == null)
        }
    }

    @Test fun phoneIsSentInLocalFormat() {
        assertEquals("0912345678", repo.normalizePhoneNumber("+84 912 345 678"))
        assertEquals("0912345678", repo.normalizePhoneNumber("84912345678"))
        assertEquals("02412345678", repo.normalizePhoneNumber("02412345678"))
        assertNull(repo.normalizePhoneNumber("09123"))
        assertNull(repo.normalizePhoneNumber("091234567a"))
    }

    @Test fun authenticationAndProfileUseSeparatePayloads() {
        val gson = Gson()
        val credentials = AuthRequestDto.credentials("food@example.com", " abcde ")
        val auth = gson.toJsonTree(credentials).asJsonObject
        assertEquals(setOf("email", "password"), auth.keySet())
        assertEquals(" abcde ", auth["password"].asString)
        val profile = gson.toJsonTree(RegisterUserRequestDto("Kryptchi", "0912345678")).asJsonObject
        assertEquals(setOf("name", "role", "phoneNumber"), profile.keySet())
        assertEquals("User", profile["role"].asString)
    }

    @Test fun loginUsesOnlyTheServerRole() {
        assertTrue(AuthRepository.isKnownRole("User"))
        assertFalse(AuthRepository.isOwnerRole("User"))
        assertTrue(AuthRepository.isOwnerRole("Owner"))
        assertTrue(AuthRepository.isOwnerRole("Admin"))
        assertTrue(AuthRepository.isKnownRole("owner"))
        assertFalse(AuthRepository.isKnownRole(null))
        assertFalse(AuthRepository.isKnownRole("unknown"))
    }
}
