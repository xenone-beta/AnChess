package dev.anchess.app.chess

/** Standard algebraic notation (SAN) for single moves. */
object San {

    private fun letter(t: Int) = when (t) { Pc.N -> "N"; Pc.B -> "B"; Pc.R -> "R"; Pc.Q -> "Q"; Pc.K -> "K"; else -> "" }

    /** SAN of [m], which must be legal in [pos]; includes + for check and # for mate. */
    fun of(pos: Position, m: Move): String {
        val piece = pos.at(m.from)
        val type = Pc.type(piece)
        val sb = StringBuilder()
        if (type == Pc.K && kotlin.math.abs(Sq.file(m.to) - Sq.file(m.from)) == 2) {
            sb.append(if (Sq.file(m.to) == 6) "O-O" else "O-O-O")
        } else {
            val capture = pos.isCapture(m)
            if (type == Pc.P) {
                if (capture) sb.append('a' + Sq.file(m.from)).append('x')
                sb.append(Sq.name(m.to))
                if (m.promo != 0) sb.append('=').append(letter(m.promo))
            } else {
                sb.append(letter(type))
                val rivals = pos.legalMoves().filter { it.to == m.to && it.from != m.from && Pc.type(pos.at(it.from)) == type }
                if (rivals.isNotEmpty()) {
                    val sameFile = rivals.any { Sq.file(it.from) == Sq.file(m.from) }
                    val sameRank = rivals.any { Sq.rank(it.from) == Sq.rank(m.from) }
                    if (!sameFile) sb.append('a' + Sq.file(m.from))
                    else if (!sameRank) sb.append('1' + Sq.rank(m.from))
                    else sb.append(Sq.name(m.from))
                }
                if (capture) sb.append('x')
                sb.append(Sq.name(m.to))
            }
        }
        val next = pos.play(m)
        if (next.inCheck()) sb.append(if (next.legalMoves().isEmpty()) '#' else '+')
        return sb.toString()
    }

    private fun strip(s: String) = s.replace("+", "").replace("#", "").replace("!", "").replace("?", "").replace("0", "O").replace("=", "").trimEnd()

    /** Finds the legal move written as [text] (checks and marks are ignored), or null. */
    fun parse(pos: Position, text: String): Move? {
        val want = strip(text)
        if (want.isEmpty()) return null
        for (m in pos.legalMoves()) if (strip(of(pos, m)) == want) return m
        // be forgiving about a missing capture sign or over-specified squares
        val loose = want.replace("x", "")
        for (m in pos.legalMoves()) if (strip(of(pos, m)).replace("x", "") == loose) return m
        return null
    }
}
