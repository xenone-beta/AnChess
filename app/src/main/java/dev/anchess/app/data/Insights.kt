package dev.anchess.app.data

import dev.anchess.app.chess.Game
import dev.anchess.app.chess.Opening
import dev.anchess.app.chess.Openings
import dev.anchess.app.chess.Position

/** Results against one computer opponent. */
data class VsBot(val botId: Int, val wins: Int, val draws: Int, val losses: Int) {
    val games: Int get() = wins + draws + losses
}

/** Facts worked out from the saved game history. */
data class Insights(
    val whiteGames: Int,
    val whiteWins: Int,
    val blackGames: Int,
    val blackWins: Int,
    val avgMoves: Int,
    val vsBots: List<VsBot>,
    val favOpening: Opening?,
    val favOpeningCount: Int,
    val checkmates: Int,
) {
    companion object {
        val EMPTY = Insights(0, 0, 0, 0, 0, emptyList(), null, 0, 0)

        /** Only games against the computer count; [history] is newest first. */
        fun of(history: List<GameRecord>): Insights {
            val mine = history.filter { it.mode == "bot" && it.result != "*" && it.uci.size >= 2 }
            if (mine.isEmpty()) return EMPTY
            var wg = 0; var ww = 0; var bg = 0; var bw = 0; var plies = 0; var mates = 0
            val perBot = LinkedHashMap<Int, IntArray>()
            val openings = HashMap<Opening, Int>()
            for (g in mine) {
                val won = (g.result == "1-0" && g.playerWhite) || (g.result == "0-1" && !g.playerWhite)
                val draw = g.result == "1/2-1/2"
                if (g.playerWhite) { wg++; if (won) ww++ } else { bg++; if (won) bw++ }
                plies += g.uci.size
                if (won && g.reason == "CHECKMATE") mates++
                val row = perBot.getOrPut(g.botId) { IntArray(3) }
                if (won) row[0]++ else if (draw) row[1]++ else row[2]++
                if (g.startFen == Position.START_FEN) {
                    val sans = Game.fromUci(g.startFen, g.uci.take(14)).sans
                    Openings.detect(sans)?.let { openings[it] = (openings[it] ?: 0) + 1 }
                }
            }
            val fav = openings.entries.maxByOrNull { it.value }
            return Insights(
                wg, ww, bg, bw, (plies / mine.size + 1) / 2,
                perBot.entries.sortedBy { it.key }.map { VsBot(it.key, it.value[0], it.value[1], it.value[2]) },
                fav?.key, fav?.value ?: 0, mates,
            )
        }
    }
}

/** Things to earn. [needed] is a short rule so the screen can show how far along the player is. */
enum class Badge { FIRST_WIN, TEN_GAMES, FIFTY_GAMES, STREAK_3, STREAK_5, MATE, BEAT_MID, BEAT_TOP, RATING_1000, RATING_1400, PUZZLES_10, PUZZLES_50, PUZZLE_STREAK_5;

    fun earned(st: Stats, ins: Insights): Boolean = when (this) {
        FIRST_WIN -> st.wins >= 1
        TEN_GAMES -> st.games >= 10
        FIFTY_GAMES -> st.games >= 50
        STREAK_3 -> st.bestWinStreak >= 3
        STREAK_5 -> st.bestWinStreak >= 5
        MATE -> ins.checkmates >= 1
        BEAT_MID -> st.bestWinElo >= 1200
        BEAT_TOP -> st.bestWinElo >= 2100
        RATING_1000 -> st.peak >= 1000
        RATING_1400 -> st.peak >= 1400
        PUZZLES_10 -> st.puzzlesSolved >= 10
        PUZZLES_50 -> st.puzzlesSolved >= 50
        PUZZLE_STREAK_5 -> st.bestStreak >= 5
    }
}

/** Rank names by rating: index 0 to 5, and the rating where the next one starts. */
object Ranks {
    private val LIMITS = intArrayOf(600, 1000, 1400, 1800, 2200)
    fun index(rating: Int): Int = LIMITS.count { rating >= it }
    fun floor(i: Int): Int = if (i == 0) 100 else LIMITS[i - 1]
    /** The rating that unlocks the next rank, or null at the top. */
    fun next(i: Int): Int? = LIMITS.getOrNull(i)
}
