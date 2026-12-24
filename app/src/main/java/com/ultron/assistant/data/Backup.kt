package com.ultron.assistant.data

import com.ultron.assistant.model.ChatMessage
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONArray
import org.json.JSONObject

/** Password-encrypted backup. The API key and the vault are never included. */
object Backup {
    private const val TRANSFORM = "AES/GCM/NoPadding"

    private fun cipher(mode: Int, password: String, salt: ByteArray, iv: ByteArray): Cipher {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Cipher.getInstance(TRANSFORM).apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        }
    }

    fun seal(plain: ByteArray, password: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        return salt + iv + cipher(Cipher.ENCRYPT_MODE, password, salt, iv).doFinal(plain)
    }

    /** Throws when the password is wrong or the file was changed. */
    fun open(sealed: ByteArray, password: String): ByteArray {
        val salt = sealed.copyOfRange(0, 16)
        val iv = sealed.copyOfRange(16, 28)
        return cipher(Cipher.DECRYPT_MODE, password, salt, iv).doFinal(sealed.copyOfRange(28, sealed.size))
    }

    fun export(database: Database, store: SecureStore, password: String): ByteArray {
        val chats = JSONArray()
        database.exportChats().forEach { chat ->
            val list = JSONArray()
            chat.forEach { list.put(JSONObject().put("u", it.fromUser).put("t", it.text)) }
            chats.put(list)
        }
        val reminders = JSONArray()
        database.reminders().forEach { reminders.put(JSONObject().put("at", it.at).put("t", it.text)) }
        val data = JSONObject()
            .put("chats", chats)
            .put("memory", JSONArray(database.allNotes()))
            .put("reminders", reminders)
            .put("expense", store.get("expense"))
            .put("habit", store.get("habit"))
        return seal(data.toString().toByteArray(), password)
    }

    /** Adds to what is already there. Returns the restored reminders. */
    fun restore(database: Database, store: SecureStore, sealed: ByteArray, password: String): List<Reminder> {
        val data = JSONObject(String(open(sealed, password)))
        val chats = data.getJSONArray("chats")
        for (i in 0 until chats.length()) {
            val list = chats.getJSONArray(i)
            val messages = (0 until list.length()).map {
                val item = list.getJSONObject(it)
                ChatMessage(item.getBoolean("u"), item.getString("t"))
            }
            if (messages.isNotEmpty()) database.importChat(messages)
        }
        val memory = data.getJSONArray("memory")
        val known = database.allNotes().toSet()
        for (i in 0 until memory.length()) {
            if (memory.getString(i) !in known) database.remember(memory.getString(i))
        }
        listOf("expense", "habit").forEach {
            if (store.get(it).isEmpty()) store.put(it, data.optString(it))
        }
        val reminders = data.getJSONArray("reminders")
        return (0 until reminders.length())
            .map { reminders.getJSONObject(it) }
            .filter { it.getLong("at") > System.currentTimeMillis() }
            .map { database.addReminder(it.getLong("at"), it.getString("t")) }
    }
}
