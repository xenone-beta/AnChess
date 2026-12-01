package dev.anchess.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anchess.app.AppViewModel
import dev.anchess.app.R
import dev.anchess.app.ReviewState
import dev.anchess.app.chess.MoveLabel
import dev.anchess.app.chess.Openings
import dev.anchess.app.chess.Review

@Composable
fun labelName(l: MoveLabel): String = stringResource(
    when (l) {
        MoveLabel.BOOK -> R.string.lbl_book
        MoveLabel.BEST -> R.string.lbl_best
        MoveLabel.EXCELLENT -> R.string.lbl_excellent
        MoveLabel.GOOD -> R.string.lbl_good
        MoveLabel.INACCURACY -> R.string.lbl_inaccuracy
        MoveLabel.MISTAKE -> R.string.lbl_mistake
        MoveLabel.BLUNDER -> R.string.lbl_blunder
    },
)

@Composable
fun ReviewScreen(vm: AppViewModel, r: ReviewState) {
    val game = r.game
    val result = r.result
    var ply by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var showBest by remember { mutableStateOf(false) }
    BackHandler { vm.closeReview() }

    val russian = java.util.Locale.getDefault().language == "ru"
    val n = game.plyCount
    val cur = ply.coerceIn(0, n)
    val move = if (cur > 0) result?.moves?.getOrNull(cur - 1) else null
    val bestShown = showBest && move?.bestMove != null && move.label != MoveLabel.BEST && move.label != MoveLabel.BOOK
    val shownPly = if (bestShown) cur - 1 else cur
    val position = game.positions[shownPly]
    val lastMove = if (shownPly > 0) game.moves[shownPly - 1] else null
    val evalNow = if (cur == 0) result?.startEval ?: 0 else move?.evalAfter ?: 0
    val evals = result?.let { listOf(it.startEval) + it.moves.map { m -> m.evalAfter } } ?: emptyList()
    val labels = result?.moves?.associate { it.index to it.label } ?: emptyMap()
    val opening = Openings.detect(game.sans)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.closeReview() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.game_review), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(r.title + (opening?.let { " · " + if (russian) it.ru else it.name } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                IconButton(onClick = { flipped = !flipped }) { Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.flip)) }
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (result == null) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(stringResource(R.string.analyzing), style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress = { r.progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    val side = maxWidth - 20.dp
                    Row {
                        if (result != null) EvalBar(Review.winPercent(evalNow), flipped, Modifier.height(side)) else Box(Modifier.size(14.dp, side))
                        Box(Modifier.padding(start = 6.dp).size(side)) {
                            InteractiveBoard(
                                position = position,
                                flipped = flipped,
                                settings = vm.settings,
                                interactive = false,
                                onMove = {},
                                lastMove = lastMove,
                                arrows = if (bestShown) listOfNotNull(move?.bestMove) else emptyList(),
                            )
                        }
                    }
                }

                if (move != null) {
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(labelColor(move.label)))
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text("${(move.index / 2) + 1}${if (move.whiteMove) "." else "..."} ${move.san} — ${labelName(move.label)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (move.label != MoveLabel.BEST && move.label != MoveLabel.BOOK && move.bestSan.isNotEmpty()) {
                                    Text(stringResource(R.string.best_was, move.bestSan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (move.label != MoveLabel.BEST && move.label != MoveLabel.BOOK && move.bestMove != null) {
                                OutlinedButton(onClick = { showBest = !showBest }) { Text(stringResource(if (showBest) R.string.hide_best else R.string.show_best)) }
                            }
                        }
                    }
                }

                MoveStrip(game.sans, if (cur == n) -1 else cur, onSelect = { ply = it; showBest = false }, labels = labels, modifier = Modifier.padding(vertical = 4.dp))

                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = { ply = 0; showBest = false }) { Icon(Icons.Filled.FirstPage, contentDescription = null) }
                    IconButton(onClick = { ply = (cur - 1).coerceAtLeast(0); showBest = false }) { Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.prev_move)) }
                    IconButton(onClick = { ply = (cur + 1).coerceAtMost(n); showBest = false }) { Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.next_move)) }
                    IconButton(onClick = { ply = n; showBest = false }) { Icon(Icons.Filled.LastPage, contentDescription = null) }
                }

                if (result != null) {
                    EvalGraph(evals, cur, onSeek = { ply = it; showBest = false }, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    SummaryCard(r)
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SummaryCard(r: ReviewState) {
    val res = r.result ?: return
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.accuracy), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.white), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("%.1f%%".format(res.whiteAccuracy), fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.black), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("%.1f%%".format(res.blackAccuracy), fontWeight = FontWeight.Bold)
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(6.dp))
            for (label in MoveLabel.entries) {
                val w = res.count(true, label)
                val b = res.count(false, label)
                if (w + b == 0) continue
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(labelColor(label)))
                    Text(labelName(label), Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
                    Text("$w", Modifier.padding(end = 24.dp), style = MaterialTheme.typography.bodyMedium)
                    Text("$b", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
