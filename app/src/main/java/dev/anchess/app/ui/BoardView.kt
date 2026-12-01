package dev.anchess.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import dev.anchess.app.chess.Move
import dev.anchess.app.chess.Pc
import dev.anchess.app.chess.Position
import dev.anchess.app.chess.Sq
import dev.anchess.app.ui.PieceArt.drawPiece

/** The chess board: squares, pieces, highlights and arrows, with tap and drag input. */
@Composable
fun BoardView(
    position: Position,
    flipped: Boolean,
    colors: BoardColors,
    modifier: Modifier = Modifier,
    selected: Int = -1,
    targets: Set<Int> = emptySet(),
    lastMove: Move? = null,
    checkSquare: Int = -1,
    arrows: List<Move> = emptyList(),
    arrowColor: Color = Color(0xCC4FC3F7),
    showCoords: Boolean = true,
    showLegal: Boolean = true,
    interactive: Boolean = false,
    onDragStart: (Int) -> Boolean = { false },
    onTap: (Int) -> Unit = {},
    onDrop: (Int, Int) -> Unit = { _, _ -> },
) {
    val measurer = rememberTextMeasurer()
    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    val slop = LocalViewConfiguration.current.touchSlop
    val onDragStartNow by rememberUpdatedState(onDragStart)
    val onTapNow by rememberUpdatedState(onTap)
    val onDropNow by rememberUpdatedState(onDrop)
    // The piece that just moved glides from its old square. The animation object is created together with the new
    // position (remember keyed on the move), so the very first frame already draws the piece on its old square;
    // a move made by dragging lands where it was dropped and is not animated.
    val droppedAt = remember { longArrayOf(0L) }
    val firstRun = remember { booleanArrayOf(true) }
    val glide = remember(lastMove) {
        val skip = firstRun[0] || lastMove == null || System.currentTimeMillis() - droppedAt[0] < 400
        firstRun[0] = false
        Animatable(if (skip) 1f else 0f)
    }
    LaunchedEffect(glide) {
        if (glide.value < 1f) glide.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(8.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .pointerInput(flipped, interactive) {
                if (!interactive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cell = size.width / 8f
                    fun squareAt(o: Offset): Int {
                        val c = (o.x / cell).toInt().coerceIn(0, 7)
                        val r = (o.y / cell).toInt().coerceIn(0, 7)
                        return if (!flipped) Sq.of(c, 7 - r) else Sq.of(7 - c, r)
                    }
                    val from = squareAt(down.position)
                    val draggable = onDragStartNow(from)
                    var dragging = false
                    var last = down.position
                    val completed = drag(down.id) { change ->
                        last = change.position
                        if (!dragging && draggable && (change.position - down.position).getDistance() > slop) {
                            dragging = true
                            dragFrom = from
                        }
                        if (dragging) {
                            dragPos = change.position
                            change.consume()
                        }
                    }
                    if (dragging) {
                        dragFrom = -1
                        if (completed) { droppedAt[0] = System.currentTimeMillis(); onDropNow(from, squareAt(last)) }
                    } else if (completed) {
                        onTapNow(from)
                    }
                }
            },
    ) {
        val cell = size.width / 8f
        fun topLeft(sq: Int): Offset {
            val f = Sq.file(sq)
            val r = Sq.rank(sq)
            val c = if (!flipped) f else 7 - f
            val row = if (!flipped) 7 - r else r
            return Offset(c * cell, row * cell)
        }
        // squares
        for (sq in 0 until 64) {
            val light = (Sq.file(sq) + Sq.rank(sq)) % 2 == 1
            drawRect(if (light) colors.light else colors.dark, topLeft(sq), androidx.compose.ui.geometry.Size(cell, cell))
        }
        // a soft light from the top makes the board look less flat
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.Black.copy(alpha = 0.09f))), Offset.Zero, size)
        if (lastMove != null) {
            for (sq in intArrayOf(lastMove.from, lastMove.to)) drawRect(colors.lastMove, topLeft(sq), androidx.compose.ui.geometry.Size(cell, cell))
        }
        if (selected >= 0) drawRect(colors.select, topLeft(selected), androidx.compose.ui.geometry.Size(cell, cell))
        if (checkSquare >= 0) {
            val c = topLeft(checkSquare) + Offset(cell / 2, cell / 2)
            drawCircle(Brush.radialGradient(listOf(colors.check, Color.Transparent), c, cell * 0.7f), cell * 0.7f, c)
        }
        // coordinates
        if (showCoords) {
            val style = TextStyle(fontSize = (cell / density * 0.24f).sp, color = Color.Black)
            for (i in 0..7) {
                val file = if (!flipped) i else 7 - i
                val rank = if (!flipped) 7 - i else i
                val bottomSq = Sq.of(file, if (!flipped) 0 else 7)
                val leftSq = Sq.of(if (!flipped) 0 else 7, rank)
                val bottomLight = (Sq.file(bottomSq) + Sq.rank(bottomSq)) % 2 == 1
                val leftLight = (Sq.file(leftSq) + Sq.rank(leftSq)) % 2 == 1
                drawText(measurer, "" + ('a' + file), topLeft(bottomSq) + Offset(cell * 0.78f, cell * 0.72f), style.copy(color = if (bottomLight) colors.dark else colors.light))
                drawText(measurer, "" + ('1' + rank), topLeft(leftSq) + Offset(cell * 0.06f, cell * 0.03f), style.copy(color = if (leftLight) colors.dark else colors.light))
            }
        }
        // legal move marks (under the pieces for captures, over empty squares)
        if (showLegal) {
            for (t in targets) {
                val c = topLeft(t) + Offset(cell / 2, cell / 2)
                if (position.at(t) != 0 || (Pc.type(position.at(selected.coerceAtLeast(0))) == Pc.P && t == position.ep)) {
                    drawCircle(Color(0x55000000), cell * 0.47f, c, style = Stroke(width = cell * 0.09f))
                } else {
                    drawCircle(Color(0x44000000), cell * 0.16f, c)
                }
            }
        }
        for (sq in 0 until 64) {
            val p = position.at(sq)
            if (p == 0 || sq == dragFrom) continue
            var at = topLeft(sq)
            val g = glide.value
            if (g < 1f && lastMove != null && sq == lastMove.to) {
                val from = topLeft(lastMove.from)
                at = Offset(from.x + (at.x - from.x) * g, from.y + (at.y - from.y) * g)
            }
            drawPiece(p, at + Offset(cell * 0.01f, cell * 0.01f), cell * 0.98f)
        }
        for (a in arrows) drawArrow(topLeft(a.from) + Offset(cell / 2, cell / 2), topLeft(a.to) + Offset(cell / 2, cell / 2), cell, arrowColor)
        if (dragFrom >= 0) {
            val p = position.at(dragFrom)
            drawPiece(p, dragPos - Offset(cell * 0.62f, cell * 0.8f), cell * 1.24f)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrow(from: Offset, to: Offset, cell: Float, color: Color) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy)
    if (len < 1f) return
    val ux = dx / len
    val uy = dy / len
    val head = cell * 0.42f
    val start = Offset(from.x + ux * cell * 0.25f, from.y + uy * cell * 0.25f)
    val neck = Offset(to.x - ux * head * 0.8f, to.y - uy * head * 0.8f)
    drawLine(color, start, neck, strokeWidth = cell * 0.16f, cap = StrokeCap.Round)
    val path = Path().apply {
        moveTo(to.x - ux * cell * 0.08f, to.y - uy * cell * 0.08f)
        lineTo(neck.x - uy * head * 0.5f, neck.y + ux * head * 0.5f)
        lineTo(neck.x + uy * head * 0.5f, neck.y - ux * head * 0.5f)
        close()
    }
    drawPath(path, color)
}
