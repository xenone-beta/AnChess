package dev.anchess.app.chess

/** Reading and writing games as PGN text. */
object Pgn {

    class Parsed(val tags: Map<String, String>, val game: Game, val result: String)

    fun export(game: Game, tags: Map<String, String>): String {
        val sb = StringBuilder()
        val ordered = LinkedHashMap<String, String>()
        for (k in listOf("Event", "Site", "Date", "White", "Black", "Result")) ordered[k] = tags[k] ?: if (k == "Result") game.resultText() else "?"
        ordered["Result"] = game.resultText()
        if (game.startFen != Position.START_FEN) { ordered["SetUp"] = "1"; ordered["FEN"] = game.startFen }
        for ((k, v) in tags) if (k !in ordered) ordered[k] = v
        for ((k, v) in ordered) sb.append('[').append(k).append(" \"").append(v.replace("\"", "'")).append("\"]\n")
        sb.append('\n')
        val start = game.positions.first()
        var n = start.fullmove
        var white = start.whiteToMove
        val line = StringBuilder()
        for ((i, san) in game.sans.withIndex()) {
            if (white) line.append(n).append(". ") else if (i == 0) line.append(n).append("... ")
            line.append(san).append(' ')
            if (!white) n++
            white = !white
        }
        line.append(game.resultText())
        sb.append(wrap(line.toString()))
        sb.append('\n')
        return sb.toString()
    }

    private fun wrap(text: String): String {
        val sb = StringBuilder()
        var len = 0
        for (w in text.split(' ')) {
            if (len + w.length + 1 > 80) { sb.append('\n'); len = 0 }
            else if (len > 0) { sb.append(' '); len++ }
            sb.append(w)
            len += w.length
        }
        return sb.toString()
    }

    /** Parses the first game of [text]; null when no move could be read. */
    fun parse(text: String): Parsed? {
        val tags = LinkedHashMap<String, String>()
        val tagRe = Regex("""\[\s*(\w+)\s+"([^"]*)"\s*]""")
        for (m in tagRe.findAll(text)) tags[m.groupValues[1]] = m.groupValues[2]
        var body = tagRe.replace(text, " ")
        body = body.replace(Regex("""\{[^}]*}"""), " ").replace(Regex(""";[^\n]*"""), " ")
        // variations may be nested; drop them from the inside out
        var prev: String
        do { prev = body; body = body.replace(Regex("""\([^()]*\)"""), " ") } while (body != prev)
        body = body.replace(Regex("""\$\d+"""), " ")
        val fen = if (tags["SetUp"] == "1" || tags.containsKey("FEN")) tags["FEN"] ?: Position.START_FEN else Position.START_FEN
        if (Position.fromFen(fen) == null) return null
        val game = Game(fen)
        var result = tags["Result"] ?: "*"
        for (tok in body.split(Regex("\\s+"))) {
            if (tok.isEmpty()) continue
            if (tok == "1-0" || tok == "0-1" || tok == "1/2-1/2" || tok == "*") { result = tok; break }
            val t = tok.replace(Regex("""^\d+\.+"""), "")
            if (t.isEmpty()) continue
            val m = San.parse(game.position, t) ?: break
            if (!game.play(m)) break
        }
        if (game.moves.isEmpty()) return null
        return Parsed(tags, game, result)
    }
}
