package dev.anchess.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.anchess.app.chess.Bot
import dev.anchess.app.chess.BotLevel
import dev.anchess.app.chess.EndReason
import dev.anchess.app.chess.Game
import dev.anchess.app.chess.Move
import dev.anchess.app.chess.Outcome
import dev.anchess.app.chess.Pgn
import dev.anchess.app.chess.Position
import dev.anchess.app.chess.Puzzle
import dev.anchess.app.chess.PuzzleRun
import dev.anchess.app.chess.PuzzleStep
import dev.anchess.app.chess.Review
import dev.anchess.app.chess.ReviewResult
import dev.anchess.app.chess.San
import dev.anchess.app.data.NAME_MAX
import dev.anchess.app.data.RATINGS_MAX
import dev.anchess.app.data.GameRecord
import dev.anchess.app.data.PuzzleSource
import dev.anchess.app.data.SavedGame
import dev.anchess.app.data.Settings
import dev.anchess.app.data.Stats
import dev.anchess.app.data.Store
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A review that is running or done. */
class ReviewState(val game: Game, val title: String) {
    var progress by mutableStateOf(0f)
    var result: ReviewResult? by mutableStateOf(null)
}

/** A puzzle being solved. */
class PuzzleState(val puzzle: Puzzle, val run: PuzzleRun) {
    var tick by mutableStateOf(0)
    var status by mutableStateOf("playing")   // playing | solved | failed
    var clean by mutableStateOf(true)
    var hint: Move? by mutableStateOf(null)
    var lastMove: Move? by mutableStateOf(null)
    var wrongFlash by mutableStateOf(0)
    var ratingDelta by mutableStateOf(0)
    var busy by mutableStateOf(false)
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var settings by mutableStateOf(store.loadSettings())
        private set
    var stats by mutableStateOf(store.loadStats())
        private set
    var history by mutableStateOf(store.loadHistory())
        private set
    var saved by mutableStateOf(store.loadSaved())
        private set

    var session by mutableStateOf<GameSession?>(null)
        private set
    var review by mutableStateOf<ReviewState?>(null)
        private set
    var puzzle by mutableStateOf<PuzzleState?>(null)
        private set

    private var botJob: Job? = null
    private var clockJob: Job? = null
    private var reviewJob: Job? = null
    private var paused = false
    private val random = Random.Default
    private val recentPuzzles = ArrayDeque<String>()

    // ---------------------------------------------------------------- settings

    fun updateSettings(s: Settings) {
        settings = s
        store.saveSettings(s)
    }

    fun clearData() {
        store.clearAll()
        settings = Settings()
        stats = Stats()
        history = emptyList()
        saved = null
        closeGame()
    }

    // ---------------------------------------------------------------- playing

    fun startBot(level: BotLevel, white: Boolean, baseMs: Long, incMs: Long, openingMoves: List<String> = emptyList()) {
        val s = GameSession("bot", level, white, baseMs, incMs)
        for (san in openingMoves) {
            val m = San.parse(s.game.position, san) ?: break
            s.game.play(m)
        }
        launchSession(s)
    }

    fun startLocal(baseMs: Long, incMs: Long) {
        launchSession(GameSession("local", null, true, baseMs, incMs))
    }

    fun resume() {
        val sv = saved ?: return
        val level = if (sv.mode == "bot") BotLevel.byId(sv.botId) else null
        val s = GameSession(sv.mode, level, sv.playerWhite, sv.baseMs, sv.incMs, sv.startFen.ifBlank { Position.START_FEN })
        for (u in sv.uci) {
            val m = Move.parse(u) ?: break
            if (!s.game.play(m)) break
        }
        s.whiteMs = sv.whiteMs
        s.blackMs = sv.blackMs
        launchSession(s)
    }

    private fun launchSession(s: GameSession) {
        botJob?.cancel()
        clockJob?.cancel()
        session = s
        s.bump()
        startClock(s)
        afterMove(s, moved = false)
    }

    fun closeGame() {
        botJob?.cancel()
        clockJob?.cancel()
        session = null
    }

    fun onStop() {
        paused = true
        session?.let { if (!it.finished) persist(it) }
    }

    fun onStart() { paused = false }

    private fun startClock(s: GameSession) {
        if (!s.timed) return
        clockJob = viewModelScope.launch {
            var last = System.nanoTime()
            while (isActive && !s.finished) {
                delay(100)
                val now = System.nanoTime()
                val dt = (now - last) / 1_000_000
                last = now
                // the clock starts once White has moved, and stands still while the app is away
                if (paused || s.game.plyCount < 1) continue
                if (s.game.whiteToMove) s.whiteMs -= dt else s.blackMs -= dt
                if (s.whiteMs <= 0 || s.blackMs <= 0) {
                    val whiteOut = s.whiteMs <= 0
                    if (whiteOut) s.whiteMs = 0 else s.blackMs = 0
                    s.game.flag(whiteOut)
                    finish(s)
                }
            }
        }
    }

    /** The human tries a move on the live board. Returns true when it was played. */
    fun humanMove(m: Move): Boolean {
        val s = session ?: return false
        if (!s.humanTurn || !s.live) return false
        val mover = s.game.whiteToMove
        if (!s.game.play(m)) return false
        if (s.timed && s.game.plyCount > 1) {
            if (mover) s.whiteMs += s.incMs else s.blackMs += s.incMs
        }
        s.hint = null
        s.message = null
        afterMove(s, moved = true)
        return true
    }

    private fun afterMove(s: GameSession, moved: Boolean) {
        s.viewPly = -1
        s.bump()
        if (s.game.outcome != Outcome.ONGOING) {
            finish(s)
            return
        }
        persist(s)
        if (s.bot != null && s.game.whiteToMove != s.playerWhite) requestBot(s)
    }

    private fun requestBot(s: GameSession) {
        botJob?.cancel()
        s.thinking = true
        val level = s.bot ?: return
        val plyAtStart = s.game.plyCount
        botJob = viewModelScope.launch {
            val started = System.currentTimeMillis()
            val pos = s.game.position
            val earlier = s.game.positions.map { it.hash() }.toSet()
            val clock = if (s.game.whiteToMove) s.whiteMs else s.blackMs
            // with little time left the bot thinks faster
            val capped = if (s.timed) level.copy(timeMs = minOf(level.timeMs, (clock / 25).coerceAtLeast(60))) else level
            val move = withContext(Dispatchers.Default) {
                // a low priority keeps the interface smooth while the bot thinks
                val t = Thread.currentThread()
                val old = t.priority
                t.priority = Thread.MIN_PRIORITY
                try { Bot.choose(pos, capped, earlier, random) } finally { t.priority = old }
            }
            val wait = 200 - (System.currentTimeMillis() - started)
            if (wait > 0) delay(wait)
            if (!isActive || s.finished || s.game.plyCount != plyAtStart) return@launch
            s.thinking = false
            if (move != null) {
                val mover = s.game.whiteToMove
                if (s.game.play(move)) {
                    if (s.timed && s.game.plyCount > 1) { if (mover) s.whiteMs += s.incMs else s.blackMs += s.incMs }
                    afterMove(s, moved = true)
                }
            }
        }
    }

    fun undo() {
        val s = session ?: return
        if (s.finished || s.game.plyCount == 0) return
        botJob?.cancel()
        s.thinking = false
        val plies = if (s.bot != null) (if (s.game.whiteToMove == s.playerWhite) 2 else 1) else 1
        s.game.undo(plies.coerceAtMost(s.game.plyCount))
        s.hint = null
        s.viewPly = -1
        s.bump()
        persist(s)
        // taking back the human's move leaves the bot to move again
        if (s.bot != null && s.game.whiteToMove != s.playerWhite) requestBot(s)
    }

    fun hint() {
        val s = session ?: return
        if (!s.humanTurn || s.hint != null) return
        val pos = s.game.position
        viewModelScope.launch {
            val best = withContext(Dispatchers.Default) { Bot.best(pos, 4, 900) }
            if (s.game.position === pos) s.hint = best?.first
        }
    }

    fun resign() {
        val s = session ?: return
        if (s.finished) return
        val resigning = if (s.bot != null) s.playerWhite else s.game.whiteToMove
        s.game.resign(resigning)
        finish(s)
    }

    /** Offers a draw. Returns a message about the reply, or null when the game ended in a draw. */
    fun offerDraw(): Boolean {
        val s = session ?: return false
        if (s.finished) return false
        if (s.bot == null) {
            s.game.agreeDraw()
            finish(s)
            return true
        }
        // the computer accepts when it is not clearly better
        val pos = s.game.position
        val best = Bot.best(pos, 3, 400)
        val botView = if (best == null) 0 else if (pos.whiteToMove == !s.playerWhite) best.second else -best.second
        if (s.game.plyCount >= 20 && botView <= 40) {
            s.game.agreeDraw()
            finish(s)
            return true
        }
        return false
    }

    fun rematch() {
        val s = session ?: return
        val level = s.bot
        if (level != null) startBot(level, !s.playerWhite, s.baseMs, s.incMs) else startLocal(s.baseMs, s.incMs)
    }

    private fun persist(s: GameSession) {
        if (s.finished || s.game.plyCount == 0) {
            saved = null
            store.saveSaved(null)
            return
        }
        val sv = SavedGame(s.mode, s.bot?.id ?: 0, s.playerWhite, s.game.startFen, s.game.moves.map { it.uci() }, s.baseMs, s.incMs, s.whiteMs, s.blackMs)
        saved = sv
        store.saveSaved(sv)
    }

    private fun finish(s: GameSession) {
        if (s.finished) return
        botJob?.cancel()
        s.thinking = false
        val outcome = s.game.outcome
        val reason = s.game.reason
        var delta = 0
        var st = stats
        if (s.bot != null) {
            val score = when (outcome) {
                Outcome.DRAW -> 0.5
                Outcome.WHITE_WINS -> if (s.playerWhite) 1.0 else 0.0
                Outcome.BLACK_WINS -> if (s.playerWhite) 0.0 else 1.0
                Outcome.ONGOING -> 0.5
            }
            val expected = 1.0 / (1.0 + 10.0.pow((s.bot.elo - st.rating) / 400.0))
            val k = if (st.games < 30) 40 else 24
            // games that end before a few moves are played do not move the rating
            delta = if (s.game.plyCount < 4) 0 else (k * (score - expected)).roundToInt()
            val counted = s.game.plyCount >= 4
            val newRating = (st.rating + delta).coerceIn(100, 3500)
            val streak = if (score == 1.0) st.winStreak + 1 else 0
            st = st.copy(
                rating = newRating,
                wins = st.wins + if (score == 1.0) 1 else 0,
                draws = st.draws + if (score == 0.5) 1 else 0,
                losses = st.losses + if (score == 0.0) 1 else 0,
                peak = maxOf(st.peak, newRating),
                ratings = if (counted) (st.ratings + newRating).takeLast(RATINGS_MAX) else st.ratings,
                since = if (st.since == 0L) System.currentTimeMillis() else st.since,
                winStreak = streak,
                bestWinStreak = maxOf(st.bestWinStreak, streak),
                bestWinElo = if (score == 1.0 && counted) maxOf(st.bestWinElo, s.bot.elo) else st.bestWinElo,
            )
            stats = st
            store.saveStats(st)
        }
        val id = System.currentTimeMillis()
        if (s.game.plyCount > 0) {
            val me = "You"
            val white = if (s.bot != null) (if (s.playerWhite) me else s.bot.name) else "White"
            val black = if (s.bot != null) (if (s.playerWhite) s.bot.name else me) else "Black"
            val rec = GameRecord(
                id, id, white, black, s.game.moves.map { it.uci() }, s.game.startFen, s.game.resultText(), reason.name,
                s.mode, s.bot?.id ?: 0, s.playerWhite, delta,
            )
            history = (listOf(rec) + history).take(Store.MAX_HISTORY)
            store.saveHistory(history)
        }
        saved = null
        store.saveSaved(null)
        s.end = EndInfo(outcome, reason, delta, st.rating, id)
        s.bump()
    }

    fun setName(name: String) {
        stats = stats.copy(name = name.trim().take(NAME_MAX))
        store.saveStats(stats)
    }

    fun deleteRecord(id: Long) {
        history = history.filter { it.id != id }
        store.saveHistory(history)
    }

    // ---------------------------------------------------------------- review

    fun startReview(game: Game, title: String) {
        reviewJob?.cancel()
        val r = ReviewState(game, title)
        review = r
        reviewJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                Review.analyze(game, depth = 3, perMoveMs = 500) { p ->
                    r.progress = p
                    reviewJob?.isActive != false
                }
            }
            r.result = result
        }
    }

    fun reviewRecord(rec: GameRecord) {
        val g = Game.fromUci(rec.startFen.ifBlank { Position.START_FEN }, rec.uci)
        startReview(g, rec.white + " – " + rec.black)
    }

    /** Reads pasted PGN text; returns false when it holds no game. */
    fun reviewPgn(text: String): Boolean {
        val parsed = Pgn.parse(text) ?: return false
        val w = parsed.tags["White"] ?: "White"
        val b = parsed.tags["Black"] ?: "Black"
        startReview(parsed.game, "$w – $b")
        return true
    }

    fun closeReview() {
        reviewJob?.cancel()
        review = null
    }

    fun pgnOf(rec: GameRecord): String {
        val g = Game.fromUci(rec.startFen.ifBlank { Position.START_FEN }, rec.uci)
        val tags = mapOf("Event" to "AnChess game", "Site" to "AnChess", "White" to rec.white, "Black" to rec.black, "Date" to java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.US).format(java.util.Date(rec.date)))
        val text = Pgn.export(g, tags)
        return if (rec.result != g.resultText()) text.replace("\n" + g.resultText(), "\n" + rec.result) else text
    }

    // ---------------------------------------------------------------- puzzles

    fun puzzleCount(): Int = PuzzleSource.all(getApplication()).size

    fun startPuzzle(mateIn: Int = 0, daily: Boolean = false) {
        val all = PuzzleSource.all(getApplication())
        if (all.isEmpty()) return
        val pool = if (mateIn in 1..3) all.filter { it.mateIn == mateIn }.ifEmpty { all } else all
        val chosen: Puzzle = if (daily) {
            val day = (System.currentTimeMillis() / 86_400_000L).toInt()
            all[day % all.size]
        } else {
            val near = pool.sortedBy { kotlin.math.abs(it.rating - stats.puzzleRating) }
            val fresh = near.filter { it.fen !in recentPuzzles }.take(8).ifEmpty { near.take(8) }
            fresh[random.nextInt(fresh.size)]
        }
        recentPuzzles.addLast(chosen.fen)
        while (recentPuzzles.size > 12) recentPuzzles.removeFirst()
        puzzle = PuzzleState(chosen, PuzzleRun(chosen))
    }

    fun nextPuzzle() {
        val cur = puzzle ?: return
        startPuzzle(cur.puzzle.mateIn)
    }

    fun retryPuzzle() {
        val cur = puzzle ?: return
        puzzle = PuzzleState(cur.puzzle, PuzzleRun(cur.puzzle)).also { it.clean = false }
    }

    fun closePuzzle() { puzzle = null }

    fun puzzleMove(m: Move) {
        val ps = puzzle ?: return
        if (ps.status != "playing" || ps.busy) return
        ps.busy = true
        viewModelScope.launch {
            val step = withContext(Dispatchers.Default) { ps.run.step(m) }
            ps.busy = false
            when (step) {
                PuzzleStep.Wrong -> {
                    ps.clean = false
                    ps.wrongFlash++
                }
                PuzzleStep.Solved -> {
                    ps.lastMove = m
                    ps.hint = null
                    ps.status = "solved"
                    ps.tick++
                    recordPuzzle(ps, solved = true)
                }
                is PuzzleStep.Continue -> {
                    ps.hint = null
                    ps.lastMove = step.reply
                    ps.tick++
                }
            }
        }
    }

    fun puzzleHint() {
        val ps = puzzle ?: return
        if (ps.status != "playing" || ps.busy) return
        ps.clean = false
        viewModelScope.launch {
            ps.hint = withContext(Dispatchers.Default) { ps.run.hint() }
            ps.tick++
        }
    }

    fun giveUpPuzzle() {
        val ps = puzzle ?: return
        if (ps.status != "playing") return
        ps.status = "failed"
        recordPuzzle(ps, solved = false)
        viewModelScope.launch {
            ps.hint = withContext(Dispatchers.Default) { ps.run.hint() }
            ps.tick++
        }
    }

    private fun recordPuzzle(ps: PuzzleState, solved: Boolean) {
        val score = if (solved && ps.clean) 1.0 else 0.0
        val expected = 1.0 / (1.0 + 10.0.pow((ps.puzzle.rating - stats.puzzleRating) / 400.0))
        val delta = (24 * (score - expected)).roundToInt()
        val streak = if (solved && ps.clean) stats.puzzleStreak + 1 else 0
        stats = stats.copy(
            puzzleRating = (stats.puzzleRating + delta).coerceIn(100, 3500),
            puzzlePeak = maxOf(stats.puzzlePeak, (stats.puzzleRating + delta).coerceIn(100, 3500)),
            puzzlesSolved = stats.puzzlesSolved + if (solved) 1 else 0,
            puzzleStreak = streak,
            bestStreak = maxOf(stats.bestStreak, streak),
        )
        ps.ratingDelta = delta
        store.saveStats(stats)
    }
}
