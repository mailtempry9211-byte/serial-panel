package com.serialpanel.app

import com.serialpanel.app.serial.LineAccumulator
import com.serialpanel.app.serial.LiveListParser
import com.serialpanel.app.serial.LiveListRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SerialParsingTest {

    @Test
    fun lineAccumulatorHandlesCrLfSplitAcrossChunks() {
        val acc = LineAccumulator()
        val first = "hello\r".toByteArray(Charsets.UTF_8)
        val second = "\nworld\r\n\r\nnext\n".toByteArray(Charsets.UTF_8)

        val lines1 = acc.append(first, first.size)
        val lines2 = acc.append(second, second.size)

        assertEquals(listOf("hello"), lines1)
        assertEquals(listOf("world", "", "next"), lines2)
    }

    @Test
    fun liveListParserExtractsIndexNameExtraAndKeepsRawLines() {
        val input = listOf(
            "[0] HomeWiFi (-45 dBm)",
            "1: GuestNet | ch 6 | AA:BB:CC:DD:EE:FF",
            "2) SimpleName",
            "Scanning complete."
        )

        val parsed = LiveListParser.parse(input)
        assertEquals(4, parsed.size)

        val r0 = parsed[0] as LiveListRow.Parsed
        assertEquals("0", r0.index)
        assertEquals("HomeWiFi", r0.name)
        assertEquals("-45 dBm", r0.extra)

        val r1 = parsed[1] as LiveListRow.Parsed
        assertEquals("1", r1.index)
        assertEquals("GuestNet", r1.name)
        assertEquals("ch 6 • AA:BB:CC:DD:EE:FF", r1.extra)

        val r2 = parsed[2] as LiveListRow.Parsed
        assertEquals("2", r2.index)
        assertEquals("SimpleName", r2.name)
        assertEquals(null, r2.extra)

        assertTrue(parsed[3] is LiveListRow.Raw)
        assertEquals("Scanning complete.", (parsed[3] as LiveListRow.Raw).text)
    }
}
