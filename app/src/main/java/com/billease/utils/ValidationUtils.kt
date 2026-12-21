package com.billease.utils

/**
 * Real-world validation for Indian GSTIN numbers and strong passwords.
 */
object ValidationUtils {

    private val GSTIN_REGEX = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")
    private const val GSTIN_CHARSET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    /**
     * Validates a 15-character Indian GSTIN using:
     * 1. Valid state code (01-38, 97, 99)
     * 2. Official PAN + Entity + 'Z' + Checksum pattern
     * 3. Official GSTIN mod-36 checksum algorithm
     *
     * Returns null if valid, or a user-friendly error message if invalid.
     */
    fun validateGstin(rawGstin: String): String? {
        val gstin = rawGstin.trim().uppercase()
        if (gstin.length != 15) {
            return "GSTIN must be exactly 15 characters."
        }
        if (!GSTIN_REGEX.matches(gstin)) {
            return "Invalid GSTIN format (e.g. 27AABCU9603R1ZM)."
        }

        val stateCode = gstin.substring(0, 2).toIntOrNull() ?: 0
        val validState = (stateCode in 1..38) || stateCode == 97 || stateCode == 99
        if (!validState) {
            return "Invalid state code in GSTIN ($stateCode)."
        }

        if (!hasValidGstinChecksum(gstin)) {
            return "Invalid GSTIN checksum. Please check your GST number."
        }

        return null
    }

    private fun hasValidGstinChecksum(gstin: String): Boolean {
        var sum = 0
        for (i in 0 until 14) {
            val codePoint = GSTIN_CHARSET.indexOf(gstin[i])
            if (codePoint < 0) return false
            val factor = if (i % 2 == 0) 1 else 2
            val product = codePoint * factor
            sum += (product / 36) + (product % 36)
        }
        val checkCodePoint = (36 - (sum % 36)) % 36
        val expectedChar = GSTIN_CHARSET[checkCodePoint]
        return gstin[14] == expectedChar
    }

    /**
     * Enforces strong password rules:
     * - Minimum 8 characters
     * - At least 1 uppercase letter
     * - At least 1 digit
     * - At least 1 special character
     *
     * Returns null if valid, or a clear error message if invalid.
     */
    fun validatePassword(password: String): String? {
        if (password.length < 8) {
            return "Password must be at least 8 characters long."
        }
        if (!password.any { it.isUpperCase() }) {
            return "Password must include at least 1 uppercase letter (A-Z)."
        }
        if (!password.any { it.isDigit() }) {
            return "Password must include at least 1 number (0-9)."
        }
        if (!password.any { !it.isLetterOrDigit() }) {
            return "Password must include at least 1 special character (e.g. @, #, !, $)."
        }
        return null
    }
}
