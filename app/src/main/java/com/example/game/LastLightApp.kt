package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.ui.CityMapScreen
import com.example.game.ui.DiagnosticsScreen
import com.example.game.ui.GameScreen
import com.example.game.ui.LevelSelectScreen
import com.example.game.ui.SettingsDialog

@Composable
fun LastLightApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Entire UI is Arabic RTL (the puzzle board inside overrides strictly to LTR).
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Crossfade(
            targetState = state.screen,
            animationSpec = tween(if (state.progress.settings.reducedMotion) 0 else 220),
            label = "screen_transition",
        ) { screen ->
            when (screen) {
                is AppScreen.CityMap -> {
                    CityMapScreen(
                        progress = state.progress,
                        onSelectWorld = viewModel::openWorld,
                        onOpenSettings = viewModel::openSettings,
                    )
                }

                is AppScreen.LevelSelect -> {
                    BackHandler { viewModel.navigateBack() }
                    val worldLevels = state.levels.filter { it.world == screen.world }.sortedBy { it.index }
                    LevelSelectScreen(
                        world = screen.world,
                        levels = worldLevels,
                        progress = state.progress,
                        onSelectLevel = viewModel::openLevel,
                        onBack = viewModel::navigateBack,
                    )
                }

                is AppScreen.Game -> {
                    BackHandler { viewModel.navigateBack() }
                    val level = state.currentLevel
                    if (level != null) {
                        GameScreen(
                            level = level,
                            stateMask = state.stateMask,
                            simulation = state.simulation,
                            taps = state.taps,
                            canUndo = state.undoStack.isNotEmpty(),
                            hintsRemaining = state.progress.hintsRemaining,
                            usedHintThisAttempt = state.usedHintThisAttempt,
                            lockedObjectIndices = state.lockedObjectIndices,
                            burstEvents = state.burstEvents,
                            reducedMotion = state.progress.settings.reducedMotion,
                            showTutorial = level.index == 1 && !state.hasDismissedTutorial,
                            transientMessage = state.transientMessage,
                            winState = state.winState,
                            onCellTap = viewModel::onCellTapped,
                            onUndo = viewModel::undo,
                            onRestart = viewModel::restartLevel,
                            onHint = viewModel::useHint,
                            onBack = viewModel::navigateBack,
                            onNextLevel = viewModel::openNextLevel,
                            onGoToMap = viewModel::navigateToMap,
                        )
                    }
                }

                is AppScreen.Diagnostics -> {
                    BackHandler { viewModel.navigateBack() }
                    DiagnosticsScreen(
                        state = state.diagnostics,
                        onRerun = viewModel::runDiagnostics,
                        onBack = viewModel::navigateBack,
                    )
                }
            }
        }

        if (state.showSettings) {
            SettingsDialog(
                settings = state.progress.settings,
                onUpdateSettings = viewModel::updateSettings,
                onResetProgress = viewModel::resetProgress,
                onOpenDiagnostics = viewModel::openDiagnostics,
                onDismiss = viewModel::closeSettings,
            )
        }
    }
}
