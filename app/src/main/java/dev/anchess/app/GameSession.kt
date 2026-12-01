package dev.anchess.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.anchess.app.chess.BotLevel
import dev.anchess.app.chess.EndReason
import dev.anchess.app.chess.Game
import dev.anchess.app.chess.Move
import dev.anchess.app.chess.Outcome
import dev.anchess.app.chess.Position

/** What the end-of-game dialog shows. */
class EndInfo(val outcome: Outcome, val reason: EndReason, val ratingDelta: Int, val newRating: Int, val recordId: Long)

/** One game being played: the rules state plus everything the screen shows around it. */
class GameSession(
    val mode: String,
    val bot: BotLevel?,
    val playerWhite: Boolean,
    val baseMs: Long,
    val incMs: Long,
    startFen: String = Position.START_FEN,
) {
    val game = Game(startFen)

    /** Bumped on every change to [game] so screens redraw. */
    var tick by mutableIntStateOf(0)
    var whiteMs by mutableLongStateOf(baseMs)
    var blackMs by mutableLongStateOf(baseMs)
    var thinking by mutableStateOf(false)

    /** The number of plies shown on the board while browsing, or -1 for the live position. */
    var viewPly by mutableIntStateOf(-1)
    var flipped by mutableStateOf(mode == "bot" && !playerWhite)
    var hint: Move? by mutableStateOf(null)
    var end: EndInfo? by mutableStateOf(null)
    var message: String? by mutableStateOf(null)

    val timed: Boolean get() = baseMs > 0
    val finished: Boolean get() = end != null
    val live: Boolean get() = viewPly < 0 || viewPly >= game.plyCount

    /** The position the board shows: the live one, or an earlier one while browsing. */
    val shownPosition: Position
        get() {
            tick.hashCode()
            return if (live) game.position else game.positions[viewPly.coerceIn(0, game.plyCount)]
        }

    val shownLastMove: Move?
        get() {
            tick.hashCode()
            val n = if (live) game.plyCount else viewPly
            return if (n > 0) game.moves[n - 1] else null
        }

    /** Is it the human's turn to move on the live board? */
    val humanTurn: Boolean
        get() {
            tick.hashCode()
            return !finished && (mode == "local" || game.whiteToMove == playerWhite)
        }

    fun bump() { tick++ }
}
