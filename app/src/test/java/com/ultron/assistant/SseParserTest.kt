package com.ultron.assistant

import com.ultron.assistant.data.Backup
import com.ultron.assistant.tools.Hub
import com.ultron.assistant.tools.Utilities
import com.ultron.assistant.tools.LocalCommands
import com.ultron.assistant.data.ftsQuery
import com.ultron.assistant.model.SseParser
import com.ultron.assistant.tools.ToolSpecs
import com.ultron.assistant.tools.parseTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SseParserTest {
    @Test
    fun readsTextAndSkipsThoughts() {
        val line = """data: {"candidates":[{"content":{"parts":[{"text":"hmm","thought":true},{"text":"Boss"}]}}]}"""
        assertEquals("Boss", SseParser.partsFrom(line).joinToString("") { SseParser.visibleText(it) })
    }

    @Test
    fun ignoresBlankAndBrokenLines() {
        assertTrue(SseParser.partsFrom("").isEmpty())
        assertTrue(SseParser.partsFrom("data: {broken").isEmpty())
    }

    @Test
    fun riskyToolsNeedConfirmation() {
        listOf("dial", "draft_sms", "add_reminder", "set_volume", "find_contact", "remember")
            .forEach { assertTrue(it, ToolSpecs.find(it)!!.confirm) }
        assertFalse(ToolSpecs.find("battery")!!.confirm)
        assertEquals(ToolSpecs.all.size, ToolSpecs.declarations().length())
    }

    @Test
    fun localCommandsStayLocal() {
        assertEquals("read_sms", LocalCommands.parse("SMS porao")?.tool)
        assertEquals("dial", LocalCommands.parse("call 01700000000")?.tool)
        assertNull(LocalCommands.parse("how do I write a good sms?"))
        assertEquals("my_vault", LocalCommands.parse("vault dekhao")?.tool)
        assertEquals("my_call", LocalCommands.parse("call vai")?.tool)
        assertEquals("OTP ••••", LocalCommands.maskCodes("OTP 482913"))
    }

    @Test
    fun everyUtilityExampleWorks() {
        Utilities.all.forEach {
            assertFalse(it.name, Utilities.run(it.example).startsWith("Format:"))
        }
        assertEquals("300", Utilities.run("/percent 15 2000"))
        assertEquals("... --- ...", Utilities.run("/morse sos"))
        assertEquals("123", Utilities.run("/en ১২৩"))
        assertEquals(Utilities.all.size, Utilities.all.map { it.name }.distinct().size)
    }

    @Test
    fun hubHasFiftyUniqueEntries() {
        assertTrue(Hub.items.size >= 50)
        assertEquals(Hub.items.size, Hub.items.map { it.label }.distinct().size)
    }

    @Test
    fun backupNeedsTheRightPassword() {
        val sealed = Backup.seal("hello".toByteArray(), "secret1")
        assertEquals("hello", String(Backup.open(sealed, "secret1")))
        assertTrue(runCatching { Backup.open(sealed, "wrong12") }.isFailure)
    }

    @Test
    fun parsesTime() {
        assertEquals(0L, parseTime("1970-01-01 00:00", ZoneId.of("UTC")))
        assertNull(parseTime("tomorrow"))
    }

    @Test
    fun buildsSafeSearchQuery() {
        assertEquals("\"my\" OR \"car\"", ftsQuery("my \"car\" -"))
        assertEquals("", ftsQuery(" * "))
    }
}
