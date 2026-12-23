package com.example.game.data

import com.example.game.engine.LevelData
import com.example.game.engine.SimpleJson

/**
 * Persisted player settings & progression model with versioning and safe corrupt-data recovery.
 */
data class SettingsData(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
)

data class ProgressData(
    val version: Int = CURRENT_VERSION,
    val bestStars: Map<String, Int> = emptyMap(),
    val bestTaps: Map<String, Int> = emptyMap(),
    val hintsRemaining: Int = INITIAL_HINTS,
    val starProgressTowardHint: Int = 0, // 0..4 remainder toward next bonus hint
    val settings: SettingsData = SettingsData(),
) {
    companion object {
        const val CURRENT_VERSION = 1
        const val INITIAL_HINTS = 2
        const val STARS_PER_HINT = 5
        const val WORLD_UNLOCK_MIN_STARS = 16
        const val MAX_WORLD_STARS = 30
        const val TOTAL_WORLDS = 5
        const val LEVELS_PER_WORLD = 10

        fun default(): ProgressData = ProgressData()

        /**
         * Pure scoring rule (Section 6):
         * 3 stars: taps <= minTaps
         * 2 stars: taps <= minTaps + 3
         * 1 star: any solve
         * Using a hint caps the attempt at 2 stars.
         */
        fun computeStars(taps: Int, minTaps: Int, usedHint: Boolean): Int {
            val raw = when {
                taps <= minTaps -> 3
                taps <= minTaps + 3 -> 2
                else -> 1
            }
            return if (usedHint) minOf(raw, 2) else raw
        }

        /**
         * Safe JSON deserialization: returns default ProgressData on any missing/corrupt/unknown payload.
         */
        fun fromJsonSafe(json: String?): ProgressData {
            if (json.isNullOrBlank()) return default()
            return try {
                val root = SimpleJson.parse(json) as? Map<*, *> ?: return default()
                val version = (root["version"] as? Number)?.toInt() ?: return default()
                if (version != CURRENT_VERSION) return default()

                val rawStars = root["bestStars"] as? Map<*, *> ?: emptyMap<Any?, Any?>()
                val bestStars = LinkedHashMap<String, Int>()
                rawStars.forEach { (k, v) ->
                    if (k is String && v is Number) {
                        val s = v.toInt().coerceIn(0, 3)
                        if (s > 0) bestStars[k] = s
                    }
                }

                val rawTaps = root["bestTaps"] as? Map<*, *> ?: emptyMap<Any?, Any?>()
                val bestTaps = LinkedHashMap<String, Int>()
                rawTaps.forEach { (k, v) ->
                    if (k is String && v is Number) {
                        val t = v.toInt()
                        if (t >= 0) bestTaps[k] = t
                    }
                }

                val hints = ((root["hintsRemaining"] as? Number)?.toInt() ?: INITIAL_HINTS).coerceIn(0, 999)
                val remainder = ((root["starProgressTowardHint"] as? Number)?.toInt() ?: 0)
                    .coerceIn(0, STARS_PER_HINT - 1)

                val sMap = root["settings"] as? Map<*, *>
                val settings = SettingsData(
                    soundEnabled = (sMap?.get("soundEnabled") as? Boolean) ?: true,
                    vibrationEnabled = (sMap?.get("vibrationEnabled") as? Boolean) ?: true,
                    reducedMotion = (sMap?.get("reducedMotion") as? Boolean) ?: false,
                )

                ProgressData(
                    version = CURRENT_VERSION,
                    bestStars = bestStars,
                    bestTaps = bestTaps,
                    hintsRemaining = hints,
                    starProgressTowardHint = remainder,
                    settings = settings,
                )
            } catch (_: Throwable) {
                default()
            }
        }
    }

    fun starsForWorld(world: Int): Int {
        var total = 0
        for (idx in 1..LEVELS_PER_WORLD) {
            total += bestStars["w${world}_l$idx"] ?: 0
        }
        return total
    }

    fun solvedCountForWorld(world: Int): Int {
        var count = 0
        for (idx in 1..LEVELS_PER_WORLD) {
            if ((bestStars["w${world}_l$idx"] ?: 0) > 0) count++
        }
        return count
    }

    fun totalStars(): Int = bestStars.values.sum()

    fun isWorldUnlocked(world: Int): Boolean {
        if (world <= 1) return true
        val prev = world - 1
        val prevBossSolved = (bestStars["w${prev}_l10"] ?: 0) > 0
        val prevStars = starsForWorld(prev)
        return prevBossSolved && prevStars >= WORLD_UNLOCK_MIN_STARS
    }

    fun isLevelUnlocked(level: LevelData): Boolean {
        if (!isWorldUnlocked(level.world)) return false
        if (level.index <= 1) return true
        val prevId = "w${level.world}_l${level.index - 1}"
        return (bestStars[prevId] ?: 0) > 0
    }

    fun recordWin(levelId: String, stars: Int, taps: Int): Pair<ProgressData, WinDelta> {
        val prevStars = bestStars[levelId] ?: 0
        val prevTaps = bestTaps[levelId]
        val newStars = maxOf(prevStars, stars)
        val newBestTaps = if (prevTaps == null) taps else minOf(prevTaps, taps)
        val gainedStars = (newStars - prevStars).coerceAtLeast(0)

        val totalRemainder = starProgressTowardHint + gainedStars
        val earnedHints = totalRemainder / STARS_PER_HINT
        val nextRemainder = totalRemainder % STARS_PER_HINT

        val updatedStars = bestStars.toMutableMap().apply { put(levelId, newStars) }
        val updatedTaps = bestTaps.toMutableMap().apply { put(levelId, newBestTaps) }

        val next = copy(
            bestStars = updatedStars,
            bestTaps = updatedTaps,
            hintsRemaining = hintsRemaining + earnedHints,
            starProgressTowardHint = nextRemainder,
        )
        return next to WinDelta(
            gainedNewStars = gainedStars,
            earnedBonusHints = earnedHints,
            isNewBest = prevStars == 0 || stars > prevStars || (prevTaps != null && taps < prevTaps),
        )
    }

    fun toJson(): String {
        val starsEntries = bestStars.entries.joinToString(",") { (k, v) ->
            "\"${escapeJson(k)}\":$v"
        }
        val tapsEntries = bestTaps.entries.joinToString(",") { (k, v) ->
            "\"${escapeJson(k)}\":$v"
        }
        return buildString {
            append('{')
            append("\"version\":").append(CURRENT_VERSION).append(',')
            append("\"bestStars\":{").append(starsEntries).append("},")
            append("\"bestTaps\":{").append(tapsEntries).append("},")
            append("\"hintsRemaining\":").append(hintsRemaining).append(',')
            append("\"starProgressTowardHint\":").append(starProgressTowardHint).append(',')
            append("\"settings\":{")
            append("\"soundEnabled\":").append(settings.soundEnabled).append(',')
            append("\"vibrationEnabled\":").append(settings.vibrationEnabled).append(',')
            append("\"reducedMotion\":").append(settings.reducedMotion)
            append("}}")
        }
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}

data class WinDelta(
    val gainedNewStars: Int,
    val earnedBonusHints: Int,
    val isNewBest: Boolean,
)
