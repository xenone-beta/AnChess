package dev.anchess.app.chess

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {

    private fun perft(p: Position, d: Int): Long {
        if (d == 0) return 1
        var n = 0L
        for (m in p.legalMoves()) n += perft(p.play(m), d - 1)
        return n
    }

    @Test fun perftStartPosition() {
        val p = Position.start()
        assertEquals(20L, perft(p, 1))
        assertEquals(400L, perft(p, 2))
        assertEquals(8902L, perft(p, 3))
    }

    @Test fun perftTrickyPositions() {
        val kiwipete = Position.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")!!
        assertEquals(2039L, perft(kiwipete, 2))
        assertEquals(97862L, perft(kiwipete, 3))
        val pos3 = Position.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")!!
        assertEquals(2812L, perft(pos3, 3))
        val pos5 = Position.fromFen("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8")!!
        assertEquals(1486L, perft(pos5, 2))
    }

    @Test fun fenRoundTrip() {
        val fen = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"
        assertEquals(fen, Position.fromFen(fen)!!.toFen())
        assertNull(Position.fromFen("nonsense"))
        assertNull(Position.fromFen("8/8/8/8/8/8/8/8 w - - 0 1"))
    }

    @Test fun foolsMateIsCheckmate() {
        val g = Game()
        for (s in listOf("f3", "e5", "g4", "Qh4#")) assertTrue(s, g.play(San.parse(g.position, s)!!))
        assertEquals(Outcome.BLACK_WINS, g.outcome)
        assertEquals(EndReason.CHECKMATE, g.reason)
        assertFalse(g.play(Move.parse("a2a3")!!))
    }

    @Test fun stalemateIsADraw() {
        val g = Game("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(Outcome.DRAW, g.outcome)
        assertEquals(EndReason.STALEMATE, g.reason)
    }

    @Test fun insufficientMaterialIsADraw() {
        assertEquals(EndReason.INSUFFICIENT, Game("8/8/4k3/8/8/3K4/8/6B1 w - - 0 1").reason)
        assertEquals(EndReason.NONE, Game("8/8/4k3/8/8/3K4/4P3/8 w - - 0 1").reason)
    }

    @Test fun threefoldRepetition() {
        val g = Game()
        repeat(2) { for (s in listOf("Nf3", "Nf6", "Ng1", "Ng8")) g.play(San.parse(g.position, s)!!) }
        assertEquals(EndReason.REPETITION, g.reason)
        assertEquals(Outcome.DRAW, g.outcome)
    }

    @Test fun castlingEnPassantAndPromotion() {
        val g = Game()
        for (s in listOf("e4", "a6", "e5", "d5", "exd6", "Nf6", "Nf3", "e6", "Bc4", "Be7", "O-O")) assertTrue(s, g.play(San.parse(g.position, s)!!))
        assertEquals('K', Pc.toChar(g.position.at(Sq.parse("g1"))))
        assertEquals('R', Pc.toChar(g.position.at(Sq.parse("f1"))))
        val promo = Game("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        assertTrue(promo.play(Move.parse("a7a8q")!!))
        assertEquals('Q', Pc.toChar(promo.position.at(Sq.parse("a8"))))
    }

    @Test fun sanDisambiguationAndPgnRoundTrip() {
        val g = Game("k7/8/8/8/8/8/K7/R6R w - - 0 1")
        assertEquals("Rad1", San.of(g.position, Move.parse("a1d1")!!))
        assertEquals("Rhd1", San.of(g.position, Move.parse("h1d1")!!))
        val game = Game()
        for (s in "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7".split(" ")) game.play(San.parse(game.position, s)!!)
        val pgn = Pgn.export(game, mapOf("White" to "A", "Black" to "B"))
        val back = Pgn.parse(pgn)!!
        assertEquals(game.sans, back.game.sans)
        assertNull(Pgn.parse("nothing here"))
    }

    @Test fun botFindsMateInOneAndPlaysLegalGames() {
        val p = Position.fromFen("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1")!!
        assertEquals("a1a8", Bot.best(p, 3, 2000)!!.first.uci())
        val rnd = Random(3)
        val g = Game()
        while (g.outcome == Outcome.ONGOING && g.plyCount < 60) {
            val m = Bot.choose(g.position, BotLevel.byId(2), g.positions.map { it.hash() }.toSet(), rnd)
            assertNotNull(m)
            assertTrue(g.play(m!!))
        }
    }

    @Test fun openingsAreLegalAndDetected() {
        for (o in Openings.ALL) {
            val g = Game()
            for (s in o.moves) assertTrue("${o.name} $s", g.play(San.parse(g.position, s)!!))
        }
        assertEquals("Sicilian: Najdorf", Openings.detect("e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Be2".split(" "))!!.name)
        assertNull(Openings.detect(listOf("a3")))
    }

    @Test fun reviewMarksTheBlunder() {
        val g = Game()
        for (s in "e4 e5 Qh5 Nc6 Bc4 Nf6 Qxf7#".split(" ")) g.play(San.parse(g.position, s)!!)
        val r = Review.analyze(g, depth = 3, perMoveMs = 3000)!!
        assertEquals(MoveLabel.BLUNDER, r.moves[5].label)
        assertTrue(r.whiteAccuracy > r.blackAccuracy)
    }
}
