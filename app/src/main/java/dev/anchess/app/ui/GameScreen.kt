package dev.anchess.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.anchess.app.AppViewModel
import dev.anchess.app.GameSession
import dev.anchess.app.R
import dev.anchess.app.chess.EndReason
import dev.anchess.app.chess.Openings
import dev.anchess.app.chess.Outcome
import dev.anchess.app.chess.Pc

@Composable
fun reasonText(reason: EndReason): String = stringResource(
    when (reason) {
        EndReason.CHECKMATE -> R.string.reason_checkmate
        EndReason.STALEMATE -> R.string.reason_stalemate
        EndReason.INSUFFICIENT -> R.string.reason_insufficient
        EndReason.FIFTY -> R.string.reason_fifty
        EndReason.REPETITION -> R.string.reason_repetition
        EndReason.RESIGN -> R.string.reason_resign
        EndReason.TIMEOUT -> R.string.reason_timeout
        EndReason.AGREED -> R.string.reason_agreed
        EndReason.NONE -> R.string.reason_none
    },
)

@Composable
fun GameScreen(vm: AppViewModel, s: GameSession) {
    val settings = vm.settings
    val haptic = LocalHapticFeedback.current
    var menu by remember { mutableStateOf(false) }
    var confirmResign by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var drawNote by remember { mutableStateOf<String?>(null) }
    val game = s.game
    s.tick.hashCode()

    BackHandler {
        if (s.finished) vm.closeGame() else confirmLeave = true
    }
    LaunchedEffect(game.plyCount) {
        if (settings.haptics && game.plyCount > 0) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val opening = Openings.detect(game.sans)
    val russian = java.util.Locale.getDefault().language == "ru"
    val pos = s.shownPosition
    val botName = s.bot?.name
    val topIsWhite = s.flipped            // the side shown at the top
    val youLabel = stringResource(R.string.you)
    val whiteName = if (s.mode == "bot") (if (s.playerWhite) youLabel else botName ?: "") else stringResource(R.string.white)
    val blackName = if (s.mode == "bot") (if (s.playerWhite) botName ?: "" else youLabel) else stringResource(R.string.black)
    val whiteDetail = if (s.mode == "bot" && !s.playerWhite) "≈${s.bot?.elo}" else if (s.mode == "bot") "${vm.stats.rating}" else ""
    val blackDetail = if (s.mode == "bot" && s.playerWhite) "≈${s.bot?.elo}" else if (s.mode == "bot") "${vm.stats.rating}" else ""
    val diff = game.materialDiff()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (s.finished) vm.closeGame() else confirmLeave = true }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (s.mode == "bot") stringResource(R.string.vs_bot, botName ?: "") else stringResource(R.string.pass_and_play),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    )
                    val line = opening?.let { if (russian) it.ru else it.name }
                    if (line != null) Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.menu)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.offer_draw)) },
                            enabled = !s.finished && game.plyCount > 0,
                            onClick = {
                                menu = false
                                val accepted = vm.offerDraw()
                                if (!accepted) drawNote = "declined"
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.resign)) },
                            enabled = !s.finished && game.plyCount > 0,
                            onClick = { menu = false; if (settings.confirmResign) confirmResign = true else vm.resign() },
                        )
                    }
                }
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                val topWhite = topIsWhite
                PlayerBar(
                    name = if (topWhite) whiteName else blackName,
                    detail = if (topWhite) whiteDetail else blackDetail,
                    avatarColor = if (s.mode == "bot" && ((topWhite && !s.playerWhite) || (!topWhite && s.playerWhite))) BotColors[((s.bot?.id ?: 1) - 1) % BotColors.size] else MaterialTheme.colorScheme.secondary,
                    captured = game.captured(topWhite),
                    capturedOfWhite = !topWhite,
                    lead = if (topWhite) diff.coerceAtLeast(0) else (-diff).coerceAtLeast(0),
                    clock = if (s.timed) (if (topWhite) s.whiteMs else s.blackMs) else null,
                    active = !s.finished && game.plyCount > 0 && game.whiteToMove == topWhite,
                )
                InteractiveBoard(
                    position = pos,
                    flipped = s.flipped,
                    settings = settings,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    interactive = s.humanTurn && s.live,
                    onMove = { vm.humanMove(it) },
                    lastMove = s.shownLastMove,
                    arrows = listOfNotNull(s.hint?.takeIf { s.live }),
                )
                val bottomWhite = !topIsWhite
                PlayerBar(
                    name = if (bottomWhite) whiteName else blackName,
                    detail = if (bottomWhite) whiteDetail else blackDetail,
                    avatarColor = if (s.mode == "bot" && ((bottomWhite && !s.playerWhite) || (!bottomWhite && s.playerWhite))) BotColors[((s.bot?.id ?: 1) - 1) % BotColors.size] else MaterialTheme.colorScheme.secondary,
                    captured = game.captured(bottomWhite),
                    capturedOfWhite = !bottomWhite,
                    lead = if (bottomWhite) diff.coerceAtLeast(0) else (-diff).coerceAtLeast(0),
                    clock = if (s.timed) (if (bottomWhite) s.whiteMs else s.blackMs) else null,
                    active = !s.finished && game.plyCount > 0 && game.whiteToMove == bottomWhite,
                )
                Box(Modifier.fillMaxWidth().height(22.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    if (s.thinking) Text(stringResource(R.string.thinking), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                MoveStrip(game.sans, s.viewPly, onSelect = { s.viewPly = if (it >= game.plyCount) -1 else it }, modifier = Modifier.padding(vertical = 6.dp))
                val note = drawNote
                if (note != null) {
                    Text(stringResource(R.string.draw_declined), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionButton(Icons.AutoMirrored.Filled.Undo, R.string.act_undo, !s.finished && game.plyCount > 0) { vm.undo() }
                ActionButton(Icons.Filled.Lightbulb, R.string.act_hint, s.humanTurn && s.live) { vm.hint() }
                ActionButton(Icons.Filled.SwapVert, R.string.act_flip, true) { s.flipped = !s.flipped }
                ActionButton(Icons.Filled.SkipPrevious, R.string.act_prev, game.plyCount > 0) {
                    val cur = if (s.viewPly < 0) game.plyCount else s.viewPly
                    s.viewPly = (cur - 1).coerceAtLeast(0)
                }
                ActionButton(Icons.Filled.SkipNext, R.string.act_next, !s.live) {
                    val cur = if (s.viewPly < 0) game.plyCount else s.viewPly
                    s.viewPly = if (cur + 1 >= game.plyCount) -1 else cur + 1
                }
            }
        }
    }

    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text(stringResource(R.string.resign_title)) },
            text = { Text(stringResource(R.string.resign_text)) },
            confirmButton = { TextButton(onClick = { confirmResign = false; vm.resign() }) { Text(stringResource(R.string.resign)) } },
            dismissButton = { TextButton(onClick = { confirmResign = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.leave_title)) },
            text = { Text(stringResource(R.string.leave_text)) },
            confirmButton = { TextButton(onClick = { confirmLeave = false; vm.closeGame() }) { Text(stringResource(R.string.leave)) } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.stay)) } },
        )
    }
    val end = s.end
    if (end != null) {
        var show by remember(end) { mutableStateOf(true) }
        if (show) {
            val won = when (end.outcome) {
                Outcome.WHITE_WINS -> s.mode == "bot" && s.playerWhite
                Outcome.BLACK_WINS -> s.mode == "bot" && !s.playerWhite
                else -> false
            }
            val title = when {
                end.outcome == Outcome.DRAW -> stringResource(R.string.result_draw)
                s.mode == "local" -> stringResource(if (end.outcome == Outcome.WHITE_WINS) R.string.white_won else R.string.black_won)
                won -> stringResource(R.string.result_win)
                else -> stringResource(R.string.result_loss)
            }
            AlertDialog(
                onDismissRequest = { show = false },
                title = { Text(title, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(reasonText(end.reason), style = MaterialTheme.typography.bodyLarge)
                        if (s.mode == "bot") {
                            val d = end.ratingDelta
                            Text(
                                stringResource(R.string.rating_now, end.newRating, (if (d >= 0) "+" else "") + d),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                color = if (d >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                },
                confirmButton = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { vm.rematch() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rematch)) }
                        OutlinedButton(onClick = { vm.startReview(game, if (s.mode == "bot") "$youLabel – ${botName ?: ""}" else "$whiteName – $blackName"); show = false }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.review_game)) }
                        TextButton(onClick = { vm.closeGame() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.new_game)) }
                    }
                },
                dismissButton = { TextButton(onClick = { show = false }) { Text(stringResource(R.string.close)) } },
            )
        }
    }
}

@Composable
private fun ActionButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: Int, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = stringResource(label), tint = tint)
        Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}
