package dev.anchess.app.data

import org.json.JSONArray
import org.json.JSONObject

data class Settings(
    val theme: Int = 0,
    val legalDots: Boolean = true,
    val coords: Boolean = true,
    val lastMove: Boolean = true,
    val haptics: Boolean = true,
    val autoQueen: Boolean = false,
    val confirmResign: Boolean = true,
)

data class Stats(
    val rating: Int = 800,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val puzzleRating: Int = 800,
    val puzzlesSolved: Int = 0,
    val puzzleStreak: Int = 0,
    val bestStreak: Int = 0,
    val puzzleIndex: Int = 0,
    val name: String = "",
    val peak: Int = 800,
    /** Rating after each rating game, oldest first, for the chart. */
    val ratings: List<Int> = emptyList(),
    val since: Long = 0L,
    val winStreak: Int = 0,
    val bestWinStreak: Int = 0,
    /** Strength label of the strongest computer opponent beaten so far, 0 if none. */
    val bestWinElo: Int = 0,
    val puzzlePeak: Int = 800,
) {
    val games: Int get() = wins + draws + losses
}

/** A finished game kept in the history. [result] is the PGN result: 1-0, 0-1 or 1/2-1/2. */
data class GameRecord(
    val id: Long,
    val date: Long,
    val white: String,
    val black: String,
    val uci: List<String>,
    val startFen: String,
    val result: String,
    val reason: String,
    val mode: String,
    val botId: Int,
    val playerWhite: Boolean,
    val ratingDelta: Int,
)

/** A game that was left unfinished and can be resumed. */
data class SavedGame(
    val mode: String,
    val botId: Int,
    val playerWhite: Boolean,
    val startFen: String,
    val uci: List<String>,
    val baseMs: Long,
    val incMs: Long,
    val whiteMs: Long,
    val blackMs: Long,
)

const val NAME_MAX = 20
const val RATINGS_MAX = 80

object Json {
    fun settings(s: Settings): String = JSONObject()
        .put("theme", s.theme).put("legalDots", s.legalDots).put("coords", s.coords).put("lastMove", s.lastMove)
        .put("haptics", s.haptics).put("autoQueen", s.autoQueen).put("confirmResign", s.confirmResign).toString()

    fun settings(text: String?): Settings {
        val o = parse(text) ?: return Settings()
        return Settings(
            theme = o.optInt("theme", 0).coerceIn(0, 3),
            legalDots = o.optBoolean("legalDots", true),
            coords = o.optBoolean("coords", true),
            lastMove = o.optBoolean("lastMove", true),
            haptics = o.optBoolean("haptics", true),
            autoQueen = o.optBoolean("autoQueen", false),
            confirmResign = o.optBoolean("confirmResign", true),
        )
    }

    fun stats(s: Stats): String = JSONObject()
        .put("rating", s.rating).put("wins", s.wins).put("draws", s.draws).put("losses", s.losses)
        .put("puzzleRating", s.puzzleRating).put("puzzlesSolved", s.puzzlesSolved).put("puzzleStreak", s.puzzleStreak)
        .put("bestStreak", s.bestStreak).put("puzzleIndex", s.puzzleIndex)
        .put("name", s.name).put("peak", s.peak).put("ratings", s.ratings.joinToString(","))
        .put("since", s.since).put("winStreak", s.winStreak).put("bestWinStreak", s.bestWinStreak)
        .put("bestWinElo", s.bestWinElo).put("puzzlePeak", s.puzzlePeak).toString()

    fun stats(text: String?): Stats {
        val o = parse(text) ?: return Stats()
        return Stats(
            rating = o.optInt("rating", 800).coerceIn(100, 3500),
            wins = o.optInt("wins", 0).coerceAtLeast(0),
            draws = o.optInt("draws", 0).coerceAtLeast(0),
            losses = o.optInt("losses", 0).coerceAtLeast(0),
            puzzleRating = o.optInt("puzzleRating", 800).coerceIn(100, 3500),
            puzzlesSolved = o.optInt("puzzlesSolved", 0).coerceAtLeast(0),
            puzzleStreak = o.optInt("puzzleStreak", 0).coerceAtLeast(0),
            bestStreak = o.optInt("bestStreak", 0).coerceAtLeast(0),
            puzzleIndex = o.optInt("puzzleIndex", 0).coerceAtLeast(0),
            name = o.optString("name", "").take(NAME_MAX),
            peak = o.optInt("peak", o.optInt("rating", 800)).coerceIn(100, 3500),
            ratings = o.optString("ratings", "").split(",").mapNotNull { it.trim().toIntOrNull() }.takeLast(RATINGS_MAX),
            since = o.optLong("since", 0L),
            winStreak = o.optInt("winStreak", 0).coerceAtLeast(0),
            bestWinStreak = o.optInt("bestWinStreak", 0).coerceAtLeast(0),
            bestWinElo = o.optInt("bestWinElo", 0).coerceAtLeast(0),
            puzzlePeak = o.optInt("puzzlePeak", o.optInt("puzzleRating", 800)).coerceIn(100, 3500),
        )
    }

    private fun parse(text: String?): JSONObject? = if (text.isNullOrBlank()) null else runCatching { JSONObject(text) }.getOrNull()

    fun history(list: List<GameRecord>): String {
        val a = JSONArray()
        for (g in list) {
            a.put(
                JSONObject().put("id", g.id).put("date", g.date).put("white", g.white).put("black", g.black)
                    .put("uci", g.uci.joinToString(" ")).put("fen", g.startFen).put("result", g.result).put("reason", g.reason)
                    .put("mode", g.mode).put("bot", g.botId).put("pw", g.playerWhite).put("delta", g.ratingDelta),
            )
        }
        return a.toString()
    }

    fun history(text: String?): List<GameRecord> {
        if (text.isNullOrBlank()) return emptyList()
        val a = runCatching { JSONArray(text) }.getOrNull() ?: return emptyList()
        val out = ArrayList<GameRecord>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            out += GameRecord(
                o.optLong("id"), o.optLong("date"), o.optString("white"), o.optString("black"),
                o.optString("uci").split(" ").filter { it.isNotEmpty() }, o.optString("fen"), o.optString("result", "*"),
                o.optString("reason"), o.optString("mode", "bot"), o.optInt("bot", 4), o.optBoolean("pw", true), o.optInt("delta"),
            )
        }
        return out
    }

    fun saved(g: SavedGame?): String? = g?.let {
        JSONObject().put("mode", it.mode).put("bot", it.botId).put("pw", it.playerWhite).put("fen", it.startFen)
            .put("uci", it.uci.joinToString(" ")).put("base", it.baseMs).put("inc", it.incMs)
            .put("wms", it.whiteMs).put("bms", it.blackMs).toString()
    }

    fun saved(text: String?): SavedGame? {
        val o = parse(text) ?: return null
        return SavedGame(
            o.optString("mode", "bot"), o.optInt("bot", 4), o.optBoolean("pw", true), o.optString("fen"),
            o.optString("uci").split(" ").filter { it.isNotEmpty() },
            o.optLong("base"), o.optLong("inc"), o.optLong("wms"), o.optLong("bms"),
        )
    }
}
