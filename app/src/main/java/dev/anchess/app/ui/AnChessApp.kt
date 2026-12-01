package dev.anchess.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.vector.ImageVector
import dev.anchess.app.AppViewModel
import dev.anchess.app.R
import dev.anchess.app.chess.Opening

@Composable
fun AnChessApp(vm: AppViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openedOpening by remember { mutableStateOf<Opening?>(null) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }

    val review = vm.review
    val session = vm.session
    val puzzle = vm.puzzle
    when {
        review != null -> ReviewScreen(vm, review)
        session != null -> GameScreen(vm, session)
        puzzle != null -> PuzzleScreen(vm, puzzle)
        openedOpening != null -> OpeningScreen(vm, openedOpening!!) { openedOpening = null }
        settingsOpen -> SettingsScreen(vm) { settingsOpen = false }
        else -> Scaffold(
            bottomBar = {
                NavigationBar {
                    val items: List<Triple<Int, ImageVector, Int>> = listOf(
                        Triple(0, Icons.Filled.PlayArrow, R.string.tab_play),
                        Triple(1, Icons.Filled.Extension, R.string.tab_puzzles),
                        Triple(2, Icons.Filled.School, R.string.tab_learn),
                        Triple(3, Icons.Filled.Person, R.string.tab_profile),
                    )
                    for ((i, icon, label) in items) {
                        NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(icon, contentDescription = null) }, label = { Text(stringResource(label)) })
                    }
                }
            },
        ) { padding: PaddingValues ->
            Box(Modifier.fillMaxSize().padding(padding).statusBarsPadding()) {
                when (tab) {
                    0 -> PlayTab(vm)
                    1 -> PuzzlesTab(vm)
                    2 -> LearnTab(onOpen = { openedOpening = it })
                    else -> ProfileTab(vm, onSettings = { settingsOpen = true })
                }
            }
        }
    }
}
