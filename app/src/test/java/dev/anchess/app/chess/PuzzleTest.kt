package dev.anchess.app.chess

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleTest {

    private fun load(): List<Puzzle> = Puzzle.parseAll(File("src/main/res/raw/puzzles.txt").readText())

    @Test fun everyPuzzleParses() {
        val all = load()
        assertTrue(all.size >= 150)
        for (n in 1..3) assertTrue("mate in $n", all.count { it.mateIn == n } >= 40)
    }

    @Test fun puzzlesAreSolvableAndPlayThroughToMate() {
        // a sample of every length; the full set was verified when it was generated
        val all = load()
        for (n in 1..3) {
            for (p in all.filter { it.mateIn == n }.take(6)) {
                val run = PuzzleRun(p)
                var guard = 0
                while (guard++ < 5) {
                    val move = Mate.matingMoves(run.position, run.movesLeft).firstOrNull() ?: break
                    val step = run.step(move)
                    if (step === PuzzleStep.Solved) break
                    assertTrue(step is PuzzleStep.Continue)
                }
                assertTrue(p.fen, run.position.isCheckmate())
            }
        }
    }

    @Test fun aWrongMoveIsRejected() {
        val p = Puzzle("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1", 1)
        val run = PuzzleRun(p)
        assertTrue(run.step(Move.parse("a1a7")!!) === PuzzleStep.Wrong)
        assertEquals(1, run.mistakes)
        assertTrue(run.step(Move.parse("a1a8")!!) === PuzzleStep.Solved)
    }
}
