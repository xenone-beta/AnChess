package dev.anchess.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.anchess.app.chess.MoveLabel
import dev.anchess.app.chess.Pc
import dev.anchess.app.chess.Review
import dev.anchess.app.ui.PieceArt.drawPiece

fun formatClock(ms: Long): String {
    val v = ms.coerceAtLeast(0)
    if (v < 10_000) return "0:%02d.%d".format(v / 1000, (v % 1000) / 100)
    val total = v / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

val BotColors = listOf(
    Color(0xFF8D6E63), Color(0xFFEF6C00), Color(0xFF7CB342), Color(0xFF26A69A),
    Color(0xFF42A5F5), Color(0xFF7E57C2), Color(0xFFEC407A), Color(0xFFD84315),
)

@Composable
fun Avatar(initial: String, color: Color, size: Int = 40) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(initial.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size * 0.45f).sp)
    }
}

/** Pieces taken, drawn small and overlapping, with the material lead when there is one. */
@Composable
fun CapturedRow(types: List<Int>, ofWhitePieces: Boolean, lead: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.height(18.dp).width((types.size * 9 + 12).coerceAtLeast(1).dp)) {
            Canvas(Modifier.fillMaxHeight().fillMaxWidth()) {
                val s = 18.dp.toPx()
                types.forEachIndexed { i, t ->
                    drawPiece(Pc.make(t, ofWhitePieces), Offset(i * 9.dp.toPx(), 0f), s)
                }
            }
        }
        if (lead > 0) Text("+$lead", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PlayerBar(
    name: String,
    detail: String,
    avatarColor: Color,
    captured: List<Int>,
    capturedOfWhite: Boolean,
    lead: Int,
    clock: Long?,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.clip(CircleShape).background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent).padding(2.dp)) {
            Avatar(name, avatarColor, 38)
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (detail.isNotEmpty()) {
                    Text("  $detail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            CapturedRow(captured, capturedOfWhite, lead)
        }
        if (clock != null) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    formatClock(clock),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (clock < 10_000 && active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** The moves of a game in a scrolling strip; the tapped one is shown on the board. */
@Composable
fun MoveStrip(sans: List<String>, current: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, labels: Map<Int, MoveLabel> = emptyMap()) {
    val state = rememberLazyListState()
    LaunchedEffect(current, sans.size) {
        val target = if (current < 0) sans.size - 1 else current - 1
        if (target >= 0) state.animateScrollToItem(target.coerceAtMost((sans.size - 1).coerceAtLeast(0)))
    }
    LazyRow(modifier.fillMaxWidth(), state = state, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        itemsIndexed(sans) { i, san ->
            val white = i % 2 == 0
            val selected = (if (current < 0) sans.size - 1 else current - 1) == i
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (white) Text("${i / 2 + 1}.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, end = 2.dp))
                val tint = labels[i]?.let { labelColor(it) }
                Text(
                    san,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = tint ?: MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
                        .clickable { onSelect(i + 1) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
    }
}

fun labelColor(l: MoveLabel): Color = when (l) {
    MoveLabel.BOOK -> Color(0xFFA88865)
    MoveLabel.BEST -> Color(0xFF81B64C)
    MoveLabel.EXCELLENT -> Color(0xFF96BC4B)
    MoveLabel.GOOD -> Color(0xFF9DB08A)
    MoveLabel.INACCURACY -> Color(0xFFF7C631)
    MoveLabel.MISTAKE -> Color(0xFFE58F2A)
    MoveLabel.BLUNDER -> Color(0xFFCA3431)
}

/** A vertical bar: the white part is White's share of the winning chance. */
@Composable
fun EvalBar(whiteChance: Double, flipped: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.width(14.dp).clip(RoundedCornerShape(4.dp))) {
        val frac = (whiteChance / 100.0).toFloat().coerceIn(0.02f, 0.98f)
        drawRect(Color(0xFF3B3B40))
        val whiteH = size.height * frac
        if (!flipped) drawRect(Color(0xFFF4F1E8), Offset(0f, size.height - whiteH), androidx.compose.ui.geometry.Size(size.width, whiteH))
        else drawRect(Color(0xFFF4F1E8), Offset.Zero, androidx.compose.ui.geometry.Size(size.width, whiteH))
    }
}

/** The evaluation after every move as an area chart; tapping it jumps to that move. */
@Composable
fun EvalGraph(evals: List<Int>, current: Int, onSeek: (Int) -> Unit, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val mark = MaterialTheme.colorScheme.tertiary
    Canvas(
        modifier
            .fillMaxWidth()
            .height(90.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF3B3B40))
            .pointerInput(evals.size) {
                detectTapGestures { o -> if (evals.size > 1) onSeek(((o.x / size.width) * (evals.size - 1)).toInt().coerceIn(0, evals.size - 1)) }
            },
    ) {
        if (evals.size < 2) return@Canvas
        val stepX = size.width / (evals.size - 1)
        fun y(cp: Int) = size.height * (1f - (Review.winPercent(cp) / 100.0).toFloat())
        val fill = Path().apply {
            moveTo(0f, size.height)
            evals.forEachIndexed { i, e -> lineTo(i * stepX, y(e)) }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(fill, Color(0xFFF4F1E8))
        val stroke = Path().apply { evals.forEachIndexed { i, e -> if (i == 0) moveTo(0f, y(e)) else lineTo(i * stepX, y(e)) } }
        drawPath(stroke, line, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(Color(0x66888888), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
        val c = current.coerceIn(0, evals.size - 1)
        drawLine(mark, Offset(c * stepX, 0f), Offset(c * stepX, size.height), 2.dp.toPx())
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp))
}

@Composable
fun VSpace(h: Int) = Spacer(Modifier.height(h.dp))
