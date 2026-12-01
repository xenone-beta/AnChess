package dev.anchess.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anchess.app.AppViewModel
import dev.anchess.app.PuzzleState
import dev.anchess.app.R

@Composable
fun PuzzlesTab(vm: AppViewModel, modifier: Modifier = Modifier) {
    val st = vm.stats
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        Text(stringResource(R.string.puzzles), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp))
        Text(stringResource(R.string.puzzles_sub, vm.puzzleCount()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))

        Card(
            Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat(st.puzzleRating.toString(), stringResource(R.string.puzzle_rating))
                Stat(st.puzzlesSolved.toString(), stringResource(R.string.solved))
                Stat(st.puzzleStreak.toString(), stringResource(R.string.streak))
                Stat(st.bestStreak.toString(), stringResource(R.string.best_streak))
            }
        }
        Button(onClick = { vm.startPuzzle() }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.start_puzzles), modifier = Modifier.padding(vertical = 6.dp), style = MaterialTheme.typography.titleMedium)
        }
        OutlinedButton(onClick = { vm.startPuzzle(daily = true) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.daily_puzzle))
        }
        SectionTitle(stringResource(R.string.by_length))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (n in 1..3) {
                OutlinedButton(onClick = { vm.startPuzzle(mateIn = n) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.mate_in, n)) }
            }
        }
    }
}

@Composable
fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PuzzleScreen(vm: AppViewModel, ps: PuzzleState) {
    BackHandler { vm.closePuzzle() }
    ps.tick.hashCode()
    val run = ps.run
    val position = run.position
    var note by remember(ps) { mutableStateOf<String?>(null) }
    val wrongText = stringResource(R.string.puzzle_wrong)
    LaunchedEffect(ps.wrongFlash) {
        if (ps.wrongFlash > 0) note = wrongText
    }
    LaunchedEffect(ps.tick) { note = null }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.closePuzzle() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.mate_in, ps.puzzle.mateIn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.puzzle_rating) + " " + vm.stats.puzzleRating, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(if (run.userIsWhite) R.string.white_to_move else R.string.black_to_move) + " — " + stringResource(R.string.mate_in_moves, run.movesLeft),
                    style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                InteractiveBoard(
                    position = position,
                    flipped = !run.userIsWhite,
                    settings = vm.settings.copy(autoQueen = true),
                    interactive = ps.status == "playing" && !ps.busy,
                    onMove = { vm.puzzleMove(it) },
                    lastMove = ps.lastMove,
                    arrows = listOfNotNull(ps.hint),
                )
                val msg = note
                if (msg != null) Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp))
                if (ps.status == "solved") {
                    ResultCard(stringResource(R.string.puzzle_solved), ps.ratingDelta, vm.stats.puzzleRating, true)
                } else if (ps.status == "failed") {
                    ResultCard(stringResource(R.string.puzzle_failed), ps.ratingDelta, vm.stats.puzzleRating, false)
                }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (ps.status == "playing") {
                    OutlinedButton(onClick = { vm.puzzleHint() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null)
                        Text(stringResource(R.string.hint), modifier = Modifier.padding(start = 6.dp))
                    }
                    TextButton(onClick = { vm.giveUpPuzzle() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.give_up)) }
                } else {
                    if (ps.status == "failed") OutlinedButton(onClick = { vm.retryPuzzle() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.retry)) }
                    Button(onClick = { vm.nextPuzzle() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.next_puzzle)) }
                }
            }
        }
    }
}

@Composable
private fun ResultCard(title: String, delta: Int, rating: Int, good: Boolean) {
    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (good) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.rating_now, rating, (if (delta >= 0) "+" else "") + delta), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
