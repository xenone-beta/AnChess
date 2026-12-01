package dev.anchess.app.chess

/** A game in progress or finished: the positions reached, the moves, and how it ended. */
class Game(val startFen: String = Position.START_FEN) {
    val positions = ArrayList<Position>()
    val moves = ArrayList<Move>()
    val sans = ArrayList<String>()

    /** Set when the game was ended outside the board rules: resignation, a flag fall or an agreed draw. */
    var forcedOutcome: Outcome = Outcome.ONGOING
        private set
    var forcedReason: EndReason = EndReason.NONE
        private set

    init {
        positions += Position.fromFen(startFen) ?: Position.start()
    }

    val position: Position get() = positions.last()
    val plyCount: Int get() = moves.size
    val whiteToMove: Boolean get() = position.whiteToMove

    /** Plays [m] when it is legal and the game is still on. Returns false otherwise. */
    fun play(m: Move): Boolean {
        if (outcome != Outcome.ONGOING) return false
        val pos = position
        if (!pos.isLegal(m)) return false
        sans += San.of(pos, m)
        moves += m
        positions += pos.play(m)
        return true
    }

    /** Takes back the last [plies] moves and reopens the game. */
    fun undo(plies: Int = 1) {
        repeat(plies) {
            if (moves.isNotEmpty()) {
                moves.removeAt(moves.lastIndex)
                sans.removeAt(sans.lastIndex)
                positions.removeAt(positions.lastIndex)
            }
        }
        forcedOutcome = Outcome.ONGOING
        forcedReason = EndReason.NONE
    }

    fun resign(white: Boolean) {
        forcedOutcome = if (white) Outcome.BLACK_WINS else Outcome.WHITE_WINS
        forcedReason = EndReason.RESIGN
    }

    fun flag(whiteRanOut: Boolean) {
        val pos = position
        // A flag fall is a draw when the other side could never mate anyway.
        if (insufficientFor(!whiteRanOut, pos)) {
            forcedOutcome = Outcome.DRAW
        } else {
            forcedOutcome = if (whiteRanOut) Outcome.BLACK_WINS else Outcome.WHITE_WINS
        }
        forcedReason = EndReason.TIMEOUT
    }

    fun agreeDraw() {
        forcedOutcome = Outcome.DRAW
        forcedReason = EndReason.AGREED
    }

    private fun insufficientFor(white: Boolean, pos: Position): Boolean {
        var minors = 0
        for (i in 0 until 64) {
            val p = pos.at(i)
            if (p == 0 || Pc.isWhite(p) != white) continue
            when (Pc.type(p)) { Pc.P, Pc.R, Pc.Q -> return false; Pc.N, Pc.B -> minors++ }
        }
        return minors <= 1
    }

    /** How many times the current position has occurred. */
    fun repetitions(): Int {
        val key = position.key()
        return positions.count { it.key() == key }
    }

    val reason: EndReason
        get() {
            if (forcedOutcome != Outcome.ONGOING) return forcedReason
            val pos = position
            val legal = pos.legalMoves()
            return when {
                legal.isEmpty() && pos.inCheck() -> EndReason.CHECKMATE
                legal.isEmpty() -> EndReason.STALEMATE
                pos.insufficientMaterial() -> EndReason.INSUFFICIENT
                pos.halfmove >= 100 -> EndReason.FIFTY
                repetitions() >= 3 -> EndReason.REPETITION
                else -> EndReason.NONE
            }
        }

    val outcome: Outcome
        get() {
            if (forcedOutcome != Outcome.ONGOING) return forcedOutcome
            return when (reason) {
                EndReason.NONE -> Outcome.ONGOING
                EndReason.CHECKMATE -> if (position.whiteToMove) Outcome.BLACK_WINS else Outcome.WHITE_WINS
                else -> Outcome.DRAW
            }
        }

    /** Pieces taken so far by the given side, as piece types. */
    fun captured(byWhite: Boolean): List<Int> {
        val out = ArrayList<Int>()
        for (i in moves.indices) {
            val pos = positions[i]
            val m = moves[i]
            val mover = pos.at(m.from)
            if (Pc.isWhite(mover) != byWhite) continue
            val target = pos.at(m.to)
            if (target != 0) out += Pc.type(target)
            else if (pos.isCapture(m)) out += Pc.P
        }
        return out.sortedDescending()
    }

    /** Material balance in pawns from White's point of view. */
    fun materialDiff(): Int {
        var d = 0
        val b = position.board
        for (p in b) {
            if (p == 0) continue
            val v = intArrayOf(0, 1, 3, 3, 5, 9, 0)[Pc.type(p)]
            d += if (Pc.isWhite(p)) v else -v
        }
        return d
    }

    fun resultText(): String = when (outcome) {
        Outcome.WHITE_WINS -> "1-0"
        Outcome.BLACK_WINS -> "0-1"
        Outcome.DRAW -> "1/2-1/2"
        Outcome.ONGOING -> "*"
    }

    companion object {
        /** Rebuilds a game from coordinate moves; stops at the first illegal one. */
        fun fromUci(startFen: String, uci: List<String>): Game {
            val g = Game(startFen)
            for (u in uci) {
                val m = Move.parse(u) ?: break
                if (!g.play(m)) break
            }
            return g
        }
    }
}
