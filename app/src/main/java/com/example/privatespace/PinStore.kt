package com.example.privatespace

import android.content.Context
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinStore {

    private const val PREFS = "private_space_security"
    private const val SALT = "pin_salt"
    private const val HASH = "pin_hash"

    fun hasPin(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .contains(HASH)
    }

    fun savePin(context: Context, pin: String) {
        require(pin.length in 4..12 && pin.all { it.isDigit() })

        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val hash = hashPin(pin, salt)

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(SALT, salt.joinToString("") { "%02x".format(it) })
            .putString(HASH, hash)
            .apply()
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saltText = prefs.getString(SALT, null) ?: return false
        val savedHash = prefs.getString(HASH, null) ?: return false

        return try {
            val salt = saltText.chunked(2)
                .map { it.toInt(16).toByte() }
                .toByteArray()

            val enteredHash = hashPin(pin, salt)
            java.security.MessageDigest.isEqual(
                enteredHash.toByteArray(),
                savedHash.toByteArray()
            )
        } catch (_: Exception) {
            false
        }
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120000, 256)
        return try {
            val bytes = SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded

            bytes.joinToString("") { "%02x".format(it) }
        } finally {
            spec.clearPassword()
        }
    }
}
