package dev.kevin.kevetal.ui.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevetal.game.GameEvent
import dev.kevin.kevetal.game.GameMode
import dev.kevin.kevetal.game.GameUiState
import dev.kevin.kevetal.game.Overlay
import dev.kevin.kevetal.presentation.game.GameViewModel
import dev.kevin.kevetal.scene.BoardScene
import dev.kevin.kevetal.ui.components.ScreenBackground
import dev.kevin.kevetal.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    mode: GameMode,
    viewModel: GameViewModel = koinViewModel { parametersOf(mode) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { viewModel.onBack() }
    GameScreenContent(state, viewModel.scene, viewModel::now, viewModel::onEvent, viewModel::starShown, viewModel::chestShown)
}

/**
 * L'écran de jeu. De haut en bas, toujours au même endroit : la barre du niveau, le bandeau de
 * conseil (hauteur fixe : le plateau ne bouge jamais), le plateau, le pavé des chiffres, puis les
 * trois outils sous le pouce.
 */
@Composable
fun GameScreenContent(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit = {},
    onChest: () -> Unit = {},
) {
    var preview by remember { mutableStateOf<Int?>(null) }
    ScreenBackground(Modifier.testTag("ecran-partie")) {
        Column(Modifier.fillMaxSize()) {
            GameTopBar(state, scene, now, onEvent)
            MessageStrip(state)
            BoardView(
                state = state,
                scene = scene,
                now = now,
                preview = preview,
                onTap = { onEvent(GameEvent.CellTapped(it)) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.s))
            Keypad(state, onEvent, onPreview = { preview = it })
            GameToolBar(state, onEvent)
        }
        when (val overlay = state.overlay) {
            Overlay.None -> Unit
            Overlay.Pause -> PauseSheet(onEvent)
            is Overlay.Won -> WinOverlay(overlay, state.mode, onEvent, onStar, onChest)
            is Overlay.Lost -> LostOverlay(overlay, state.game, state.canUndo, onEvent)
        }
    }
}
