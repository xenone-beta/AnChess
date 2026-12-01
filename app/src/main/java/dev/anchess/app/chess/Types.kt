package dev.anchess.app.chess

/** Pieces are small ints: 1..6 for white P N B R Q K, 9..14 for black. 0 is an empty square. */
object Pc {
    const val EMPTY = 0
    const val P = 1
    const val N = 2
    const val B = 3
    const val R = 4
    const val Q = 5
    const val K = 6
    const val BLACK = 8

    fun type(p: Int) = p and 7
    fun isWhite(p: Int) = p != 0 && p < 8
    fun isBlack(p: Int) = p >= 8
    fun make(type: Int, white: Boolean) = if (white) type else type + BLACK

    fun toChar(p: Int): Char {
        val c = when (type(p)) { P -> 'p'; N -> 'n'; B -> 'b'; R -> 'r'; Q -> 'q'; K -> 'k'; else -> '.' }
        return if (isWhite(p)) c.uppercaseChar() else c
    }

    fun fromChar(c: Char): Int {
        val t = when (c.lowercaseChar()) { 'p' -> P; 'n' -> N; 'b' -> B; 'r' -> R; 'q' -> Q; 'k' -> K; else -> return EMPTY }
        return make(t, c.isUpperCase())
    }

    /** Material values in centipawns. */
    val VALUE = intArrayOf(0, 100, 320, 330, 500, 900, 0)
}

/** Squares are numbered a1 = 0, b1 = 1 ... h8 = 63. */
object Sq {
    fun file(s: Int) = s and 7
    fun rank(s: Int) = s shr 3
    fun of(file: Int, rank: Int) = rank * 8 + file
    fun name(s: Int): String = "" + ('a' + file(s)) + ('1' + rank(s))
    fun parse(t: String): Int {
        if (t.length != 2) return -1
        val f = t[0] - 'a'
        val r = t[1] - '1'
        return if (f in 0..7 && r in 0..7) of(f, r) else -1
    }
}

/** [promo] is 0 or the promoted piece type (N, B, R, Q). */
data class Move(val from: Int, val to: Int, val promo: Int = 0) {
    /** The move in coordinate notation, e.g. e2e4 or a7a8q. */
    fun uci(): String = Sq.name(from) + Sq.name(to) + when (promo) { Pc.N -> "n"; Pc.B -> "b"; Pc.R -> "r"; Pc.Q -> "q"; else -> "" }

    companion object {
        fun parse(t: String): Move? {
            if (t.length < 4) return null
            val f = Sq.parse(t.substring(0, 2))
            val to = Sq.parse(t.substring(2, 4))
            if (f < 0 || to < 0) return null
            val promo = if (t.length > 4) when (t[4].lowercaseChar()) { 'n' -> Pc.N; 'b' -> Pc.B; 'r' -> Pc.R; 'q' -> Pc.Q; else -> return null } else 0
            return Move(f, to, promo)
        }
    }
}

enum class Outcome { ONGOING, WHITE_WINS, BLACK_WINS, DRAW }

enum class EndReason { NONE, CHECKMATE, STALEMATE, INSUFFICIENT, FIFTY, REPETITION, RESIGN, TIMEOUT, AGREED }
