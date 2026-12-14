package io.github.covershift.audioem

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object ReportStore {
    private const val LIMIT = 28
    private fun prefs(c: Context) = c.getSharedPreferences("diagnostics", Context.MODE_PRIVATE)
    @Synchronized fun reset(c: Context) { prefs(c).edit().remove("events").commit() }
    @Synchronized fun append(c: Context, state: String, sessions: Int, title: Boolean, artist: Boolean, trackChanged: Boolean = false, owner: String = "UNKNOWN", signal: String = "NONE", mode: String = "UNKNOWN", installed: Boolean = false, listening: Boolean = false, zlinkSessions: Int = 0) {
        val p = prefs(c)
        val old = JSONArray(p.getString("events", "[]"))
        val e = JSONObject().put("state",state).put("sessions",sessions.coerceIn(0,50))
            .put("title",title).put("artist",artist).put("trackChanged",trackChanged)
            .put("owner",owner).put("signal",signal).put("mode",mode)
            .put("installed",installed).put("listening",listening).put("zlinkSessions",zlinkSessions.coerceIn(0,50))
        if (!trackChanged && old.length() > 0) {
            val previous = old.getJSONObject(old.length()-1)
            if (signal == "NONE" && previous.toString() == e.toString()) return
        }
        val next = JSONArray()
        for (i in maxOf(0, old.length()-LIMIT+1) until old.length()) next.put(old.getJSONObject(i))
        next.put(e)
        p.edit().putString("events", next.toString()).commit()
    }
    @Synchronized fun snapshot(c: Context): JSONObject = JSONObject()
        .put("id", UUID.randomUUID().toString())
        .put("sdk", Build.VERSION.SDK_INT.coerceIn(1,100))
        .put("events", JSONArray(prefs(c).getString("events","[]")))
    fun count(c: Context): Int = JSONArray(prefs(c).getString("events","[]")).length()
}
