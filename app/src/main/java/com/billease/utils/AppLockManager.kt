package com.billease.utils

import android.content.Context

/**
 * Simple 4-digit App Lock PIN manager backed by SharedPreferences.
 */
class AppLockManager(context: Context) {

    private val prefs = context.getSharedPreferences("billease_security", Context.MODE_PRIVATE)

    val isPinEnabled: Boolean
        get() = !prefs.getString(KEY_PIN, null).isNullOrBlank()

    fun setPin(pin: String) {
        require(pin.length == 4 && pin.all(Char::isDigit)) { "PIN must be exactly 4 digits" }
        prefs.edit().putString(KEY_PIN, pin).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_PIN, null) ?: return true
        return saved == pin
    }

    fun clearPin() {
        prefs.edit().remove(KEY_PIN).apply()
    }

    private companion object {
        const val KEY_PIN = "app_lock_pin"
    }
}
