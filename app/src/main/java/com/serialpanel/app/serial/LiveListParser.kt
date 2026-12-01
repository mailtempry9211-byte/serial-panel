package com.serialpanel.app.serial

sealed interface LiveListRow {
    data class Parsed(
        val index: String,
        val name: String,
        val extra: String?,
        val rawLine: String
    ) : LiveListRow

    data class Raw(
        val text: String
    ) : LiveListRow
}

object LiveListParser {

    private val bracketIndexRegex = Regex("""^\s*\[(\d{1,5})]\s+(.+?)\s*$""")
    private val separatorIndexRegex = Regex("""^\s*(\d{1,5})\s*(?:[:)\]]|\s-|\s\|)\s+(.+?)\s*$""")
    private val multiSpaceOrPipeRegex = Regex("""\s*\|\s*|\t+|\s{2,}""")
    private val trailingParenRegex = Regex("""^(.+?)\s+\(([^)]+)\)\s*$""")
    private val trailingBracketRegex = Regex("""^(.+?)\s+\[([^\]]+)]\s*$""")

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

        val match = bracketIndexRegex.matchEntire(trimmed)
            ?: separatorIndexRegex.matchEntire(trimmed)
            ?: return LiveListRow.Raw(line)

        val index = match.groupValues[1]
        val body = match.groupValues[2].trim()
        if (body.isEmpty()) {
            return LiveListRow.Raw(line)
        }

        val (name, extra) = splitNameAndExtra(body)
        return LiveListRow.Parsed(
            index = index,
            name = name,
            extra = extra,
            rawLine = line
        )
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

        return body to null
    }
}
