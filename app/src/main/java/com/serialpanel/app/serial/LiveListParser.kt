package com.serialpanel.app.serial

sealed interface LiveListRow {
    data class Parsed(
        val index: String,
        val name: String,
        val extra: String?,
        val isSelected: Boolean,
        val rawLine: String
    ) : LiveListRow

    data class Raw(
        val text: String
    ) : LiveListRow
}

object LiveListParser {

    // Matches [0][CH:6] MyWiFi -55 (selected) OR [0][RSSI:-62] BLE_Device
    private val marauderTagRowRegex = Regex("""^\s*\[(\d{1,5})]\[([^]]+)]\s*(.+?)\s*$""")

    // Matches [0]MAC: AA:BB:CC:DD:EE:FF FlipperName OR [0] SomeName
    private val bracketIndexRegex = Regex("""^\s*\[(\d{1,5})]\s*(.+?)\s*$""")

    // Matches 0: Name, 0) Name, 0 - Name, 0 | Name
    private val separatorIndexRegex = Regex("""^\s*(\d{1,5})\s*(?:[:)\]]|\s-|\s\|)\s+(.+?)\s*$""")

    private val multiSpaceOrPipeRegex = Regex("""\s*\|\s*|\t+|\s{2,}""")
    private val trailingParenRegex = Regex("""^(.+?)\s+\(([^)]+)\)\s*$""")
    private val trailingBracketRegex = Regex("""^(.+?)\s+\[([^\]]+)]\s*$""")
    private val trailingRssiRegex = Regex("""^(.+?)\s+(-\d{1,3}(?:\s*dBm)?)\s*$""")
    private val macPrefixRegex = Regex("""^MAC:\s*([0-9A-Fa-f:]{11,17})\s*(.*)$""")

    fun parse(lines: List<String>): List<LiveListRow> {
        return lines
            .filter { it.isNotEmpty() }
            .map { parseLine(it) }
    }

    fun parseLine(line: String): LiveListRow {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            return LiveListRow.Raw(line)
        }

        // 1) Marauder format: [0][CH:6] SSID -55 (selected)
        marauderTagRowRegex.matchEntire(trimmed)?.let { m ->
            val index = m.groupValues[1]
            val tag = m.groupValues[2].trim()
            var rest = m.groupValues[3].trim()
            val selected = rest.endsWith("(selected)", ignoreCase = true)
            if (selected) {
                rest = rest.removeSuffix("(selected)").trim()
            }
            val (name, rssiExtra) = splitTrailingRssi(rest)
            val extraParts = listOfNotNull(tag.takeIf { it.isNotEmpty() }, rssiExtra)
            return LiveListRow.Parsed(
                index = index,
                name = name.ifEmpty { "(hidden)" },
                extra = extraParts.joinToString(" • ").takeIf { it.isNotEmpty() },
                isSelected = selected,
                rawLine = line
            )
        }

        // 2) Bracket index: [0] ... or [0]MAC: ...
        bracketIndexRegex.matchEntire(trimmed)?.let { m ->
            val index = m.groupValues[1]
            var body = m.groupValues[2].trim()
            if (body.isEmpty()) return LiveListRow.Raw(line)

            val selected = body.endsWith("(selected)", ignoreCase = true)
            if (selected) {
                body = body.removeSuffix("(selected)").trim()
            }

            macPrefixRegex.matchEntire(body)?.let { macMatch ->
                val mac = macMatch.groupValues[1]
                val devName = macMatch.groupValues[2].trim().ifEmpty { mac }
                val extra = if (devName == mac) null else mac
                return LiveListRow.Parsed(
                    index = index,
                    name = devName,
                    extra = extra,
                    isSelected = selected,
                    rawLine = line
                )
            }

            val (name, extra) = splitNameAndExtra(body)
            return LiveListRow.Parsed(
                index = index,
                name = name,
                extra = extra,
                isSelected = selected,
                rawLine = line
            )
        }

        // 3) Separator index: 0: Name / 0) Name / 0 - Name
        separatorIndexRegex.matchEntire(trimmed)?.let { m ->
            val index = m.groupValues[1]
            val body = m.groupValues[2].trim()
            if (body.isEmpty()) return LiveListRow.Raw(line)
            val (name, extra) = splitNameAndExtra(body)
            return LiveListRow.Parsed(
                index = index,
                name = name,
                extra = extra,
                isSelected = false,
                rawLine = line
            )
        }

        return LiveListRow.Raw(line)
    }

    private fun splitTrailingRssi(body: String): Pair<String, String?> {
        trailingRssiRegex.matchEntire(body)?.let { m ->
            val rssi = m.groupValues[2].trim()
            val formatted = if (rssi.endsWith("dBm", ignoreCase = true)) rssi else "$rssi dBm"
            return m.groupValues[1].trim() to formatted
        }
        return body to null
    }

    private fun splitNameAndExtra(body: String): Pair<String, String?> {
        val parts = body.split(multiSpaceOrPipeRegex)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (parts.size >= 2) {
            val primary = parts.first()
            val extra = parts.drop(1).joinToString(" • ")
            return primary to extra
        }

        trailingParenRegex.matchEntire(body)?.let { m ->
            return m.groupValues[1].trim() to m.groupValues[2].trim()
        }

        trailingBracketRegex.matchEntire(body)?.let { m ->
            return m.groupValues[1].trim() to m.groupValues[2].trim()
        }

        return splitTrailingRssi(body)
    }
}
