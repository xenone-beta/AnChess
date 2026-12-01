package dev.anchess.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModelsTest {
    @Test fun settingsAndStatsSurviveSaving() {
        val s = Settings(theme = 2, legalDots = false, autoQueen = true)
        assertEquals(s, Json.settings(Json.settings(s)))
        val st = Stats(rating = 1234, wins = 3, draws = 1, losses = 2, puzzleRating = 900, puzzlesSolved = 7, puzzleStreak = 2, bestStreak = 5)
        assertEquals(st, Json.stats(Json.stats(st)))
    }

    @Test fun brokenTextFallsBackToDefaults() {
        assertEquals(Settings(), Json.settings("{not json"))
        assertEquals(Stats(), Json.stats(null))
        assertEquals(emptyList<GameRecord>(), Json.history("garbage"))
        assertNull(Json.saved("garbage"))
    }

    @Test fun historyAndSavedGameSurviveSaving() {
        val rec = GameRecord(1L, 2L, "You", "Rex", listOf("e2e4", "e7e5"), "", "1-0", "CHECKMATE", "bot", 5, true, 12)
        assertEquals(listOf(rec), Json.history(Json.history(listOf(rec))))
        val sv = SavedGame("bot", 4, false, "", listOf("e2e4"), 300_000, 2_000, 299_000, 300_000)
        assertEquals(sv, Json.saved(Json.saved(sv)))
    }
}
