package com.example.youtianyi.data

import android.content.Context
import com.example.youtianyi.domain.Anniv
import org.json.JSONArray
import org.json.JSONObject

class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("youtianyi", Context.MODE_PRIVATE)

    var span: Int
        get() = prefs.getInt("span", 5)
        set(value) { prefs.edit().putInt("span", value).apply() }

    var seeded: Boolean
        get() = prefs.getBoolean("seeded", false)
        set(value) { prefs.edit().putBoolean("seeded", value).apply() }

    var holidayJson: String
        get() = prefs.getString("holidayJson", "") ?: ""
        set(value) { prefs.edit().putString("holidayJson", value).apply() }

    var holidayUpdatedAt: String
        get() = prefs.getString("holidayUpdatedAt", "") ?: ""
        set(value) { prefs.edit().putString("holidayUpdatedAt", value).apply() }

    fun anniversaries(): Map<String, Anniv> {
        val raw = prefs.getString("anniversaries", "") ?: ""
        if (raw.isBlank()) return emptyMap()
        return try {
            val arr = JSONArray(raw)
            val result = linkedMapOf<String, Anniv>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val a = Anniv(
                    name = o.optString("name", "重要日子"),
                    month = o.optInt("month", 1),
                    day = o.optInt("day", 1),
                    year = o.optInt("year", 2026)
                )
                result[a.key] = a
            }
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun saveAnniversaries(map: Map<String, Anniv>) {
        val arr = JSONArray()
        map.values.forEach { a ->
            val o = JSONObject()
            o.put("name", a.name)
            o.put("month", a.month)
            o.put("day", a.day)
            o.put("year", a.year)
            arr.put(o)
        }
        prefs.edit().putString("anniversaries", arr.toString()).apply()
    }
}
