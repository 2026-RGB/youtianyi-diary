package com.example.youtianyi.data

import com.example.youtianyi.domain.Anniv
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

object Backup {
    const val SCHEMA_VERSION = 1
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    data class ImportResult(
        val entries: List<Entry>,
        val annivs: Map<String, Anniv>,
        val span: Int?,
        val schemaVersion: Int,
        val exportedAt: String?,
        val newer: Boolean
    )

    fun exportJson(entries: List<Entry>, annivs: Map<String, Anniv>, span: Int): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAt", Instant.now().toString())

        val entryObj = JSONObject()
        entries.filter { it.hasAny() }.forEach { e ->
            val o = JSONObject()
            o.put("content", e.content)
            o.put("mood", e.mood)
            o.put("lucky", e.lucky)
            o.put("doing", e.doing)
            o.put("doingFeeling", e.doingFeeling)
            o.put("watching", e.watching)
            o.put("watchingFeeling", e.watchingFeeling)
            o.put("playing", e.playing)
            o.put("playingFeeling", e.playingFeeling)
            o.put("chatting", e.chatting)
            o.put("chattingFeeling", e.chattingFeeling)
            o.put("updatedAt", e.updatedAt)
            entryObj.put(e.date, o)
        }
        root.put("entries", entryObj)

        val annivArr = JSONArray()
        annivs.values.forEach { a ->
            val o = JSONObject()
            o.put("name", a.name)
            o.put("month", a.month)
            o.put("day", a.day)
            o.put("year", a.year)
            annivArr.put(o)
        }
        root.put("anniversaries", annivArr)

        val settings = JSONObject()
        settings.put("span", span)
        root.put("settings", settings)
        return root.toString(2)
    }

    fun parseJson(raw: String): ImportResult {
        val root = JSONObject(raw)
        val version = root.optInt("schemaVersion", 0)
        val exportedAt = root.optString("exportedAt", "").ifBlank { null }

        val entryObj = root.optJSONObject("entries") ?: root
        val entries = mutableListOf<Entry>()
        for (key in entryObj.keys()) {
            if (!dateRegex.matches(key)) continue
            if (key.substring(0, 4).toIntOrNull()?.let { it < 2026 } == true) continue
            val o = entryObj.optJSONObject(key) ?: continue
            entries.add(
                Entry(
                    date = key,
                    content = o.optString("content", ""),
                    mood = o.optString("mood", ""),
                    lucky = o.optString("lucky", ""),
                    doing = o.optString("doing", ""),
                    doingFeeling = o.optString("doingFeeling", ""),
                    watching = o.optString("watching", ""),
                    watchingFeeling = o.optString("watchingFeeling", ""),
                    playing = o.optString("playing", ""),
                    playingFeeling = o.optString("playingFeeling", ""),
                    chatting = o.optString("chatting", ""),
                    chattingFeeling = o.optString("chattingFeeling", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
            )
        }

        val annivs = linkedMapOf<String, Anniv>()
        val annivArr = root.optJSONArray("anniversaries")
        if (annivArr != null) {
            for (i in 0 until annivArr.length()) {
                val o = annivArr.optJSONObject(i) ?: continue
                val a = Anniv(
                    name = o.optString("name", "重要日子"),
                    month = o.optInt("month", 1),
                    day = o.optInt("day", 1),
                    year = o.optInt("year", 2026)
                )
                annivs[a.key] = a
            }
        }
        if (annivs.isEmpty() && root.has("anniversaries") && root.opt("anniversaries") is JSONObject) {
            val old = root.optJSONObject("anniversaries")
            if (old != null) {
                for (key in old.keys()) {
                    val o = old.optJSONObject(key) ?: continue
                    val a = Anniv(
                        name = o.optString("name", "重要日子"),
                        month = o.optInt("m", o.optInt("month", 1)),
                        day = o.optInt("d", o.optInt("day", 1)),
                        year = o.optInt("year", 2026)
                    )
                    annivs[a.key] = a
                }
            }
        }

        val span = root.optJSONObject("settings")?.optInt("span") ?: root.optInt("span")
        return ImportResult(entries, annivs, span, version, exportedAt, version > SCHEMA_VERSION)
    }

    fun exportMarkdown(entries: List<Entry>): String {
        val sb = StringBuilder("# 又一天\n\n")
        entries.filter { it.hasAny() }.sortedByDescending { it.date }.forEach { e ->
            sb.append("## ${e.date}\n\n")
            if (e.content.isNotBlank()) sb.append("${e.content}\n\n")
            val blocks = listOf(
                "今日小确幸" to e.lucky,
                "今天在做" to e.doing,
                "今天在看" to e.watching,
                "今天在玩" to e.playing,
                "今天在聊" to e.chatting
            )
            blocks.forEach { (title, value) ->
                if (value.isNotBlank()) sb.append("- **$title**：$value\n")
            }
            if (e.mood.isNotBlank()) sb.append("- **心情**：${e.mood}\n")
            sb.append("\n")
        }
        return sb.toString()
    }
}
