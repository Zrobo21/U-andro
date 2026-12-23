package com.ultron.assistant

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
