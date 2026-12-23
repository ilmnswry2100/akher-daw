package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundAndHaptics
import com.example.game.data.LevelRepository
import com.example.game.data.ProgressData
import com.example.game.data.ProgressStore
import com.example.game.data.SettingsData
import com.example.game.data.SharedPrefsProgressStore
import com.example.game.engine.LevelData
import com.example.game.engine.LevelSolver
import com.example.game.engine.LevelValidationResult
import com.example.game.engine.LightEngine
import com.example.game.engine.RuleCheckResult
import com.example.game.engine.SimulationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object CityMap : AppScreen
    data class LevelSelect(val world: Int) : AppScreen
    data class Game(val levelId: String) : AppScreen
    data object Diagnostics : AppScreen
}

data class WinState(
    val level: LevelData,
    val taps: Int,
    val minTaps: Int,
    val starsEarned: Int,
    val gainedNewStars: Int,
    val earnedBonusHints: Int,
    val isNewBest: Boolean,
    val usedHint: Boolean,
    val worldCompleted: Boolean,
    val hasNextLevel: Boolean,
    val nextLevelUnlocked: Boolean,
    val isFinalLevel: Boolean,
)

data class CrystalBurstEvent(
    val id: Long,
    val x: Int,
    val y: Int,
    val color: com.example.game.engine.BeamColor,
)

data class DiagnosticsState(
    val isRunning: Boolean = false,
    val ruleResults: List<RuleCheckResult> = emptyList(),
    val levelResults: List<LevelValidationResult> = emptyList(),
)

data class GameUiState(
    val screen: AppScreen = AppScreen.CityMap,
    val levels: List<LevelData> = emptyList(),
    val progress: ProgressData = ProgressData.default(),
    val showSettings: Boolean = false,
    // Active game session
    val currentLevel: LevelData? = null,
    val currentMinTaps: Int = 0,
    val stateMask: Int = 0,          // Immediately updated when player taps (drives rotation)
    val beamStateMask: Int = 0,      // Redraws right after 150ms mirror rotation (or instant if reduced motion)
    val simulation: SimulationResult? = null,
    val taps: Int = 0,
    val undoStack: List<Int> = emptyList(),
    val lockedObjectIndices: Set<Int> = emptySet(),
    val usedHintThisAttempt: Boolean = false,
    val hasDismissedTutorial: Boolean = false,
    val transientMessage: String? = null,
    val winState: WinState? = null,
    val burstEvents: List<CrystalBurstEvent> = emptyList(),
    val diagnostics: DiagnosticsState = DiagnosticsState(),
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val levelRepository = LevelRepository(application)
    private val progressStore: ProgressStore = SharedPrefsProgressStore(application)
    private val feedback = SoundAndHaptics(application)

    private val minTapsCache = HashMap<String, Int>()
    private var beamRedrawJob: Job? = null
    private var messageClearJob: Job? = null
    private var burstIdCounter = 0L

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        val loadedLevels = levelRepository.getAllLevels()
        val loadedProgress = progressStore.load()
        _uiState.update {
            it.copy(
                levels = loadedLevels,
                progress = loadedProgress,
            )
        }
    }

    fun navigateToMap() {
        beamRedrawJob?.cancel()
        _uiState.update {
            it.copy(
                screen = AppScreen.CityMap,
                winState = null,
                transientMessage = null,
            )
        }
    }

    fun openWorld(world: Int) {
        val progress = _uiState.value.progress
        if (!progress.isWorldUnlocked(world)) return
        _uiState.update {
            it.copy(
                screen = AppScreen.LevelSelect(world),
                winState = null,
                transientMessage = null,
            )
        }
    }

    fun openLevel(levelId: String) {
        val level = _uiState.value.levels.firstOrNull { it.id == levelId } ?: return
        if (!_uiState.value.progress.isLevelUnlocked(level)) return
        startLevel(level)
    }

    fun openNextLevel() {
        val current = _uiState.value.currentLevel ?: return
        val next = levelRepository.nextLevelAfter(current) ?: return
        if (_uiState.value.progress.isLevelUnlocked(next)) {
            startLevel(next)
        } else {
            openWorld(current.world)
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun openDiagnostics() {
        _uiState.update {
            it.copy(
                showSettings = false,
                screen = AppScreen.Diagnostics,
            )
        }
        runDiagnostics()
    }

    fun navigateBack() {
        when (val screen = _uiState.value.screen) {
            is AppScreen.CityMap -> Unit
            is AppScreen.LevelSelect -> navigateToMap()
            is AppScreen.Game -> {
                val level = _uiState.value.currentLevel
                if (level != null) {
                    openWorld(level.world)
                } else {
                    navigateToMap()
                }
            }
            is AppScreen.Diagnostics -> navigateToMap()
        }
    }

    private fun startLevel(level: LevelData) {
        beamRedrawJob?.cancel()
        val initMask = level.initialMask
        val sim = LightEngine.simulate(level, initMask)
        val cachedMin = minTapsCache[level.id]
        _uiState.update {
            it.copy(
                screen = AppScreen.Game(level.id),
                currentLevel = level,
                currentMinTaps = cachedMin ?: 1,
                stateMask = initMask,
                beamStateMask = initMask,
                simulation = sim,
                taps = 0,
                undoStack = emptyList(),
                lockedObjectIndices = emptySet(),
                usedHintThisAttempt = false,
                hasDismissedTutorial = false,
                transientMessage = null,
                winState = null,
                burstEvents = emptyList(),
            )
        }
        if (cachedMin == null) {
            viewModelScope.launch(Dispatchers.Default) {
                val solved = LevelSolver.solve(level)
                val min = if (solved.isSolvable) solved.minTaps else 1
                minTapsCache[level.id] = min
                _uiState.update { state ->
                    if (state.currentLevel?.id == level.id) {
                        state.copy(currentMinTaps = min)
                    } else state
                }
            }
        }
    }

    fun onCellTapped(cellX: Int, cellY: Int) {
        val state = _uiState.value
        val level = state.currentLevel ?: return
        if (state.winState != null) return

        val objIdx = level.objects.indexOfFirst { it.x == cellX && it.y == cellY }
        if (objIdx < 0) return
        val obj = level.objects[objIdx]
        if (!obj.isRotatable) return
        if (objIdx in state.lockedObjectIndices) {
            showTransientMessage(Strings.HINT_LOCKED_DESC)
            return
        }

        val bit = level.rotatableIndices.indexOf(objIdx)
        if (bit < 0) return

        val newMask = state.stateMask xor (1 shl bit)
        val settings = state.progress.settings

        feedback.playTap(settings.soundEnabled)
        feedback.vibrateTap(settings.vibrationEnabled)

        _uiState.update {
            it.copy(
                stateMask = newMask,
                taps = it.taps + 1,
                undoStack = it.undoStack + state.stateMask,
                hasDismissedTutorial = true,
            )
        }

        scheduleBeamEvaluation(level, newMask)
    }

    fun undo() {
        val state = _uiState.value
        val level = state.currentLevel ?: return
        if (state.winState != null || state.undoStack.isEmpty()) return

        val prevMask = state.undoStack.last()
        val settings = state.progress.settings
        feedback.playTap(settings.soundEnabled)
        feedback.vibrateTap(settings.vibrationEnabled)

        // Note per Section 6: Undo restores the board but does NOT lower the tap counter.
        _uiState.update {
            it.copy(
                stateMask = prevMask,
                undoStack = it.undoStack.dropLast(1),
            )
        }
        scheduleBeamEvaluation(level, prevMask)
    }

    fun restartLevel() {
        val level = _uiState.value.currentLevel ?: return
        val settings = _uiState.value.progress.settings
        feedback.playTap(settings.soundEnabled)
        feedback.vibrateTap(settings.vibrationEnabled)
        startLevel(level)
    }

    fun useHint() {
        val state = _uiState.value
        val level = state.currentLevel ?: return
        if (state.winState != null) return

        val hintsLeft = state.progress.hintsRemaining
        if (hintsLeft <= 0) {
            showTransientMessage(Strings.NO_HINTS_MESSAGE)
            return
        }

        val suggestion = LevelSolver.findHint(
            level = level,
            currentMask = state.stateMask,
            lockedObjectIndices = state.lockedObjectIndices,
        )

        if (suggestion == null) {
            showTransientMessage(Strings.ALL_CORRECT_HINT_MESSAGE)
            return
        }

        val bit = level.rotatableIndices.indexOf(suggestion.objectIndex)
        if (bit < 0) return

        val targetBit = if (suggestion.targetOrientation == com.example.game.engine.Orientation.BACKSLASH) 1 else 0
        val newMask = if (targetBit == 1) {
            state.stateMask or (1 shl bit)
        } else {
            state.stateMask and (1 shl bit).inv()
        }

        val updatedProgress = state.progress.copy(hintsRemaining = hintsLeft - 1)
        progressStore.save(updatedProgress)

        val settings = state.progress.settings
        feedback.playHint(settings.soundEnabled)
        feedback.vibrateCrystal(settings.vibrationEnabled)

        // Hint sets the object, locks it for this attempt, and caps stars at 2.
        _uiState.update {
            it.copy(
                progress = updatedProgress,
                stateMask = newMask,
                lockedObjectIndices = it.lockedObjectIndices + suggestion.objectIndex,
                usedHintThisAttempt = true,
                hasDismissedTutorial = true,
            )
        }
        showTransientMessage(Strings.HINT_CAPPED_NOTICE)
        scheduleBeamEvaluation(level, newMask)
    }

    private fun scheduleBeamEvaluation(level: LevelData, mask: Int) {
        beamRedrawJob?.cancel()
        val reducedMotion = _uiState.value.progress.settings.reducedMotion
        beamRedrawJob = viewModelScope.launch {
            if (!reducedMotion) {
                // Mirror rotation takes 150ms; beam redraws right after.
                delay(150L)
            }
            applySimulation(level, mask)
        }
    }

    private fun applySimulation(level: LevelData, mask: Int) {
        val prevState = _uiState.value
        if (prevState.currentLevel?.id != level.id) return

        val prevLit = prevState.simulation?.litCrystalIndices ?: emptySet()
        val sim = LightEngine.simulate(level, mask)
        val newlyLit = sim.litCrystalIndices - prevLit
        val settings = prevState.progress.settings

        val newBursts = if (newlyLit.isNotEmpty() && !settings.reducedMotion) {
            newlyLit.map { idx ->
                val obj = level.objects[idx]
                CrystalBurstEvent(
                    id = ++burstIdCounter,
                    x = obj.x,
                    y = obj.y,
                    color = obj.color ?: com.example.game.engine.BeamColor.WHITE,
                )
            }
        } else {
            emptyList()
        }

        if (newlyLit.isNotEmpty() && !sim.isWin) {
            feedback.playCrystalLit(sim.litCrystalIndices.size, settings.soundEnabled)
            feedback.vibrateCrystal(settings.vibrationEnabled)
        }

        _uiState.update {
            it.copy(
                beamStateMask = mask,
                simulation = sim,
                burstEvents = (it.burstEvents + newBursts).takeLast(12),
            )
        }

        if (newBursts.isNotEmpty()) {
            val burstIds = newBursts.map { it.id }.toSet()
            viewModelScope.launch {
                delay(700L)
                _uiState.update { s ->
                    s.copy(burstEvents = s.burstEvents.filterNot { it.id in burstIds })
                }
            }
        }

        if (sim.isWin) {
            handleWin(level)
        }
    }

    private fun handleWin(level: LevelData) {
        val state = _uiState.value
        val minTaps = minTapsCache[level.id] ?: LevelSolver.solve(level).minTaps.coerceAtLeast(1)
        minTapsCache[level.id] = minTaps

        val stars = ProgressData.computeStars(
            taps = state.taps,
            minTaps = minTaps,
            usedHint = state.usedHintThisAttempt,
        )
        val prevWorldDone = state.progress.solvedCountForWorld(level.world) == ProgressData.LEVELS_PER_WORLD
        val (updatedProgress, delta) = state.progress.recordWin(level.id, stars, state.taps)
        progressStore.save(updatedProgress)

        val nowWorldDone = updatedProgress.solvedCountForWorld(level.world) == ProgressData.LEVELS_PER_WORLD
        val nextLevel = levelRepository.nextLevelAfter(level)
        val nextUnlocked = nextLevel != null && updatedProgress.isLevelUnlocked(nextLevel)

        val settings = updatedProgress.settings
        feedback.playWin(settings.soundEnabled)
        feedback.vibrateWin(settings.vibrationEnabled)

        _uiState.update {
            it.copy(
                progress = updatedProgress,
                currentMinTaps = minTaps,
                winState = WinState(
                    level = level,
                    taps = state.taps,
                    minTaps = minTaps,
                    starsEarned = stars,
                    gainedNewStars = delta.gainedNewStars,
                    earnedBonusHints = delta.earnedBonusHints,
                    isNewBest = delta.isNewBest,
                    usedHint = state.usedHintThisAttempt,
                    worldCompleted = !prevWorldDone && nowWorldDone,
                    hasNextLevel = nextLevel != null,
                    nextLevelUnlocked = nextUnlocked,
                    isFinalLevel = nextLevel == null,
                ),
            )
        }
    }

    private fun showTransientMessage(msg: String) {
        messageClearJob?.cancel()
        _uiState.update { it.copy(transientMessage = msg) }
        messageClearJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { if (it.transientMessage == msg) it.copy(transientMessage = null) else it }
        }
    }

    fun updateSettings(transform: (SettingsData) -> SettingsData) {
        val current = _uiState.value.progress
        val updated = current.copy(settings = transform(current.settings))
        progressStore.save(updated)
        _uiState.update { it.copy(progress = updated) }
    }

    fun resetProgress() {
        val keepSettings = _uiState.value.progress.settings
        val fresh = ProgressData.default().copy(settings = keepSettings)
        progressStore.save(fresh)
        _uiState.update {
            it.copy(
                progress = fresh,
                showSettings = false,
                screen = AppScreen.CityMap,
                winState = null,
                currentLevel = null,
            )
        }
    }

    fun runDiagnostics() {
        _uiState.update {
            it.copy(diagnostics = DiagnosticsState(isRunning = true))
        }
        viewModelScope.launch(Dispatchers.Default) {
            val rules = LevelSolver.runEngineRuleChecks()
            val levels = _uiState.value.levels
            val levelResults = LevelSolver.validateAllLevels(levels)
            _uiState.update {
                it.copy(
                    diagnostics = DiagnosticsState(
                        isRunning = false,
                        ruleResults = rules,
                        levelResults = levelResults,
                    )
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        beamRedrawJob?.cancel()
        messageClearJob?.cancel()
    }
}
