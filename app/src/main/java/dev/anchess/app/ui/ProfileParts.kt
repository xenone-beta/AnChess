package dev.anchess.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.anchess.app.R
import dev.anchess.app.chess.BotLevel
import dev.anchess.app.data.Badge
import dev.anchess.app.data.Insights
import dev.anchess.app.data.NAME_MAX
import dev.anchess.app.data.Ranks
import dev.anchess.app.data.Stats
import java.text.DateFormat
import java.util.Date

private val RANK_NAMES = intArrayOf(R.string.pf_rank_0, R.string.pf_rank_1, R.string.pf_rank_2, R.string.pf_rank_3, R.string.pf_rank_4, R.string.pf_rank_5)
private val RANK_COLORS = listOf(Color(0xFF9E9E9E), Color(0xFF8D6E63), Color(0xFF81B64C), Color(0xFF42A5F5), Color(0xFFAB47BC), Color(0xFFE8B04B))

private val Win = Color(0xFF81B64C)
private val Draw = Color(0xFF9E9E9E)
private val Loss = Color(0xFFE5645A)

private fun badgeTitle(b: Badge) = when (b) {
    Badge.FIRST_WIN -> R.string.pf_b_first_win
    Badge.TEN_GAMES -> R.string.pf_b_ten_games
    Badge.FIFTY_GAMES -> R.string.pf_b_fifty_games
    Badge.STREAK_3 -> R.string.pf_b_streak_3
    Badge.STREAK_5 -> R.string.pf_b_streak_5
    Badge.MATE -> R.string.pf_b_mate
    Badge.BEAT_MID -> R.string.pf_b_beat_mid
    Badge.BEAT_TOP -> R.string.pf_b_beat_top
    Badge.RATING_1000 -> R.string.pf_b_rating_1000
    Badge.RATING_1400 -> R.string.pf_b_rating_1400
    Badge.PUZZLES_10 -> R.string.pf_b_puzzles_10
    Badge.PUZZLES_50 -> R.string.pf_b_puzzles_50
    Badge.PUZZLE_STREAK_5 -> R.string.pf_b_puzzle_streak_5
}

private fun badgeText(b: Badge) = when (b) {
    Badge.FIRST_WIN -> R.string.pf_b_first_win_d
    Badge.TEN_GAMES -> R.string.pf_b_ten_games_d
    Badge.FIFTY_GAMES -> R.string.pf_b_fifty_games_d
    Badge.STREAK_3 -> R.string.pf_b_streak_3_d
    Badge.STREAK_5 -> R.string.pf_b_streak_5_d
    Badge.MATE -> R.string.pf_b_mate_d
    Badge.BEAT_MID -> R.string.pf_b_beat_mid_d
    Badge.BEAT_TOP -> R.string.pf_b_beat_top_d
    Badge.RATING_1000 -> R.string.pf_b_rating_1000_d
    Badge.RATING_1400 -> R.string.pf_b_rating_1400_d
    Badge.PUZZLES_10 -> R.string.pf_b_puzzles_10_d
    Badge.PUZZLES_50 -> R.string.pf_b_puzzles_50_d
    Badge.PUZZLE_STREAK_5 -> R.string.pf_b_puzzle_streak_5_d
}

@Composable
private fun ProfileCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) { Column(Modifier.padding(16.dp)) { content() } }
}

/** Avatar, name, rank, rating and the progress to the next rank. */
@Composable
fun ProfileHero(st: Stats, onRename: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val rank = Ranks.index(st.rating)
    val color = RANK_COLORS[rank]
    val name = st.name.ifBlank { stringResource(R.string.pf_default_name) }
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            Modifier
                .background(Brush.linearGradient(listOf(color.copy(alpha = 0.38f), MaterialTheme.colorScheme.surfaceContainerHigh)))
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.border(3.dp, color, CircleShape).padding(3.dp)) { Avatar(name, color, 68) }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Row(Modifier.clickable { editing = true }, verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.pf_edit_name), modifier = Modifier.padding(start = 6.dp).size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(stringResource(RANK_NAMES[rank]), color = color, fontWeight = FontWeight.SemiBold)
                    if (st.since > 0) {
                        Text(
                            stringResource(R.string.pf_since, DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(st.since))),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.Bottom) {
                Text(st.rating.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.pf_peak, st.peak),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                )
            }
            val next = Ranks.next(rank)
            val fraction = if (next == null) 1f else ((st.rating - Ranks.floor(rank)).toFloat() / (next - Ranks.floor(rank))).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.25f))) {
                Box(Modifier.fillMaxWidth(fraction.coerceAtLeast(0.02f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
            }
            Text(
                if (next == null) stringResource(R.string.pf_top_rank) else stringResource(R.string.pf_to_next, next - st.rating, stringResource(RANK_NAMES[rank + 1])),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    if (editing) {
        var text by remember { mutableStateOf(st.name) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.pf_edit_name)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(NAME_MAX) },
                    singleLine = true,
                    supportingText = { Text(stringResource(R.string.pf_name_hint)) },
                )
            },
            confirmButton = { TextButton(onClick = { editing = false; onRename(text) }) { Text(stringResource(R.string.pf_save)) } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun RatingChartCard(ratings: List<Int>) {
    ProfileCard {
        Text(stringResource(R.string.pf_chart), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (ratings.size < 2) {
            Text(stringResource(R.string.pf_chart_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            return@ProfileCard
        }
        val line = MaterialTheme.colorScheme.primary
        val grid = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        val lo = ratings.min()
        val hi = ratings.max()
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$lo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$hi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Canvas(Modifier.fillMaxWidth().height(120.dp).padding(top = 4.dp)) {
            val span = (hi - lo).coerceAtLeast(20).toFloat()
            val pad = 8.dp.toPx()
            val w = size.width - 2 * pad
            val h = size.height - 2 * pad
            fun x(i: Int) = pad + w * i / (ratings.size - 1)
            fun y(v: Int) = pad + h * (1f - (v - lo) / span)
            for (g in 0..2) drawLine(grid, Offset(0f, pad + h * g / 2f), Offset(size.width, pad + h * g / 2f), strokeWidth = 1.dp.toPx())
            val path = Path()
            ratings.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v)) }
            val area = Path().apply {
                addPath(path)
                lineTo(x(ratings.size - 1), size.height)
                lineTo(x(0), size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.35f), Color.Transparent)))
            drawPath(path, line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(line, 4.dp.toPx(), Offset(x(ratings.size - 1), y(ratings.last())))
        }
    }
}

@Composable
private fun WdlBar(w: Int, d: Int, l: Int) {
    val total = (w + d + l).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (w > 0) Box(Modifier.weight(w.toFloat()).height(10.dp).background(Win))
        if (d > 0) Box(Modifier.weight(d.toFloat()).height(10.dp).background(Draw))
        if (l > 0) Box(Modifier.weight(l.toFloat()).height(10.dp).background(Loss))
        if (total == 0) Spacer(Modifier.width(1.dp))
    }
}

private fun pct(a: Int, b: Int) = if (b == 0) "–" else "${(100.0 * a / b).toInt()}%"

@Composable
fun StatsCard(st: Stats, ins: Insights) {
    val russian = java.util.Locale.getDefault().language == "ru"
    ProfileCard {
        Text(stringResource(R.string.pf_stats), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        WdlBar(st.wins, st.draws, st.losses)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat(st.wins.toString(), stringResource(R.string.wins))
            Stat(st.draws.toString(), stringResource(R.string.draws))
            Stat(st.losses.toString(), stringResource(R.string.losses))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat(st.games.toString(), stringResource(R.string.pf_games))
            Stat(pct(st.wins, st.games), stringResource(R.string.pf_win_rate))
            Stat(if (ins.avgMoves == 0) "–" else ins.avgMoves.toString(), stringResource(R.string.pf_avg_moves))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat(pct(ins.whiteWins, ins.whiteGames), stringResource(R.string.pf_as_white))
            Stat(pct(ins.blackWins, ins.blackGames), stringResource(R.string.pf_as_black))
            Stat(ins.checkmates.toString(), stringResource(R.string.pf_mates))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat(st.winStreak.toString(), stringResource(R.string.pf_win_streak))
            Stat(st.bestWinStreak.toString(), stringResource(R.string.best_streak))
        }
        ins.favOpening?.let { o ->
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.pf_fav_opening), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (russian) o.ru else o.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.pf_played_n, ins.favOpeningCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun VsBotsCard(ins: Insights) {
    if (ins.vsBots.isEmpty()) return
    ProfileCard {
        Text(stringResource(R.string.pf_vs_bots), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        for (v in ins.vsBots) {
            val bot = BotLevel.byId(v.botId)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(bot.name, BotColors[(bot.id - 1).coerceIn(0, BotColors.size - 1)], 32)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Row {
                        Text(bot.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${v.wins}/${v.draws}/${v.losses}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(4.dp))
                    WdlBar(v.wins, v.draws, v.losses)
                }
            }
        }
    }
}

@Composable
fun PuzzleStatsCard(st: Stats) {
    ProfileCard {
        Text(stringResource(R.string.pf_puzzles), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat(st.puzzleRating.toString(), stringResource(R.string.puzzle_rating))
            Stat(st.puzzlePeak.toString(), stringResource(R.string.pf_peak_short))
            Stat(st.puzzlesSolved.toString(), stringResource(R.string.solved))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat(st.puzzleStreak.toString(), stringResource(R.string.streak))
            Stat(st.bestStreak.toString(), stringResource(R.string.best_streak))
        }
    }
}

@Composable
fun BadgesCard(st: Stats, ins: Insights) {
    val all = Badge.values().toList()
    val earned = all.count { it.earned(st, ins) }
    ProfileCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.pf_badges), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.pf_badges_count, earned, all.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        for (pair in all.chunked(2)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (b in pair) BadgeTile(b, b.earned(st, ins), Modifier.weight(1f))
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BadgeTile(b: Badge, earned: Boolean, modifier: Modifier) {
    val tint = if (earned) Color(0xFFE8B04B) else MaterialTheme.colorScheme.outline
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (earned) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(tint.copy(alpha = if (earned) 1f else 0.35f)), contentAlignment = Alignment.Center) {
            Text(if (earned) "★" else "·", color = Color(0xFF262421), fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(stringResource(badgeTitle(b)), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Start)
            Text(stringResource(badgeText(b)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
