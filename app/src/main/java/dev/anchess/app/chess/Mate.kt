package dev.anchess.app.chess

/** Exact search for forced mates: used to check puzzle answers and to let the defender make the best resistance. */
object Mate {

    /** Can the side to move force checkmate within [n] of its own moves? */
    fun forced(pos: Position, n: Int): Boolean {
        if (n <= 0) return false
        val mover = pos.whiteToMove
        for (m in orderedAttacks(pos)) {
            val next = pos.play(m)
            val k = next.kingSquare(mover)
            if (k < 0 || next.isAttacked(k, !mover)) continue
            if (winsAfter(next, n)) return true
        }
        return false
    }

    /** After the attacker's move: is it mate, or does every defence still lose within the moves left? */
    fun winsAfter(next: Position, n: Int): Boolean {
        val replies = next.legalMoves()
        if (replies.isEmpty()) return next.inCheck()
        if (n <= 1) return false
        // a defender with a harmless escape is found quickly when its moves are tried captures and checks first
        for (r in replies) if (!forced(next.play(r), n - 1)) return false
        return true
    }

    private fun orderedAttacks(pos: Position): List<Move> {
        val opp = !pos.whiteToMove
        return pos.pseudoMoves().sortedByDescending {
            val next = pos.play(it)
            val k = next.kingSquare(opp)
            (if (k >= 0 && next.isAttacked(k, pos.whiteToMove)) 2 else 0) + (if (pos.isCapture(it)) 1 else 0)
        }
    }

    /** All legal moves of the side to move that force mate within [n]. */
    fun matingMoves(pos: Position, n: Int): List<Move> {
        val mover = pos.whiteToMove
        val out = ArrayList<Move>()
        for (m in pos.pseudoMoves()) {
            val next = pos.play(m)
            val k = next.kingSquare(mover)
            if (k < 0 || next.isAttacked(k, !mover)) continue
            if (winsAfter(next, n)) out += m
        }
        return out
    }

    /** The shortest forced mate for the side to move, up to [max] moves; null when there is none. */
    fun length(pos: Position, max: Int): Int? {
        for (n in 1..max) if (forced(pos, n)) return n
        return null
    }

    /** The defender's most stubborn reply: the one that postpones mate longest. [next] is after the attacker's move. */
    fun stubbornReply(next: Position, movesLeft: Int): Move? {
        val replies = next.legalMoves()
        if (replies.isEmpty()) return null
        var best: Move? = null
        var bestLen = -1
        for (r in replies) {
            val after = next.play(r)
            val len = length(after, (movesLeft - 1).coerceAtLeast(1)) ?: (movesLeft + 5)
            if (len > bestLen) { bestLen = len; best = r }
        }
        return best
    }
}
