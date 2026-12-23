package com.example.game.data

import android.content.Context
import com.example.game.engine.LevelData
import com.example.game.engine.LevelJsonParser

/**
 * Loads all 50 levels from assets/levels.json.
 */
class LevelRepository(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var cachedLevels: List<LevelData>? = null

    fun getAllLevels(): List<LevelData> {
        cachedLevels?.let { return it }
        val json = appContext.assets.open(LEVELS_ASSET_PATH).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val parsed = LevelJsonParser.parseLevels(json)
        cachedLevels = parsed
        return parsed
    }

    fun levelsForWorld(world: Int): List<LevelData> =
        getAllLevels().filter { it.world == world }.sortedBy { it.index }

    fun findLevel(levelId: String): LevelData? =
        getAllLevels().firstOrNull { it.id == levelId }

    fun nextLevelAfter(current: LevelData): LevelData? {
        val all = getAllLevels()
        val idx = all.indexOfFirst { it.id == current.id }
        return if (idx >= 0 && idx + 1 < all.size) all[idx + 1] else null
    }

    companion object {
        const val LEVELS_ASSET_PATH = "levels.json"
    }
}
