package com.serialpanel.app

import com.serialpanel.app.serial.LineAccumulator
import com.serialpanel.app.serial.LiveListParser
import com.serialpanel.app.serial.LiveListRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun liveListParserHandlesMarauderAndGenericFormats() {
        val input = listOf(
            "[0][CH:6] HomeWiFi -45 (selected)",
            "[1][RSSI:-72] Galaxy Buds",
            "[2]MAC: AA:BB:CC:DD:EE:FF Flipper_Zero",
            "3: GuestNet | ch 11 | 11:22:33:44:55:66",
            "Scanning complete."
        )

        val parsed = LiveListParser.parse(input)
        assertEquals(5, parsed.size)

        val r0 = parsed[0] as LiveListRow.Parsed
        assertEquals("0", r0.index)
        assertEquals("HomeWiFi", r0.name)
        assertEquals("CH:6 • -45 dBm", r0.extra)
        assertTrue(r0.isSelected)

        val r1 = parsed[1] as LiveListRow.Parsed
        assertEquals("1", r1.index)
        assertEquals("Galaxy Buds", r1.name)
        assertEquals("RSSI:-72", r1.extra)
        assertFalse(r1.isSelected)

        val r2 = parsed[2] as LiveListRow.Parsed
        assertEquals("2", r2.index)
        assertEquals("Flipper_Zero", r2.name)
        assertEquals("AA:BB:CC:DD:EE:FF", r2.extra)

        val r3 = parsed[3] as LiveListRow.Parsed
        assertEquals("3", r3.index)
        assertEquals("GuestNet", r3.name)
        assertEquals("ch 11 • 11:22:33:44:55:66", r3.extra)

        assertTrue(parsed[4] is LiveListRow.Raw)
        assertEquals("Scanning complete.", (parsed[4] as LiveListRow.Raw).text)
    }
}
