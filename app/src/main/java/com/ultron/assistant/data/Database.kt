package com.ultron.assistant.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.ultron.assistant.model.ChatMessage

data class Note(val id: Long, val text: String)
data class Reminder(val id: Long, val at: Long, val text: String)

/** Chat history, memory (full-text search), reminders and the audit log. */
class Database private constructor(context: Context) :
    SQLiteOpenHelper(context, "ultron.db", null, 2) {

    var session = 1L

    private fun addSessions(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE session(id INTEGER PRIMARY KEY AUTOINCREMENT)")
        db.execSQL("INSERT INTO session(id) VALUES(1)")
        db.execSQL("ALTER TABLE chat ADD COLUMN session INTEGER DEFAULT 1")
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE chat(id INTEGER PRIMARY KEY, from_user INTEGER, text TEXT)")
        db.execSQL("CREATE VIRTUAL TABLE memory USING fts4(text, tokenize=unicode61)")
        db.execSQL("CREATE TABLE reminder(id INTEGER PRIMARY KEY AUTOINCREMENT, at INTEGER, text TEXT)")
        db.execSQL("CREATE TABLE audit(id INTEGER PRIMARY KEY, at INTEGER, entry TEXT)")
        addSessions(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) addSessions(db)
    }

    fun addMessage(message: ChatMessage) {
        val values = ContentValues().apply {
            put("from_user", if (message.fromUser) 1 else 0)
            put("text", message.text)
            put("session", session)
        }
        writableDatabase.insert("chat", null, values)
    }

    fun messages(): List<ChatMessage> = readableDatabase
        .rawQuery("SELECT from_user, text FROM chat WHERE session=$session ORDER BY id DESC LIMIT 100", null)
        .use { c ->
            buildList { while (c.moveToNext()) add(ChatMessage(c.getInt(0) == 1, c.getString(1))) }
        }.reversed()

    fun clearChat() {
        writableDatabase.delete("chat", "session=$session", null)
    }

    fun exportChats(): List<List<ChatMessage>> = sessions().reversed().map { (id, _) ->
        readableDatabase.rawQuery("SELECT from_user, text FROM chat WHERE session=$id ORDER BY id", null).use { c ->
            buildList { while (c.moveToNext()) add(ChatMessage(c.getInt(0) == 1, c.getString(1))) }
        }
    }

    fun allNotes(): List<String> = readableDatabase.rawQuery("SELECT text FROM memory", null).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0)) }
    }

    fun importChat(messages: List<ChatMessage>) {
        val previous = session
        session = newSession()
        messages.forEach { addMessage(it) }
        session = previous
    }

    fun clearAllChats() {
        writableDatabase.delete("chat", null, null)
    }

    /** Newest first; the title is the first thing the user wrote. */
    fun sessions(): List<Pair<Long, String>> = readableDatabase
        .rawQuery(
            "SELECT s.id, (SELECT text FROM chat WHERE session=s.id AND from_user=1 ORDER BY id LIMIT 1) " +
                "FROM session s ORDER BY s.id DESC",
            null
        )
        .use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0) to (c.getString(1) ?: "Notun chat")) }
        }

    fun newSession(): Long = writableDatabase.insert("session", "id", ContentValues())

    fun deleteSession(id: Long) {
        writableDatabase.delete("chat", "session=$id", null)
        writableDatabase.delete("session", "id=$id", null)
    }

    fun remember(text: String) {
        writableDatabase.insert("memory", null, ContentValues().apply { put("text", text) })
    }

    fun notes(query: String = ""): List<Note> {
        val match = ftsQuery(query)
        val cursor = if (match.isEmpty()) {
            readableDatabase.rawQuery("SELECT rowid, text FROM memory ORDER BY rowid DESC LIMIT 50", null)
        } else {
            readableDatabase.rawQuery(
                "SELECT rowid, text FROM memory WHERE memory MATCH ? ORDER BY rowid DESC LIMIT 20",
                arrayOf(match)
            )
        }
        return cursor.use { c ->
            buildList { while (c.moveToNext()) add(Note(c.getLong(0), c.getString(1))) }
        }
    }

    fun forget(id: Long) {
        writableDatabase.delete("memory", "rowid=?", arrayOf(id.toString()))
    }

    fun addReminder(at: Long, text: String): Reminder {
        val values = ContentValues().apply {
            put("at", at)
            put("text", text)
        }
        return Reminder(writableDatabase.insert("reminder", null, values), at, text)
    }

    fun reminders(): List<Reminder> = readableDatabase
        .rawQuery("SELECT id, at, text FROM reminder ORDER BY at", null)
        .use { c ->
            buildList { while (c.moveToNext()) add(Reminder(c.getLong(0), c.getLong(1), c.getString(2))) }
        }

    fun deleteReminder(id: Long) {
        writableDatabase.delete("reminder", "id=?", arrayOf(id.toString()))
    }

    fun audit(entry: String) {
        val values = ContentValues().apply {
            put("at", System.currentTimeMillis())
            put("entry", entry)
        }
        writableDatabase.insert("audit", null, values)
    }

    fun auditLog(): List<Pair<Long, String>> = readableDatabase
        .rawQuery("SELECT at, entry FROM audit ORDER BY id DESC LIMIT 100", null)
        .use { c -> buildList { while (c.moveToNext()) add(c.getLong(0) to c.getString(1)) } }

    fun clearAudit() {
        writableDatabase.delete("audit", null, null)
    }

    companion object {
        @Volatile private var instance: Database? = null

        fun get(context: Context): Database = instance ?: synchronized(this) {
            instance ?: Database(context.applicationContext).also { instance = it }
        }
    }
}

/** Turns free text into a safe FTS query: quoted words joined with OR. */
fun ftsQuery(text: String): String = text
    .split(Regex("[^\\p{L}\\p{M}\\p{N}]+"))
    .filter { it.isNotBlank() }
    .joinToString(" OR ") { "\"$it\"" }
