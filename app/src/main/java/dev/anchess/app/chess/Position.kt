package dev.anchess.app.chess

/**
 * One chess position. Instances never change after they are built: [play] returns a new one.
 * Castling rights are bits: 1 white king side, 2 white queen side, 4 black king side, 8 black queen side.
 */
class Position(
    val board: IntArray,
    val whiteToMove: Boolean,
    val castling: Int,
    /** The square a pawn skipped over on the last move, or -1. */
    val ep: Int,
    val halfmove: Int,
    val fullmove: Int,
) {
    fun at(sq: Int) = board[sq]

    fun kingSquare(white: Boolean): Int {
        val k = Pc.make(Pc.K, white)
        for (i in 0 until 64) if (board[i] == k) return i
        return -1
    }

    /** Is [sq] attacked by a piece of the side given by [byWhite]? */
    fun isAttacked(sq: Int, byWhite: Boolean): Boolean {
        val f = Sq.file(sq)
        val r = Sq.rank(sq)
        // pawns
        val pr = if (byWhite) r - 1 else r + 1
        if (pr in 0..7) {
            val pawn = Pc.make(Pc.P, byWhite)
            if (f > 0 && board[Sq.of(f - 1, pr)] == pawn) return true
            if (f < 7 && board[Sq.of(f + 1, pr)] == pawn) return true
        }
        val knight = Pc.make(Pc.N, byWhite)
        for (d in KNIGHT) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (nf in 0..7 && nr in 0..7 && board[Sq.of(nf, nr)] == knight) return true
        }
        val king = Pc.make(Pc.K, byWhite)
        for (d in KING) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (nf in 0..7 && nr in 0..7 && board[Sq.of(nf, nr)] == king) return true
        }
        val bishop = Pc.make(Pc.B, byWhite)
        val rook = Pc.make(Pc.R, byWhite)
        val queen = Pc.make(Pc.Q, byWhite)
        for (d in DIAG) {
            var nf = f + d[0]
            var nr = r + d[1]
            while (nf in 0..7 && nr in 0..7) {
                val p = board[Sq.of(nf, nr)]
                if (p != 0) {
                    if (p == bishop || p == queen) return true
                    break
                }
                nf += d[0]
                nr += d[1]
            }
        }
        for (d in ORTHO) {
            var nf = f + d[0]
            var nr = r + d[1]
            while (nf in 0..7 && nr in 0..7) {
                val p = board[Sq.of(nf, nr)]
                if (p != 0) {
                    if (p == rook || p == queen) return true
                    break
                }
                nf += d[0]
                nr += d[1]
            }
        }
        return false
    }

    fun inCheck(white: Boolean = whiteToMove): Boolean {
        val k = kingSquare(white)
        return k >= 0 && isAttacked(k, !white)
    }

    /** Moves that obey the piece rules but may leave the own king in check. */
    fun pseudoMoves(capturesOnly: Boolean = false): List<Move> {
        val out = ArrayList<Move>(48)
        val white = whiteToMove
        for (from in 0 until 64) {
            val p = board[from]
            if (p == 0 || Pc.isWhite(p) != white) continue
            val f = Sq.file(from)
            val r = Sq.rank(from)
            when (Pc.type(p)) {
                Pc.P -> {
                    val dir = if (white) 1 else -1
                    val startRank = if (white) 1 else 6
                    val lastRank = if (white) 7 else 0
                    val nr = r + dir
                    if (nr in 0..7) {
                        val one = Sq.of(f, nr)
                        if (board[one] == 0) {
                            if (nr == lastRank) addPromos(out, from, one)
                            else if (!capturesOnly) {
                                out += Move(from, one)
                                if (r == startRank) {
                                    val two = Sq.of(f, r + 2 * dir)
                                    if (board[two] == 0) out += Move(from, two)
                                }
                            }
                        }
                        for (df in intArrayOf(-1, 1)) {
                            val nf = f + df
                            if (nf !in 0..7) continue
                            val to = Sq.of(nf, nr)
                            val target = board[to]
                            if (target != 0 && Pc.isWhite(target) != white) {
                                if (nr == lastRank) addPromos(out, from, to) else out += Move(from, to)
                            } else if (to == ep && target == 0) {
                                out += Move(from, to)
                            }
                        }
                    }
                }
                Pc.N -> stepMoves(out, from, f, r, KNIGHT, capturesOnly)
                Pc.K -> {
                    stepMoves(out, from, f, r, KING, capturesOnly)
                    if (!capturesOnly) castleMoves(out, white)
                }
                Pc.B -> slideMoves(out, from, f, r, DIAG, capturesOnly)
                Pc.R -> slideMoves(out, from, f, r, ORTHO, capturesOnly)
                Pc.Q -> {
                    slideMoves(out, from, f, r, DIAG, capturesOnly)
                    slideMoves(out, from, f, r, ORTHO, capturesOnly)
                }
            }
        }
        return out
    }

    private fun addPromos(out: MutableList<Move>, from: Int, to: Int) {
        out += Move(from, to, Pc.Q)
        out += Move(from, to, Pc.R)
        out += Move(from, to, Pc.B)
        out += Move(from, to, Pc.N)
    }

    private fun stepMoves(out: MutableList<Move>, from: Int, f: Int, r: Int, dirs: Array<IntArray>, capturesOnly: Boolean) {
        val white = whiteToMove
        for (d in dirs) {
            val nf = f + d[0]
            val nr = r + d[1]
            if (nf !in 0..7 || nr !in 0..7) continue
            val to = Sq.of(nf, nr)
            val t = board[to]
            if (t == 0) {
                if (!capturesOnly) out += Move(from, to)
            } else if (Pc.isWhite(t) != white) out += Move(from, to)
        }
    }

    private fun slideMoves(out: MutableList<Move>, from: Int, f: Int, r: Int, dirs: Array<IntArray>, capturesOnly: Boolean) {
        val white = whiteToMove
        for (d in dirs) {
            var nf = f + d[0]
            var nr = r + d[1]
            while (nf in 0..7 && nr in 0..7) {
                val to = Sq.of(nf, nr)
                val t = board[to]
                if (t == 0) {
                    if (!capturesOnly) out += Move(from, to)
                } else {
                    if (Pc.isWhite(t) != white) out += Move(from, to)
                    break
                }
                nf += d[0]
                nr += d[1]
            }
        }
    }

    private fun castleMoves(out: MutableList<Move>, white: Boolean) {
        val rank = if (white) 0 else 7
        val king = Sq.of(4, rank)
        if (board[king] != Pc.make(Pc.K, white)) return
        val kingSide = if (white) 1 else 4
        val queenSide = if (white) 2 else 8
        if (castling and (kingSide or queenSide) == 0) return
        if (isAttacked(king, !white)) return
        if (castling and kingSide != 0 &&
            board[Sq.of(5, rank)] == 0 && board[Sq.of(6, rank)] == 0 &&
            board[Sq.of(7, rank)] == Pc.make(Pc.R, white) &&
            !isAttacked(Sq.of(5, rank), !white) && !isAttacked(Sq.of(6, rank), !white)
        ) out += Move(king, Sq.of(6, rank))
        if (castling and queenSide != 0 &&
            board[Sq.of(3, rank)] == 0 && board[Sq.of(2, rank)] == 0 && board[Sq.of(1, rank)] == 0 &&
            board[Sq.of(0, rank)] == Pc.make(Pc.R, white) &&
            !isAttacked(Sq.of(3, rank), !white) && !isAttacked(Sq.of(2, rank), !white)
        ) out += Move(king, Sq.of(2, rank))
    }

    /** The position after [m]. The move must be pseudo-legal. */
    fun play(m: Move): Position {
        val b = board.copyOf()
        val piece = b[m.from]
        val white = Pc.isWhite(piece)
        val type = Pc.type(piece)
        val captured = b[m.to]
        var newEp = -1
        b[m.from] = 0
        b[m.to] = piece
        if (type == Pc.P) {
            if (m.to == ep && captured == 0 && Sq.file(m.from) != Sq.file(m.to)) {
                // en passant: the captured pawn stands beside the mover
                b[Sq.of(Sq.file(m.to), Sq.rank(m.from))] = 0
            }
            if (kotlin.math.abs(Sq.rank(m.to) - Sq.rank(m.from)) == 2) newEp = Sq.of(Sq.file(m.from), (Sq.rank(m.from) + Sq.rank(m.to)) / 2)
            if (m.promo != 0) b[m.to] = Pc.make(m.promo, white)
        } else if (type == Pc.K && kotlin.math.abs(Sq.file(m.to) - Sq.file(m.from)) == 2) {
            val rank = Sq.rank(m.from)
            if (Sq.file(m.to) == 6) { b[Sq.of(5, rank)] = b[Sq.of(7, rank)]; b[Sq.of(7, rank)] = 0 }
            else { b[Sq.of(3, rank)] = b[Sq.of(0, rank)]; b[Sq.of(0, rank)] = 0 }
        }
        var rights = castling
        fun touch(s: Int) {
            when (s) {
                0 -> rights = rights and 2.inv()
                7 -> rights = rights and 1.inv()
                56 -> rights = rights and 8.inv()
                63 -> rights = rights and 4.inv()
                4 -> rights = rights and 3.inv()
                60 -> rights = rights and 12.inv()
            }
        }
        touch(m.from)
        touch(m.to)
        val reset = type == Pc.P || captured != 0
        return Position(b, !whiteToMove, rights, newEp, if (reset) 0 else halfmove + 1, if (white) fullmove else fullmove + 1)
    }

    /** The position after the side to move passes (used by null-move pruning only). */
    fun passTurn(): Position = Position(board, !whiteToMove, castling, -1, halfmove + 1, fullmove)

    /** All legal moves. */
    fun legalMoves(): List<Move> {
        val mover = whiteToMove
        val out = ArrayList<Move>(40)
        for (m in pseudoMoves()) {
            val next = play(m)
            val k = next.kingSquare(mover)
            if (k >= 0 && !next.isAttacked(k, !mover)) out += m
        }
        return out
    }

    fun legalMovesFrom(sq: Int): List<Move> = legalMoves().filter { it.from == sq }

    fun isLegal(m: Move): Boolean = legalMoves().contains(m)

    fun isCapture(m: Move): Boolean {
        if (board[m.to] != 0) return true
        return Pc.type(board[m.from]) == Pc.P && m.to == ep && Sq.file(m.from) != Sq.file(m.to)
    }

    fun isCheckmate(): Boolean = inCheck() && legalMoves().isEmpty()
    fun isStalemate(): Boolean = !inCheck() && legalMoves().isEmpty()

    /** Neither side can possibly mate: bare kings, one minor piece, or bishops all on one colour. */
    fun insufficientMaterial(): Boolean {
        var minors = 0
        val bishopColors = HashSet<Int>()
        var knights = 0
        for (i in 0 until 64) {
            val t = Pc.type(board[i])
            when (t) {
                Pc.P, Pc.R, Pc.Q -> return false
                Pc.N -> { minors++; knights++ }
                Pc.B -> { minors++; bishopColors += (Sq.file(i) + Sq.rank(i)) and 1 }
            }
        }
        if (minors <= 1) return true
        return knights == 0 && bishopColors.size == 1
    }

    /** Identity of the position for repetition: pieces, side, rights and a capturable en passant square. */
    fun key(): String {
        val sb = StringBuilder(80)
        for (i in 0 until 64) sb.append(Pc.toChar(board[i]))
        sb.append(if (whiteToMove) 'w' else 'b').append(castling)
        if (ep >= 0 && epCapturable()) sb.append(ep)
        return sb.toString()
    }

    private fun epCapturable(): Boolean {
        val pawn = Pc.make(Pc.P, whiteToMove)
        val rank = if (whiteToMove) 4 else 3
        val f = Sq.file(ep)
        for (df in intArrayOf(-1, 1)) {
            val nf = f + df
            if (nf in 0..7 && board[Sq.of(nf, rank)] == pawn) {
                if (legalMoves().any { it.from == Sq.of(nf, rank) && it.to == ep }) return true
            }
        }
        return false
    }

    /** A 64-bit fingerprint of pieces, side to move, castling rights and en passant file. */
    fun hash(): Long {
        var h = 0L
        for (i in 0 until 64) {
            val p = board[i]
            if (p != 0) h = h xor Zobrist.piece[p * 64 + i]
        }
        if (!whiteToMove) h = h xor Zobrist.side
        h = h xor Zobrist.castling[castling]
        if (ep >= 0) h = h xor Zobrist.epFile[Sq.file(ep)]
        return h
    }

    fun toFen(): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = board[Sq.of(file, rank)]
                if (p == 0) empty++ else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    sb.append(Pc.toChar(p))
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ').append(if (whiteToMove) 'w' else 'b').append(' ')
        if (castling == 0) sb.append('-') else {
            if (castling and 1 != 0) sb.append('K')
            if (castling and 2 != 0) sb.append('Q')
            if (castling and 4 != 0) sb.append('k')
            if (castling and 8 != 0) sb.append('q')
        }
        sb.append(' ').append(if (ep >= 0) Sq.name(ep) else "-")
        sb.append(' ').append(halfmove).append(' ').append(fullmove)
        return sb.toString()
    }

    override fun toString(): String = toFen()

    companion object {
        val KNIGHT = arrayOf(intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2), intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2))
        val KING = arrayOf(intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(0, 1), intArrayOf(-1, 1), intArrayOf(-1, 0), intArrayOf(-1, -1), intArrayOf(0, -1), intArrayOf(1, -1))
        val DIAG = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))
        val ORTHO = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))

        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun start(): Position = fromFen(START_FEN)!!

        /** Parses a FEN string; null when it is malformed or has no kings. */
        fun fromFen(fen: String): Position? {
            val parts = fen.trim().split(Regex("\\s+"))
            if (parts.size < 2) return null
            val rows = parts[0].split("/")
            if (rows.size != 8) return null
            val b = IntArray(64)
            for ((i, row) in rows.withIndex()) {
                val rank = 7 - i
                var file = 0
                for (c in row) {
                    if (c.isDigit()) file += c - '0'
                    else {
                        val p = Pc.fromChar(c)
                        if (p == 0 || file > 7) return null
                        b[Sq.of(file, rank)] = p
                        file++
                    }
                }
                if (file != 8) return null
            }
            if (b.count { it == Pc.K } != 1 || b.count { it == Pc.K + Pc.BLACK } != 1) return null
            val white = when (parts[1]) { "w" -> true; "b" -> false; else -> return null }
            var rights = 0
            val cs = parts.getOrElse(2) { "-" }
            if ('K' in cs) rights = rights or 1
            if ('Q' in cs) rights = rights or 2
            if ('k' in cs) rights = rights or 4
            if ('q' in cs) rights = rights or 8
            val ep = parts.getOrElse(3) { "-" }.let { if (it == "-") -1 else Sq.parse(it) }
            val half = parts.getOrElse(4) { "0" }.toIntOrNull() ?: 0
            val full = parts.getOrElse(5) { "1" }.toIntOrNull() ?: 1
            return Position(b, white, rights, ep, half, full.coerceAtLeast(1))
        }
    }
}

private object Zobrist {
    private val rnd = java.util.Random(0x5EEDC0DEL)
    val piece = LongArray(15 * 64) { rnd.nextLong() }
    val side = rnd.nextLong()
    val castling = LongArray(16) { rnd.nextLong() }
    val epFile = LongArray(8) { rnd.nextLong() }
}
