package dev.anchess.app.chess

/** A "mate in N" puzzle: the side to move must force checkmate within [mateIn] moves. */
class Puzzle(val fen: String, val mateIn: Int) {
    /** A rough difficulty rating: longer mates and busier positions are harder. */
    val rating: Int get() = 600 + 350 * (mateIn - 1) + (Position.fromFen(fen)?.board?.count { it != 0 } ?: 20) * 8

    companion object {
        /** Parses lines like `2;fen...`; bad lines are skipped. */
        fun parseAll(text: String): List<Puzzle> = text.lineSequence().mapNotNull { line ->
            val parts = line.trim().split(';')
            if (parts.size != 2) return@mapNotNull null
            val n = parts[0].toIntOrNull() ?: return@mapNotNull null
            if (n !in 1..4 || Position.fromFen(parts[1]) == null) return@mapNotNull null
            Puzzle(parts[1], n)
        }.toList()
    }
}

sealed class PuzzleStep {
    object Wrong : PuzzleStep()
    object Solved : PuzzleStep()
    /** A correct move; the defender answered with [reply] and the puzzle goes on. */
    class Continue(val move: Move, val reply: Move) : PuzzleStep()
}

/** One attempt at a puzzle. The solution is found by search, so any move that still forces mate counts as right. */
class PuzzleRun(val puzzle: Puzzle) {
    var position: Position = Position.fromFen(puzzle.fen)!!
        private set
    var movesLeft: Int = puzzle.mateIn
        private set
    var mistakes = 0
        private set
    var hintsUsed = 0
        private set
    val userIsWhite: Boolean = position.whiteToMove
    val played = ArrayList<Move>()

    fun step(m: Move): PuzzleStep {
        if (!position.isLegal(m)) return PuzzleStep.Wrong
        val next = position.play(m)
        if (!Mate.winsAfter(next, movesLeft)) { mistakes++; return PuzzleStep.Wrong }
        played += m
        if (next.legalMoves().isEmpty()) { position = next; return PuzzleStep.Solved }
        val reply = Mate.stubbornReply(next, movesLeft - 1) ?: run { position = next; return PuzzleStep.Solved }
        position = next.play(reply)
        movesLeft--
        played += reply
        return PuzzleStep.Continue(m, reply)
    }

    /** A move that keeps the forced mate; counts as a used hint. */
    fun hint(): Move? {
        hintsUsed++
        return Mate.matingMoves(position, movesLeft).firstOrNull()
    }
}
