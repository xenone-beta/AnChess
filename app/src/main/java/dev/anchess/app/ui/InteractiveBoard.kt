package dev.anchess.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.anchess.app.R
import dev.anchess.app.chess.Move
import dev.anchess.app.chess.Pc
import dev.anchess.app.chess.Position
import dev.anchess.app.data.Settings
import dev.anchess.app.ui.PieceArt.drawPiece

/**
 * A board the player can move on: tap a piece then a square, or drag. It lists the legal moves, asks for the
 * promotion piece when needed and reports the chosen move through [onMove].
 */
@Composable
fun InteractiveBoard(
    position: Position,
    flipped: Boolean,
    settings: Settings,
    interactive: Boolean,
    onMove: (Move) -> Unit,
    modifier: Modifier = Modifier,
    lastMove: Move? = null,
    arrows: List<Move> = emptyList(),
) {
    var selected by remember(position) { mutableIntStateOf(-1) }
    var promo by remember(position) { mutableStateOf<Pair<Int, Int>?>(null) }
    val legal = remember(position) { position.legalMoves() }
    val check = remember(position) { if (position.inCheck()) position.kingSquare(position.whiteToMove) else -1 }
    val targets = if (selected >= 0) legal.filter { it.from == selected }.map { it.to }.toSet() else emptySet()

    fun own(sq: Int): Boolean {
        val p = position.at(sq)
        return p != 0 && Pc.isWhite(p) == position.whiteToMove
    }

    fun attempt(from: Int, to: Int): Boolean {
        val candidates = legal.filter { it.from == from && it.to == to }
        if (candidates.isEmpty()) return false
        if (candidates.size > 1) {
            if (settings.autoQueen) onMove(candidates.first { it.promo == Pc.Q }) else promo = from to to
        } else {
            onMove(candidates[0])
        }
        selected = -1
        return true
    }

    BoardView(
        position = position,
        flipped = flipped,
        colors = BoardThemes.get(settings.theme),
        modifier = modifier,
        selected = selected,
        targets = targets,
        lastMove = if (settings.lastMove) lastMove else null,
        checkSquare = check,
        arrows = arrows,
        showCoords = settings.coords,
        showLegal = settings.legalDots,
        interactive = interactive,
        onDragStart = { sq ->
            if (own(sq)) { selected = sq; true } else false
        },
        onTap = { sq ->
            if (selected >= 0 && sq in targets) attempt(selected, sq)
            else if (own(sq) && sq != selected) selected = sq
            else selected = -1
        },
        onDrop = { from, to ->
            if (from != to && !attempt(from, to)) selected = from
        },
    )

    val pending = promo
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { promo = null },
            title = { Text(stringResource(R.string.promote_to)) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (t in intArrayOf(Pc.Q, Pc.R, Pc.B, Pc.N)) {
                        Canvas(
                            Modifier
                                .size(64.dp)
                                .clickable {
                                    val m = legal.firstOrNull { it.from == pending.first && it.to == pending.second && it.promo == t }
                                    promo = null
                                    if (m != null) onMove(m)
                                }
                                .padding(4.dp),
                        ) {
                            drawPiece(Pc.make(t, position.whiteToMove), Offset.Zero, size.minDimension)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { promo = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
