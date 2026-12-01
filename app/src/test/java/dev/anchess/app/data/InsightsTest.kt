package dev.anchess.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsTest {
    private val start = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    private fun rec(id: Long, uci: String, result: String, white: Boolean, bot: Int, reason: String = "RESIGN") =
        GameRecord(id, id, "You", "Bot", uci.split(" "), start, result, reason, "bot", bot, white, 0)

    @Test
    fun countsColorsBotsAndOpenings() {
        val italian = "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5"
        val list = listOf(
            rec(1, italian, "1-0", true, 3, "CHECKMATE"),
            rec(2, italian, "1/2-1/2", true, 3),
            rec(3, "e2e4 e7e5", "1-0", false, 4),
        )
        val ins = Insights.of(list)
        assertEquals(2, ins.whiteGames)
        assertEquals(1, ins.whiteWins)
        assertEquals(1, ins.blackGames)
        assertEquals(0, ins.blackWins)
        assertEquals(1, ins.checkmates)
        assertEquals(2, ins.vsBots.size)
        assertEquals(1, ins.vsBots[0].wins)
        assertEquals(1, ins.vsBots[0].draws)
        assertEquals(1, ins.vsBots[1].losses)
        assertNotNull(ins.favOpening)
        assertTrue(ins.favOpeningCount >= 2)
    }

    @Test
    fun emptyHistoryIsEmpty() {
        assertEquals(Insights.EMPTY, Insights.of(emptyList()))
    }

    @Test
    fun ranksAndBadges() {
        assertEquals(0, Ranks.index(800 - 300))
        assertEquals(2, Ranks.index(1000))
        assertEquals(5, Ranks.index(2500))
        assertEquals(null, Ranks.next(5))
        val st = Stats(wins = 1, bestWinStreak = 3, peak = 1100)
        assertTrue(Badge.FIRST_WIN.earned(st, Insights.EMPTY))
        assertTrue(Badge.STREAK_3.earned(st, Insights.EMPTY))
        assertTrue(Badge.RATING_1000.earned(st, Insights.EMPTY))
        assertTrue(!Badge.RATING_1400.earned(st, Insights.EMPTY))
    }
}
