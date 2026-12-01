package dev.anchess.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.platform.LocalClipboardManager

class TimeControl(val label: String, val baseMin: Int, val incSec: Int) {
    val baseMs: Long get() = baseMin * 60_000L
    val incMs: Long get() = incSec * 1000L
}

val TIME_CONTROLS = listOf(
    TimeControl("∞", 0, 0), TimeControl("1+0", 1, 0), TimeControl("3+0", 3, 0), TimeControl("3+2", 3, 2),
    TimeControl("5+0", 5, 0), TimeControl("10+0", 10, 0), TimeControl("15+10", 15, 10), TimeControl("30+0", 30, 0),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayTab(vm: AppViewModel, modifier: Modifier = Modifier) {
    var botId by rememberSaveable { mutableIntStateOf(4) }
    var color by rememberSaveable { mutableIntStateOf(0) }   // 0 white, 1 random, 2 black
    var timeIdx by rememberSaveable { mutableIntStateOf(0) }
    var importError by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val level = BotLevel.byId(botId)
    val tc = TIME_CONTROLS[timeIdx]

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp))
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))

        val saved = vm.saved
        if (saved != null) {
            Card(
                Modifier.fillMaxWidth().padding(16.dp).clickable { vm.resume() },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.continue_game), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            if (saved.mode == "bot") stringResource(R.string.vs_bot, BotLevel.byId(saved.botId).name) else stringResource(R.string.pass_and_play),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Button(onClick = { vm.resume() }) { Text(stringResource(R.string.resume)) }
                }
            }
        }

        SectionTitle(stringResource(R.string.play_computer))
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(BotLevel.ALL) { b ->
                val selected = b.id == botId
                Card(
                    Modifier.width(104.dp).clickable { botId = b.id },
                    shape = RoundedCornerShape(18.dp),
                    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Avatar(b.name, BotColors[(b.id - 1) % BotColors.size], 52)
                        Text(b.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                        Text("≈${b.elo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text(stringResource(R.string.levels_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))

        SectionTitle(stringResource(R.string.you_play))
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.color_white, R.string.color_random, R.string.color_black).forEachIndexed { i, r ->
                FilterChip(selected = color == i, onClick = { color = i }, label = { Text(stringResource(r)) })
            }
        }
        SectionTitle(stringResource(R.string.time_control))
        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TIME_CONTROLS.forEachIndexed { i, t ->
                FilterChip(selected = timeIdx == i, onClick = { timeIdx = i }, label = { Text(t.label) })
            }
        }
        Button(
            onClick = {
                val white = when (color) { 0 -> true; 2 -> false; else -> kotlin.random.Random.nextBoolean() }
                vm.startBot(level, white, tc.baseMs, tc.incMs)
            },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) { Text(stringResource(R.string.start_game), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 6.dp)) }

        SectionTitle(stringResource(R.string.more_ways))
        OutlinedButton(onClick = { vm.startLocal(tc.baseMs, tc.incMs) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.pass_and_play) + "  (" + tc.label + ")")
        }
        OutlinedButton(
            onClick = {
                val text = clipboard.getText()?.text.orEmpty()
                importError = !vm.reviewPgn(text)
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) { Text(stringResource(R.string.analyze_pgn)) }
        if (importError) {
            Text(stringResource(R.string.pgn_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}
