package dev.anchess.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anchess.app.AppViewModel
import dev.anchess.app.R
import dev.anchess.app.chess.BotLevel
import dev.anchess.app.chess.Game
import dev.anchess.app.chess.Opening
import dev.anchess.app.chess.Openings
import dev.anchess.app.chess.San

private fun Opening.title(ru: Boolean) = if (ru) this.ru else this.name

@Composable
fun LearnTab(onOpen: (Opening) -> Unit, modifier: Modifier = Modifier) {
    val russian = java.util.Locale.getDefault().language == "ru"
    var query by rememberSaveable { mutableStateOf("") }
    val list = Openings.ALL.filter { query.isBlank() || it.name.contains(query, true) || it.ru.contains(query, true) }
    Column(modifier.fillMaxWidth()) {
        Text(stringResource(R.string.openings), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp))
        Text(stringResource(R.string.openings_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            label = { Text(stringResource(R.string.search)) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
        LazyColumn(Modifier.weight(1f)) {
            items(list) { o ->
                Column(Modifier.fillMaxWidth().clickable { onOpen(o) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(o.title(russian), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(o.line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun OpeningScreen(vm: AppViewModel, opening: Opening, onClose: () -> Unit) {
    BackHandler { onClose() }
    val russian = java.util.Locale.getDefault().language == "ru"
    val game = remember(opening) {
        val g = Game()
        for (san in opening.moves) { val m = San.parse(g.position, san) ?: break; g.play(m) }
        g
    }
    var ply by remember(opening) { mutableIntStateOf(game.plyCount) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                Text(opening.title(russian), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                InteractiveBoard(
                    position = game.positions[ply], flipped = false, settings = vm.settings, interactive = false, onMove = {},
                    lastMove = if (ply > 0) game.moves[ply - 1] else null,
                )
                MoveStrip(game.sans, if (ply == game.plyCount) -1 else ply, onSelect = { ply = it }, modifier = Modifier.padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = { ply = 0 }) { Icon(Icons.Filled.FirstPage, contentDescription = null) }
                    IconButton(onClick = { ply = (ply - 1).coerceAtLeast(0) }) { Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.prev_move)) }
                    IconButton(onClick = { ply = (ply + 1).coerceAtMost(game.plyCount) }) { Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.next_move)) }
                    IconButton(onClick = { ply = game.plyCount }) { Icon(Icons.Filled.LastPage, contentDescription = null) }
                }
                Text(opening.line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                Button(
                    onClick = {
                        // you play the side that is to move after the opening, against a mid-level bot
                        val whiteToMove = game.position.whiteToMove
                        vm.startBot(BotLevel.byId(4), whiteToMove, 0, 0, opening.moves)
                        onClose()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) { Text(stringResource(R.string.practise_line)) }
            }
        }
    }
}
