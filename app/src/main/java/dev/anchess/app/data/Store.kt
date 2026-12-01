package dev.anchess.app.data

import android.content.Context

/** Everything the app remembers, kept in one small preferences file. Nothing leaves the device. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("anchess", Context.MODE_PRIVATE)

    fun loadSettings(): Settings = Json.settings(prefs.getString("settings", null))
    fun saveSettings(s: Settings) = prefs.edit().putString("settings", Json.settings(s)).apply()

    fun loadStats(): Stats = Json.stats(prefs.getString("stats", null))
    fun saveStats(s: Stats) = prefs.edit().putString("stats", Json.stats(s)).apply()

    fun loadHistory(): List<GameRecord> = Json.history(prefs.getString("history", null))
    fun saveHistory(list: List<GameRecord>) = prefs.edit().putString("history", Json.history(list.take(MAX_HISTORY))).apply()

    fun loadSaved(): SavedGame? = Json.saved(prefs.getString("saved", null))
    fun saveSaved(g: SavedGame?) {
        val e = prefs.edit()
        val text = Json.saved(g)
        if (text == null) e.remove("saved") else e.putString("saved", text)
        e.apply()
    }

    fun clearAll() = prefs.edit().clear().apply()

    companion object {
        const val MAX_HISTORY = 150
    }
}
