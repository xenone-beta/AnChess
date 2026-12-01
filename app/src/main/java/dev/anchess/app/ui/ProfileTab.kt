package dev.anchess.app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anchess.app.AppViewModel
import dev.anchess.app.BuildConfig
import dev.anchess.app.R
import dev.anchess.app.data.GameRecord
import java.text.DateFormat
import java.util.Date

@Composable
fun ProfileTab(vm: AppViewModel, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    val st = vm.stats
    val context = LocalContext.current
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.profile), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings)) }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp)) {
            item {
                Card(
                    Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Stat(st.rating.toString(), stringResource(R.string.rating))
                            Stat(st.wins.toString(), stringResource(R.string.wins))
                            Stat(st.draws.toString(), stringResource(R.string.draws))
                            Stat(st.losses.toString(), stringResource(R.string.losses))
                        }
                        Text(stringResource(R.string.rating_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                    }
                }
                SectionTitle(stringResource(R.string.history))
                if (vm.history.isEmpty()) {
                    Text(stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
            items(vm.history, key = { it.id }) { rec -> HistoryRow(vm, rec) { share(context, vm.pgnOf(rec)) } }
        }
    }
}

private fun share(context: android.content.Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
private fun HistoryRow(vm: AppViewModel, rec: GameRecord, onShare: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val you = stringResource(R.string.you)
    val white = if (rec.white == "You") you else rec.white
    val black = if (rec.black == "You") you else rec.black
    val mine = rec.mode == "bot"
    val won = (rec.result == "1-0" && rec.playerWhite) || (rec.result == "0-1" && !rec.playerWhite)
    val drawn = rec.result == "1/2-1/2"
    val color = when {
        !mine || rec.result == "*" -> MaterialTheme.colorScheme.outline
        drawn -> Color(0xFF9E9E9E)
        won -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    Row(Modifier.fillMaxWidth().clickable { vm.reviewRecord(rec) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("$white – $black", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(rec.date)) + " · " + rec.result + " · " + (rec.uci.size + 1) / 2 + " " + stringResource(R.string.moves_short),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (mine && rec.ratingDelta != 0) Text((if (rec.ratingDelta > 0) "+" else "") + rec.ratingDelta, color = color, fontWeight = FontWeight.Bold)
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.menu)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.review_game)) }, onClick = { menu = false; vm.reviewRecord(rec) })
                DropdownMenuItem(text = { Text(stringResource(R.string.share_pgn)) }, onClick = { menu = false; onShare() })
                DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = { menu = false; vm.deleteRecord(rec.id) })
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel, onClose: () -> Unit) {
    BackHandler { onClose() }
    val s = vm.settings
    var confirmClear by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                SectionTitle(stringResource(R.string.board_theme))
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BoardThemes.ALL.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { vm.updateSettings(s.copy(theme = i)) }
                                .then(if (s.theme == i) Modifier.background(MaterialTheme.colorScheme.primary).padding(3.dp) else Modifier),
                        ) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                val cell = size.width / 4f
                                for (r in 0 until 4) for (f in 0 until 4) {
                                    drawRect((if ((r + f) % 2 == 0) c.light else c.dark), androidx.compose.ui.geometry.Offset(f * cell, r * cell), androidx.compose.ui.geometry.Size(cell, cell))
                                }
                            }
                        }
                    }
                }
                SectionTitle(stringResource(R.string.gameplay))
                Toggle(R.string.set_legal, s.legalDots) { vm.updateSettings(s.copy(legalDots = it)) }
                Toggle(R.string.set_coords, s.coords) { vm.updateSettings(s.copy(coords = it)) }
                Toggle(R.string.set_last, s.lastMove) { vm.updateSettings(s.copy(lastMove = it)) }
                Toggle(R.string.set_haptics, s.haptics) { vm.updateSettings(s.copy(haptics = it)) }
                Toggle(R.string.set_autoqueen, s.autoQueen) { vm.updateSettings(s.copy(autoQueen = it)) }
                Toggle(R.string.set_confirm_resign, s.confirmResign) { vm.updateSettings(s.copy(confirmResign = it)) }
                SectionTitle(stringResource(R.string.data))
                OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.padding(horizontal = 16.dp)) { Text(stringResource(R.string.clear_data)) }
                Text(stringResource(R.string.about_text, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_data)) },
            text = { Text(stringResource(R.string.clear_confirm)) },
            confirmButton = { TextButton(onClick = { confirmClear = false; vm.clearData() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Toggle(label: Int, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = value, onCheckedChange = onChange)
    }
}
