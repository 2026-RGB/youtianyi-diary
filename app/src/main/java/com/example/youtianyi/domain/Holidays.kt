package com.example.youtianyi.domain

import org.json.JSONObject
import java.time.LocalDate

object Holidays {
    data class HolidayYear(
        val off: List<Pair<String, String>>,
        val work: List<String>,
        val source: String = "国务院办公厅",
        val updatedAt: String = ""
    )

    private val builtIn = mapOf(
        2026 to HolidayYear(
            off = listOf(
                "2026-01-01" to "2026-01-03",
                "2026-02-15" to "2026-02-23",
                "2026-04-04" to "2026-04-06",
                "2026-05-01" to "2026-05-05",
                "2026-06-19" to "2026-06-21",
                "2026-09-25" to "2026-09-27",
                "2026-10-01" to "2026-10-07"
            ),
            work = listOf("2026-01-04", "2026-02-14", "2026-02-28", "2026-05-09", "2026-09-20", "2026-10-10")
        ),
        2027 to HolidayYear(
            off = listOf(
                "2027-01-01" to "2027-01-03",
                "2027-02-05" to "2027-02-13",
                "2027-04-03" to "2027-04-05",
                "2027-05-01" to "2027-05-05",
                "2027-06-09" to "2027-06-09",
                "2027-09-15" to "2027-09-15",
                "2027-10-01" to "2027-10-07"
            ),
            work = listOf("2027-01-31", "2027-02-14", "2027-05-08", "2027-09-26", "2027-10-09")
        )
    )

    @Volatile
    private var custom: Map<Int, HolidayYear> = emptyMap()

    fun install(json: String): Int {
        if (json.isBlank()) return 0
        return try {
            val root = JSONObject(json)
            val loaded = linkedMapOf<Int, HolidayYear>()
            for (yearKey in root.keys()) {
                val year = yearKey.toIntOrNull() ?: continue
                val o = root.optJSONObject(yearKey) ?: continue
                val off = mutableListOf<Pair<String, String>>()
                val offArr = o.optJSONArray("off")
                if (offArr != null) {
                    for (i in 0 until offArr.length()) {
                        val pair = offArr.optJSONArray(i) ?: continue
                        val a = pair.optString(0, "")
                        val b = pair.optString(1, a)
                        if (a.isNotBlank()) off.add(a to b)
                    }
                }
                val work = mutableListOf<String>()
                val workArr = o.optJSONArray("work")
                if (workArr != null) {
                    for (i in 0 until workArr.length()) {
                        val d = workArr.optString(i, "")
                        if (d.isNotBlank()) work.add(d)
                    }
                }
                loaded[year] = HolidayYear(
                    off = off,
                    work = work,
                    source = o.optString("source", "公开节假日数据"),
                    updatedAt = o.optString("updatedAt", "")
                )
            }
            custom = loaded
            loaded.size
        } catch (e: Exception) {
            0
        }
    }

    fun tableFor(year: Int): HolidayYear? = custom[year] ?: builtIn[year]

    fun hasTable(year: Int): Boolean = tableFor(year) != null

    fun dayType(date: String): String {
        val year = date.substring(0, 4).toIntOrNull() ?: return ""
        val table = tableFor(year)
        if (table != null && table.work.contains(date)) return "work"
        if (table != null) {
            for (range in table.off) {
                if (date >= range.first && date <= range.second) return "rest"
            }
        }
        return if (isWeekend(date)) "rest" else ""
    }

    private fun isWeekend(date: String): Boolean = try {
        LocalDate.parse(date).dayOfWeek.value >= 6
    } catch (e: Exception) {
        false
    }
}
