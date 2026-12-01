package dev.anchess.app.chess

import kotlin.math.exp

enum class MoveLabel { BOOK, BEST, EXCELLENT, GOOD, INACCURACY, MISTAKE, BLUNDER }

class MoveReview(
    /** 0-based index of the move in the game. */
    val index: Int,
    val san: String,
    val whiteMove: Boolean,
    /** Evaluation after the move in centipawns from White's view (mate scores are clipped). */
    val evalAfter: Int,
    val bestMove: Move?,
    val bestSan: String,
    val label: MoveLabel,
    /** Chance of winning lost by this move, in percent points. */
    val winLoss: Double,
)

class ReviewResult(
    val moves: List<MoveReview>,
    /** Evaluation before the first move, from White's view. */
    val startEval: Int,
    val whiteAccuracy: Double,
    val blackAccuracy: Double,
) {
    fun count(white: Boolean, label: MoveLabel) = moves.count { it.whiteMove == white && it.label == label }
}

/** Grades each move of a game by how much winning chance it gave away against the engine's best move. */
object Review {

    private const val CAP = 1500

    /** Winning chance in percent (0..100) for the side with centipawn score [cp]. */
    fun winPercent(cp: Int): Double {
        val c = cp.coerceIn(-CAP, CAP)
        return 50.0 + 50.0 * (2.0 / (1.0 + exp(-0.00368208 * c)) - 1.0)
    }

    private fun accuracy(loss: Double): Double = (103.1668 * exp(-0.04354 * loss) - 3.1669).coerceIn(0.0, 100.0)

    private fun clip(score: Int): Int = if (score > Bot.MATE - 200) CAP else if (score < -Bot.MATE + 200) -CAP else score.coerceIn(-CAP, CAP)

    /**
     * Reviews [game]. [onProgress] gets a fraction from 0 to 1 and returns false to stop early (the result is then null).
     */
    fun analyze(game: Game, depth: Int = 3, perMoveMs: Long = 600, onProgress: (Float) -> Boolean = { true }): ReviewResult? {
        val out = ArrayList<MoveReview>()
        val seen = HashSet<Long>()
        val bookDepth = Openings.bookDepth(game.sans)
        var startEval = 0
        val accW = ArrayList<Double>()
        val accB = ArrayList<Double>()
        for (i in game.moves.indices) {
            if (!onProgress(i.toFloat() / game.moves.size)) return null
            val pos = game.positions[i]
            val played = game.moves[i]
            val white = pos.whiteToMove
            val deadline = System.currentTimeMillis() + perMoveMs
            var scores: List<Pair<Move, Int>>? = null
            var first: Move? = null
            for (d in 1..depth) {
                val s = Bot.rootScores(pos, d, deadline, seen, 100_000_000, first) ?: break
                scores = s
                first = s.maxByOrNull { it.second }?.first
            }
            seen += pos.hash()
            val list = scores ?: emptyList()
            val best = list.maxByOrNull { it.second }
            val bestScore = best?.second ?: 0
            val playedScore = list.firstOrNull { it.first == played }?.second ?: bestScore
            val sign = if (white) 1 else -1
            if (i == 0) startEval = clip(bestScore) * sign
            val winBefore = winPercent(clip(bestScore))
            val winAfter = winPercent(clip(playedScore))
            val loss = (winBefore - winAfter).coerceAtLeast(0.0)
            val label = when {
                i < bookDepth -> MoveLabel.BOOK
                played == best?.first || loss < 0.5 -> MoveLabel.BEST
                loss < 2.0 -> MoveLabel.EXCELLENT
                loss < 5.0 -> MoveLabel.GOOD
                loss < 10.0 -> MoveLabel.INACCURACY
                loss < 20.0 -> MoveLabel.MISTAKE
                else -> MoveLabel.BLUNDER
            }
            val bestSan = best?.let { San.of(pos, it.first) } ?: ""
            out += MoveReview(i, game.sans[i], white, clip(playedScore) * sign, best?.first, bestSan, label, loss)
            (if (white) accW else accB) += accuracy(loss)
        }
        onProgress(1f)
        return ReviewResult(out, startEval, accW.average().let { if (it.isNaN()) 100.0 else it }, accB.average().let { if (it.isNaN()) 100.0 else it })
    }
}
