package com.example

import com.example.game.data.ProgressData
import com.example.game.data.SettingsData
import com.example.game.engine.BeamColor
import com.example.game.engine.Direction
import com.example.game.engine.LevelData
import com.example.game.engine.LevelJsonParser
import com.example.game.engine.LevelObject
import com.example.game.engine.LevelSolver
import com.example.game.engine.LightEngine
import com.example.game.engine.ObjectType
import com.example.game.engine.Orientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LastLightEngineAndLevelsTest {

    private fun loadLevelsFromAssets(): List<LevelData> {
        val candidates = listOf(
            File("src/main/assets/levels.json"),
            File("app/src/main/assets/levels.json"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not find levels.json from cwd=${File(".").absolutePath}")
        return LevelJsonParser.parseLevels(file.readText(Charsets.UTF_8))
    }

    @Test
    fun allEngineRuleChecksPass() {
        val results = LevelSolver.runEngineRuleChecks()
        val failures = results.filterNot { it.passed }
        assertTrue(
            "Engine rule failures: ${failures.joinToString { "${it.name}: ${it.detail}" }}",
            failures.isEmpty(),
        )
    }

    @Test
    fun mirrorReflectionMatchesExactSpec() {
        // "/" : right->up, up->right, left->down, down->left
        assertEquals(Direction.UP, LightEngine.reflect(Direction.RIGHT, Orientation.SLASH))
        assertEquals(Direction.RIGHT, LightEngine.reflect(Direction.UP, Orientation.SLASH))
        assertEquals(Direction.DOWN, LightEngine.reflect(Direction.LEFT, Orientation.SLASH))
        assertEquals(Direction.LEFT, LightEngine.reflect(Direction.DOWN, Orientation.SLASH))
        // "\" : right->down, down->right, left->up, up->left
        assertEquals(Direction.DOWN, LightEngine.reflect(Direction.RIGHT, Orientation.BACKSLASH))
        assertEquals(Direction.RIGHT, LightEngine.reflect(Direction.DOWN, Orientation.BACKSLASH))
        assertEquals(Direction.UP, LightEngine.reflect(Direction.LEFT, Orientation.BACKSLASH))
        assertEquals(Direction.LEFT, LightEngine.reflect(Direction.UP, Orientation.BACKSLASH))
    }

    @Test
    fun infiniteLoopTerminatesSafelyAndDetectsColoredState() {
        val loopLevel = LevelData(
            id = "loop_test",
            world = 1,
            index = 1,
            size = 5,
            objects = listOf(
                LevelObject(ObjectType.SOURCE, 0, 1, direction = Direction.RIGHT),
                LevelObject(ObjectType.MIRROR, 3, 1, orientation = Orientation.BACKSLASH, fixed = true),
                LevelObject(ObjectType.MIRROR, 3, 3, orientation = Orientation.SLASH, fixed = true),
                LevelObject(ObjectType.MIRROR, 1, 3, orientation = Orientation.BACKSLASH, fixed = true),
                LevelObject(ObjectType.SPLITTER, 1, 1, orientation = Orientation.SLASH, fixed = true),
                LevelObject(ObjectType.CRYSTAL, 2, 1, color = BeamColor.WHITE),
            ),
        )
        val sim = LightEngine.simulate(loopLevel)
        assertTrue(sim.isWin)
        assertTrue(sim.segments.size <= 32)
    }

    @Test
    fun hintFinderRespectsLockedObjects() {
        val lvl = LevelData(
            id = "hint_test",
            world = 1,
            index = 1,
            size = 5,
            objects = listOf(
                LevelObject(ObjectType.SOURCE, 0, 2, direction = Direction.RIGHT),
                LevelObject(ObjectType.MIRROR, 2, 2, orientation = Orientation.SLASH),
                LevelObject(ObjectType.CRYSTAL, 2, 4, color = BeamColor.WHITE),
            ),
        )
        val hint = LevelSolver.findHint(lvl, lvl.initialMask, emptySet())
        assertNotNull(hint)
        assertEquals(1, hint!!.objectIndex)
        assertEquals(Orientation.BACKSLASH, hint.targetOrientation)
    }

    @Test
    fun allFiftyLevelsPassFullValidation() {
        val levels = loadLevelsFromAssets()
        assertEquals("Expected exactly 50 levels", 50, levels.size)

        // Check 10 levels per world (worlds 1..5)
        for (w in 1..5) {
            val worldLevels = levels.filter { it.world == w }.sortedBy { it.index }
            assertEquals("World $w should have 10 levels", 10, worldLevels.size)
            assertEquals((1..10).toList(), worldLevels.map { it.index })
        }

        val results = LevelSolver.validateAllLevels(levels)
        val failures = results.filterNot { it.passed }
        assertTrue(
            "Level validation failed for ${failures.size} levels:\n" +
                failures.joinToString("\n") { "${it.levelId}: ${it.issues.joinToString("; ")}" },
            failures.isEmpty(),
        )
    }

    @Test
    fun scoringHintCapUnlockAndCorruptRecovery() {
        // Scoring rules
        assertEquals(3, ProgressData.computeStars(taps = 4, minTaps = 4, usedHint = false))
        assertEquals(2, ProgressData.computeStars(taps = 4, minTaps = 4, usedHint = true))
        assertEquals(2, ProgressData.computeStars(taps = 7, minTaps = 4, usedHint = false))
        assertEquals(1, ProgressData.computeStars(taps = 8, minTaps = 4, usedHint = false))

        // Hint rewards: start with 2, +1 per 5 new stars
        var p = ProgressData.default()
        assertEquals(2, p.hintsRemaining)
        val (p1, d1) = p.recordWin("w1_l1", stars = 3, taps = 2)
        assertEquals(3, d1.gainedNewStars)
        assertEquals(0, d1.earnedBonusHints)
        assertEquals(2, p1.hintsRemaining)

        val (p2, d2) = p1.recordWin("w1_l2", stars = 3, taps = 3)
        assertEquals(3, d2.gainedNewStars)
        assertEquals(1, d2.earnedBonusHints)
        assertEquals(3, p2.hintsRemaining)

        // World unlock requires boss (L10) solved AND >= 16 stars
        assertFalse(p2.isWorldUnlocked(2))
        var w1 = ProgressData.default()
        for (i in 1..10) {
            val stars = if (i <= 6) 2 else 1 // 12 + 4 = 16 stars
            w1 = w1.recordWin("w1_l$i", stars = stars, taps = 3).first
        }
        assertEquals(16, w1.starsForWorld(1))
        assertTrue(w1.isWorldUnlocked(2))

        // JSON roundtrip & corrupt recovery
        val withSettings = w1.copy(settings = SettingsData(soundEnabled = false, vibrationEnabled = true, reducedMotion = true))
        val parsed = ProgressData.fromJsonSafe(withSettings.toJson())
        assertEquals(withSettings, parsed)
        assertEquals(ProgressData.default(), ProgressData.fromJsonSafe("{corrupt!!"))
        assertEquals(ProgressData.default(), ProgressData.fromJsonSafe("{\"version\":99}"))
        assertEquals(ProgressData.default(), ProgressData.fromJsonSafe(null))
    }
}
