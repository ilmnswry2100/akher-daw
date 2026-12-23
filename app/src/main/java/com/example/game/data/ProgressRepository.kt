package com.example.game.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists player progress JSON safely with schema versioning and corruption fallback.
 */
interface ProgressStore {
    fun load(): ProgressData
    fun save(data: ProgressData)
    fun clear()
}

class SharedPrefsProgressStore(context: Context) : ProgressStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): ProgressData {
        val raw = try {
            prefs.getString(KEY_PROGRESS, null)
        } catch (_: Throwable) {
            null
        }
        return ProgressData.fromJsonSafe(raw)
    }

    override fun save(data: ProgressData) {
        try {
            prefs.edit().putString(KEY_PROGRESS, data.toJson()).apply()
        } catch (_: Throwable) {
            // Silently ignore write issues so UI never crashes
        }
    }

    override fun clear() {
        try {
            prefs.edit().remove(KEY_PROGRESS).apply()
        } catch (_: Throwable) {
            // Ignore
        }
    }

    companion object {
        const val PREFS_NAME = "last_light_progress"
        const val KEY_PROGRESS = "progress_json_v1"
    }
}
