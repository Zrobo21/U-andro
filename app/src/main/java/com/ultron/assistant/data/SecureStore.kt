package com.ultron.assistant.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val ALIAS = "ultron_api_key"
private const val TRANSFORM = "AES/GCM/NoPadding"
const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

/** Keeps the API key encrypted with a key that never leaves Android Keystore. */
class SecureStore(context: Context) {
    private val prefs = context.getSharedPreferences("ultron", Context.MODE_PRIVATE)

    var model: String
        get() = prefs.getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) = prefs.edit().putString("model", value).apply()

    var voiceReply: Boolean
        get() = prefs.getBoolean("voice_reply", true)
        set(value) = prefs.edit().putBoolean("voice_reply", value).apply()

    var speechLanguage: String
        get() = prefs.getString("speech_language", "bn-BD") ?: "bn-BD"
        set(value) = prefs.edit().putString("speech_language", value).apply()

    var shortcut: Boolean
        get() = prefs.getBoolean("shortcut", false)
        set(value) = prefs.edit().putBoolean("shortcut", value).apply()

    var appLock: Boolean
        get() = prefs.getBoolean("app_lock", false)
        set(value) = prefs.edit().putBoolean("app_lock", value).apply()

    var session: Long
        get() = prefs.getLong("session", 1L)
        set(value) = prefs.edit().putLong("session", value).apply()

    fun saveApiKey(apiKey: String) {
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val encrypted = cipher.doFinal(apiKey.toByteArray())
        prefs.edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun apiKey(): String? = runCatching {
        val iv = Base64.decode(prefs.getString("iv", null), Base64.NO_WRAP)
        val data = Base64.decode(prefs.getString("data", null), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(data))
    }.getOrNull()

    /** Any private text, encrypted with the same Keystore key. */
    fun put(name: String, value: String) {
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val data = cipher.doFinal(value.toByteArray())
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(data, Base64.NO_WRAP)
        prefs.edit().putString("x_$name", packed).apply()
    }

    /** Empty when nothing is saved. Throws if saved data cannot be read, so it is not overwritten. */
    fun get(name: String): String {
        val packed = prefs.getString("x_$name", null) ?: return ""
        val (iv, data) = packed.split(":").map { Base64.decode(it, Base64.NO_WRAP) }
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(data))
    }

    var autoDelete: Boolean
        get() = prefs.getBoolean("auto_delete", false)
        set(value) = prefs.edit().putBoolean("auto_delete", value).apply()

    fun clearApiKey() = prefs.edit().remove("iv").remove("data").apply()

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }
}
