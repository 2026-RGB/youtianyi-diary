package com.example.youtianyi.domain

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

object Dates {
    const val START_YEAR = 2026

    fun today(): String = LocalDate.now().toString()

    fun pad(n: Int): String = if (n < 10) "0$n" else "$n"

    fun make(year: Int, month: Int, day: Int): String = "$year-${pad(month)}-${pad(day)}"

    fun year(date: String): Int = date.substring(0, 4).toInt()

    fun month(date: String): Int = date.substring(5, 7).toInt()

    fun day(date: String): Int = date.substring(8, 10).toInt()

    fun shift(date: String, days: Long): String = LocalDate.parse(date).plusDays(days).toString()

    fun daysIn(year: Int, month: Int): Int = LocalDate.of(year, month, 1).lengthOfMonth()

    fun validDate(year: Int, month: Int, day: Int): Boolean =
        month in 1..12 && day in 1..daysIn(year, month)

    fun rowDate(year: Int, month: Int, day: Int): String =
        make(year, month, minOf(day, daysIn(year, month)))

    fun yearsFor(date: String, span: Int): List<Int> {
        val y = year(date)
        val end = maxOf(y, minOf(LocalDate.now().year, y + span - 1))
        val start = maxOf(START_YEAR, end - span + 1)
        return (start..end).toList()
    }

    fun weekName(date: String): String {
        val d = LocalDate.parse(date)
        return "星期" + d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.CHINESE)
    }

    fun label(date: String): String = "${month(date)}月${day(date)}日 · ${weekName(date)}"
}
