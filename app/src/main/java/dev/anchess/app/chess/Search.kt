package dev.anchess.app.chess

import kotlin.random.Random

/** How a computer opponent plays: how deep it looks, how long it thinks and how often it errs. */
data class BotLevel(
    val id: Int,
    val name: String,
    /** A rough strength label for display; the levels are tuned by feel, not rated. */
    val elo: Int,
    val depth: Int,
    val timeMs: Long,
    /** Moves within this many centipawns of the best may be chosen. */
    val margin: Int,
    /** Chance of playing a random legal move instead. */
    val blunder: Double,
) {
    companion object {
        val ALL = listOf(
            BotLevel(1, "Pip", 300, 1, 150, 400, 0.45),
            BotLevel(2, "Mabel", 500, 1, 150, 250, 0.25),
            BotLevel(3, "Otis", 700, 2, 250, 160, 0.12),
            BotLevel(4, "Juno", 900, 3, 400, 90, 0.05),
            BotLevel(5, "Rex", 1200, 4, 600, 50, 0.02),
            BotLevel(6, "Sasha", 1500, 5, 900, 20, 0.0),
            BotLevel(7, "Viktor", 1800, 6, 1500, 10, 0.0),
            BotLevel(8, "Orion", 2100, 8, 2500, 0, 0.0),
        )
        fun byId(id: Int) = ALL.firstOrNull { it.id == id } ?: ALL[3]
    }
}

/** A small alpha-beta searcher: good enough to be a decent opponent and to grade moves. */
object Bot {
    const val MATE = 100_000
    private const val INF = 1_000_000

    private val PST = arrayOf(
        IntArray(64),
        intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0, 50, 50, 50, 50, 50, 50, 50, 50, 10, 10, 20, 30, 30, 20, 10, 10, 5, 5, 10, 25, 25, 10, 5, 5,
            0, 0, 0, 20, 20, 0, 0, 0, 5, -5, -10, 0, 0, -10, -5, 5, 5, 10, 10, -20, -20, 10, 10, 5, 0, 0, 0, 0, 0, 0, 0, 0,
        ),
        intArrayOf(
            -50, -40, -30, -30, -30, -30, -40, -50, -40, -20, 0, 0, 0, 0, -20, -40, -30, 0, 10, 15, 15, 10, 0, -30, -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30, -30, 5, 10, 15, 15, 10, 5, -30, -40, -20, 0, 5, 5, 0, -20, -40, -50, -40, -30, -30, -30, -30, -40, -50,
        ),
        intArrayOf(
            -20, -10, -10, -10, -10, -10, -10, -20, -10, 0, 0, 0, 0, 0, 0, -10, -10, 0, 5, 10, 10, 5, 0, -10, -10, 5, 5, 10, 10, 5, 5, -10,
            -10, 0, 10, 10, 10, 10, 0, -10, -10, 10, 10, 10, 10, 10, 10, -10, -10, 5, 0, 0, 0, 0, 5, -10, -20, -10, -10, -10, -10, -10, -10, -20,
        ),
        intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0, 5, 10, 10, 10, 10, 10, 10, 5, -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5, 0, 0, 0, 5, 5, 0, 0, 0,
        ),
        intArrayOf(
            -20, -10, -10, -5, -5, -10, -10, -20, -10, 0, 0, 0, 0, 0, 0, -10, -10, 0, 5, 5, 5, 5, 0, -10, -5, 0, 5, 5, 5, 5, 0, -5,
            0, 0, 5, 5, 5, 5, 0, -5, -10, 5, 5, 5, 5, 5, 0, -10, -10, 0, 5, 0, 0, 0, 0, -10, -20, -10, -10, -5, -5, -10, -10, -20,
        ),
        intArrayOf(
            -30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30,
            -20, -30, -30, -40, -40, -30, -30, -20, -10, -20, -20, -20, -20, -20, -20, -10, 20, 20, 0, 0, 0, 0, 20, 20, 20, 30, 10, 0, 0, 10, 30, 20,
        ),
    )

    private val KING_END = intArrayOf(
        -50, -40, -30, -20, -20, -30, -40, -50, -30, -20, -10, 0, 0, -10, -20, -30, -30, -10, 20, 30, 30, 20, -10, -30, -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30, -30, -10, 20, 30, 30, 20, -10, -30, -30, -30, 0, 0, 0, 0, -30, -30, -50, -30, -30, -30, -30, -30, -30, -50,
    )

    /** Static evaluation in centipawns from the point of view of the side to move. */
    fun evaluate(pos: Position): Int {
        var score = 0
        var wMat = 0
        var bMat = 0
        var wBishops = 0
        var bBishops = 0
        var wPawns = 0
        var bPawns = 0
        val b = pos.board
        for (i in 0 until 64) {
            val p = b[i]
            if (p == 0) continue
            val t = Pc.type(p)
            if (t == Pc.K) continue
            if (Pc.isWhite(p)) {
                wMat += Pc.VALUE[t]
                if (t == Pc.B) wBishops++
                if (t == Pc.P) wPawns++
            } else {
                bMat += Pc.VALUE[t]
                if (t == Pc.B) bBishops++
                if (t == Pc.P) bPawns++
            }
        }
        val endgame = wMat + bMat < 2600
        for (i in 0 until 64) {
            val p = b[i]
            if (p == 0) continue
            val t = Pc.type(p)
            val white = Pc.isWhite(p)
            // tables are written from White's side with rank 8 first
            val idx = if (white) (7 - Sq.rank(i)) * 8 + Sq.file(i) else Sq.rank(i) * 8 + Sq.file(i)
            val v = if (t == Pc.K) {
                if (endgame) KING_END[idx] else PST[Pc.K][idx]
            } else Pc.VALUE[t] + PST[t][idx]
            score += if (white) v else -v
        }
        if (wBishops >= 2) score += 30
        if (bBishops >= 2) score -= 30
        // Mop-up: a lone king with no pawns is driven to the edge and the strong king walks over.
        run {
            val diff = wMat - bMat
            if (diff >= 300 && bPawns == 0 && bMat <= 330) score += mopUp(pos.kingSquare(true), pos.kingSquare(false))
            if (-diff >= 300 && wPawns == 0 && wMat <= 330) score -= mopUp(pos.kingSquare(false), pos.kingSquare(true))
        }
        score += 10
        return if (pos.whiteToMove) score else -score
    }

    private fun mopUp(strongKing: Int, weakKing: Int): Int {
        if (strongKing < 0 || weakKing < 0) return 0
        val wf = Sq.file(weakKing)
        val wr = Sq.rank(weakKing)
        val centerDist = maxOf(3 - wf, wf - 4) .coerceAtLeast(0) + maxOf(3 - wr, wr - 4).coerceAtLeast(0)
        val kingDist = kotlin.math.abs(Sq.file(strongKing) - wf) + kotlin.math.abs(Sq.rank(strongKing) - wr)
        return 10 * centerDist + 4 * (14 - kingDist)
    }

    private fun orderScore(pos: Position, m: Move): Int {
        var s = 0
        val victim = pos.at(m.to)
        val mover = Pc.type(pos.at(m.from))
        if (victim != 0) s += 10 * Pc.VALUE[Pc.type(victim)] - mover
        else if (mover == Pc.P && Sq.file(m.from) != Sq.file(m.to)) s += 1000 - 1
        if (m.promo != 0) s += Pc.VALUE[m.promo]
        return s
    }

    private fun ordered(pos: Position, moves: List<Move>, first: Move? = null): List<Move> {
        return moves.sortedByDescending { if (first != null && it == first) Int.MAX_VALUE else orderScore(pos, it) }
    }

    private fun pack(m: Move): Int = m.from or (m.to shl 6) or (m.promo shl 12)
    private fun unpack(v: Int): Move? = if (v == 0) null else Move(v and 63, (v shr 6) and 63, (v shr 12) and 7)

    /** A fixed-size transposition table; one per search so threads never share it. */
    class Table(bits: Int = 16) {
        private val mask = (1 shl bits) - 1
        val keys = LongArray(1 shl bits)
        val scores = IntArray(1 shl bits)
        /** depth in bits 0..7, bound kind in 8..9 (1 exact, 2 lower, 3 upper), move from bit 10. */
        val meta = IntArray(1 shl bits)
        fun slot(hash: Long) = (hash.toInt() xor (hash ushr 32).toInt()) and mask
    }

    /** One search run. Stops quietly when its deadline passes ([aborted] becomes true). */
    class Searcher(private val deadline: Long, private val earlier: Set<Long>, private val tt: Table = Table()) {
        var aborted = false
        var nodes = 0L
        private val path = LongArray(256)
        private val killers = Array(128) { IntArray(2) }
        private val history = Array(2) { IntArray(64 * 64) }

        private fun timeUp(): Boolean {
            if (deadline == Long.MAX_VALUE) return false
            if ((nodes and 1023L) == 0L && System.currentTimeMillis() >= deadline) aborted = true
            return aborted
        }

        private fun repeated(hash: Long, ply: Int): Boolean {
            var i = ply - 2
            while (i >= 0) { if (path[i] == hash) return true; i -= 2 }
            return hash in earlier
        }

        private fun hasPieces(pos: Position, white: Boolean): Boolean {
            for (i in 0 until 64) {
                val p = pos.board[i]
                if (p != 0 && Pc.isWhite(p) == white) {
                    val t = Pc.type(p)
                    if (t != Pc.P && t != Pc.K) return true
                }
            }
            return false
        }

        private fun moveScore(pos: Position, m: Move, ttMove: Int, ply: Int): Int {
            val code = pack(m)
            if (code == ttMove) return 10_000_000
            val victim = pos.at(m.to)
            val mover = Pc.type(pos.at(m.from))
            val capture = victim != 0 || (mover == Pc.P && Sq.file(m.from) != Sq.file(m.to))
            if (capture) {
                val v = if (victim != 0) Pc.VALUE[Pc.type(victim)] else 100
                return 1_000_000 + 10 * v - mover
            }
            if (m.promo != 0) return 900_000 + Pc.VALUE[m.promo]
            val k = killers[ply]
            if (k[0] == code) return 800_000
            if (k[1] == code) return 700_000
            return history[if (pos.whiteToMove) 0 else 1][m.from * 64 + m.to]
        }

        fun search(pos: Position, depth: Int, alphaIn: Int, beta: Int, ply: Int, allowNull: Boolean = true): Int {
            nodes++
            if (timeUp()) return 0
            val hash = pos.hash()
            path[ply] = hash
            if (ply > 0 && (pos.halfmove >= 100 || repeated(hash, ply))) return 0
            if (ply >= 120) return evaluate(pos)
            var alpha = alphaIn
            val inCheck = pos.inCheck()
            val d = if (inCheck && ply < 40) depth + 1 else depth
            if (d <= 0) return quiesce(pos, alpha, beta, ply)

            val slot = tt.slot(hash)
            var ttMove = 0
            if (tt.keys[slot] == hash) {
                val meta = tt.meta[slot]
                ttMove = meta shr 10
                if (ply > 0 && (meta and 255) >= d) {
                    var s = tt.scores[slot]
                    if (s > MATE - 200) s -= ply else if (s < -MATE + 200) s += ply
                    when ((meta shr 8) and 3) {
                        1 -> return s
                        2 -> if (s >= beta) return s
                        3 -> if (s <= alpha) return s
                    }
                }
            }

            // null move: if passing still beats beta, this node is not worth searching in full
            if (allowNull && !inCheck && d >= 3 && ply > 0 && beta < MATE - 200 && hasPieces(pos, pos.whiteToMove)) {
                if (evaluate(pos) >= beta) {
                    val r = if (d >= 6) 3 else 2
                    val s = -search(pos.passTurn(), d - 1 - r, -beta, -beta + 1, ply + 1, false)
                    if (aborted) return 0
                    if (s >= beta) return beta
                }
            }

            val pseudo = ArrayList(pos.pseudoMoves())
            val n = pseudo.size
            val scores = IntArray(n) { moveScore(pos, pseudo[it], ttMove, ply) }
            val mover = pos.whiteToMove
            var best = -INF
            var bestMove = 0
            var legal = 0
            var kind = 3
            for (i in 0 until n) {
                // pick the best remaining move
                var bi = i
                for (j in i + 1 until n) if (scores[j] > scores[bi]) bi = j
                val m = pseudo[bi]
                val sc = scores[bi]
                scores[bi] = scores[i]; pseudo[bi] = pseudo[i]; pseudo[i] = m; scores[i] = sc

                val next = pos.play(m)
                val ks = next.kingSquare(mover)
                if (ks < 0 || next.isAttacked(ks, !mover)) continue
                legal++
                val quiet = sc < 700_000 && m.promo == 0
                var score: Int
                if (legal == 1) {
                    score = -search(next, d - 1, -beta, -alpha, ply + 1)
                } else {
                    var reduce = 0
                    if (d >= 3 && legal > 3 && quiet && !inCheck) reduce = if (legal > 8) 2 else 1
                    score = -search(next, d - 1 - reduce, -alpha - 1, -alpha, ply + 1)
                    if (!aborted && score > alpha && reduce > 0) score = -search(next, d - 1, -alpha - 1, -alpha, ply + 1)
                    if (!aborted && score > alpha && score < beta) score = -search(next, d - 1, -beta, -alpha, ply + 1)
                }
                if (aborted) return 0
                if (score > best) { best = score; bestMove = pack(m) }
                if (score > alpha) { alpha = score; kind = 1 }
                if (alpha >= beta) {
                    kind = 2
                    if (quiet) {
                        val k = killers[ply]
                        if (k[0] != pack(m)) { k[1] = k[0]; k[0] = pack(m) }
                        history[if (mover) 0 else 1][m.from * 64 + m.to] += d * d
                    }
                    break
                }
            }
            if (legal == 0) return if (inCheck) -MATE + ply else 0

            var stored = best
            if (stored > MATE - 200) stored += ply else if (stored < -MATE + 200) stored -= ply
            tt.keys[slot] = hash
            tt.scores[slot] = stored
            tt.meta[slot] = (bestMove shl 10) or (kind shl 8) or d.coerceAtMost(255)
            return best
        }

        private fun quiesce(pos: Position, alphaIn: Int, beta: Int, ply: Int): Int {
            nodes++
            if (timeUp()) return 0
            var alpha = alphaIn
            val stand = evaluate(pos)
            if (stand >= beta) return stand
            if (ply >= 100) return stand
            if (stand > alpha) alpha = stand
            val mover = pos.whiteToMove
            for (m in ordered(pos, pos.pseudoMoves(capturesOnly = true))) {
                val next = pos.play(m)
                val k = next.kingSquare(mover)
                if (k < 0 || next.isAttacked(k, !mover)) continue
                val score = -quiesce(next, -beta, -alpha, ply + 1)
                if (aborted) return 0
                if (score >= beta) return score
                if (score > alpha) alpha = score
            }
            return alpha
        }
    }

    /**
     * Scores every root move at [depth]. Scores are from the side to move's view. With a [margin] only moves within it
     * of the best are exact; the others are upper bounds. Returns null when [deadline] passed before the search finished.
     */
    fun rootScores(
        pos: Position, depth: Int, deadline: Long, earlier: Set<Long>, margin: Int, first: Move? = null,
        table: Table = Table(),
    ): List<Pair<Move, Int>>? {
        val moves = ordered(pos, pos.legalMoves(), first)
        if (moves.isEmpty()) return emptyList()
        val searcher = Searcher(if (depth <= 1) Long.MAX_VALUE else deadline, earlier, table)
        val out = ArrayList<Pair<Move, Int>>(moves.size)
        var best = -INF
        for (m in moves) {
            val floor = if (margin >= INF / 2) -INF else if (best == -INF) -INF else best - margin - 1
            val score = -searcher.search(pos.play(m), depth - 1, -INF, -floor, 1)
            if (searcher.aborted) return null
            out += m to score
            if (score > best) best = score
        }
        return out
    }

    /** The best score and move found within [timeMs] or [maxDepth]. */
    fun best(pos: Position, maxDepth: Int, timeMs: Long, earlier: Set<Long> = emptySet()): Pair<Move, Int>? {
        val deadline = System.currentTimeMillis() + timeMs
        val table = Table()
        var result: Pair<Move, Int>? = null
        var first: Move? = null
        for (d in 1..maxDepth) {
            val scores = rootScores(pos, d, deadline, earlier, 0, first, table) ?: break
            if (scores.isEmpty()) return null
            val top = scores.maxByOrNull { it.second }!!
            result = top
            first = top.first
            if (kotlin.math.abs(top.second) > MATE - 200) break
        }
        return result
    }

    /** Picks the opponent's move for [level]. [earlier] holds hashes of positions already seen in the game. */
    fun choose(pos: Position, level: BotLevel, earlier: Set<Long>, random: Random = Random.Default): Move? {
        val legal = pos.legalMoves()
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal[0]
        if (level.blunder > 0 && random.nextDouble() < level.blunder) {
            return legal[random.nextInt(legal.size)]
        }
        val deadline = System.currentTimeMillis() + level.timeMs
        val table = Table()
        var scores: List<Pair<Move, Int>>? = null
        var first: Move? = null
        for (d in 1..level.depth) {
            val s = rootScores(pos, d, deadline, earlier, level.margin.coerceAtLeast(12), first, table) ?: break
            scores = s
            first = s.maxByOrNull { it.second }?.first
            if (s.any { it.second > MATE - 200 }) break
        }
        val list = scores ?: return legal[random.nextInt(legal.size)]
        val top = list.maxOf { it.second }
        if (top > MATE - 200) return list.first { it.second == top }.first
        val spread = level.margin.coerceAtLeast(12)
        val pool = list.filter { it.second >= top - spread }
        return pool[random.nextInt(pool.size)].first
    }
}
