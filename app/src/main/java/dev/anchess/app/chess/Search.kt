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
            BotLevel(1, "Pip", 300, 1, 200, 400, 0.45),
            BotLevel(2, "Mabel", 500, 1, 200, 250, 0.25),
            BotLevel(3, "Otis", 700, 2, 400, 160, 0.12),
            BotLevel(4, "Juno", 900, 2, 600, 90, 0.05),
            BotLevel(5, "Rex", 1200, 3, 900, 50, 0.02),
            BotLevel(6, "Sasha", 1500, 3, 1500, 20, 0.0),
            BotLevel(7, "Viktor", 1800, 4, 2500, 10, 0.0),
            BotLevel(8, "Orion", 2100, 6, 4000, 0, 0.0),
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

    /** One search run. Stops quietly when its deadline passes ([aborted] becomes true). */
    class Searcher(private val deadline: Long, private val earlier: Set<Long>) {
        var aborted = false
        var nodes = 0L
        private val path = LongArray(256)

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

        fun search(pos: Position, depth: Int, alphaIn: Int, beta: Int, ply: Int): Int {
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
            val moves = ordered(pos, pos.legalMoves())
            if (moves.isEmpty()) return if (inCheck) -MATE + ply else 0
            var best = -INF
            for (m in moves) {
                val score = -search(pos.play(m), d - 1, -beta, -alpha, ply + 1)
                if (aborted) return 0
                if (score > best) best = score
                if (score > alpha) alpha = score
                if (alpha >= beta) break
            }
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
    fun rootScores(pos: Position, depth: Int, deadline: Long, earlier: Set<Long>, margin: Int, first: Move? = null): List<Pair<Move, Int>>? {
        val moves = ordered(pos, pos.legalMoves(), first)
        if (moves.isEmpty()) return emptyList()
        val searcher = Searcher(if (depth <= 1) Long.MAX_VALUE else deadline, earlier)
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
        var result: Pair<Move, Int>? = null
        var first: Move? = null
        for (d in 1..maxDepth) {
            val scores = rootScores(pos, d, deadline, earlier, 0, first) ?: break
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
            // a blunder still avoids hanging mate in one now and then, so it looks human rather than silly
            return legal[random.nextInt(legal.size)]
        }
        val deadline = System.currentTimeMillis() + level.timeMs
        var scores: List<Pair<Move, Int>>? = null
        var first: Move? = null
        for (d in 1..level.depth) {
            val s = rootScores(pos, d, deadline, earlier, level.margin.coerceAtLeast(12), first) ?: break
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
