package com.example.privatespace

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object VaultStore {

    private const val KEY_ALIAS = "PrivateSpaceVaultKey"
    private const val PREFS = "private_space_vault"
    private const val NOTE_KEY = "encrypted_note"

    private fun getKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .build()

        generator.init(spec)
        return generator.generateKey()
    }

    fun saveNote(context: Context, note: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())

        val encrypted = cipher.doFinal(note.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv

        val combined = iv + encrypted

        context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).edit()
            .putString(
                NOTE_KEY,
                Base64.encodeToString(combined, Base64.NO_WRAP)
            )
            .apply()
    }

    fun loadNote(context: Context): String {
        val saved = context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).getString(NOTE_KEY, null) ?: return ""

        return try {
            val combined = Base64.decode(saved, Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getKey(),
                GCMParameterSpec(128, iv)
            )

            String(
                cipher.doFinal(encrypted),
                Charsets.UTF_8
            )
        } catch (_: Exception) {
            ""
        }
    }
}
