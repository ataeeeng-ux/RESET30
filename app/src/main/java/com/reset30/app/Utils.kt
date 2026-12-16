package com.reset30.app

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToInt

// ---------- Persian helpers ----------

fun fa(s: String): String {
    val sb = StringBuilder()
    for (c in s) {
        if (c in '0'..'9') sb.append('۰' + (c - '0')) else sb.append(c)
    }
    return sb.toString()
}

fun parseNum(s: String): Double? {
    val sb = StringBuilder()
    for (c in s.trim()) {
        if (c in '۰'..'۹') {
            sb.append('0' + (c - '۰'))
        } else if (c == '٫' || c == ',' || c == '،') {
            sb.append('.')
        } else {
            sb.append(c)
        }
    }
    return sb.toString().toDoubleOrNull()
}

fun money(d: Double): String {
    val sign = if (d > 0) "+" else ""
    return fa(sign + "%.2f".format(Locale.US, d)) + " دلار"
}

fun nowTime(): String {
    val t = LocalTime.now()
    return "%02d:%02d".format(Locale.US, t.hour, t.minute)
}

private val monthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
        jm = 1 + days / 31
        jd = 1 + days % 31
    } else {
        jm = 7 + (days - 186) / 30
        jd = 1 + (days - 186) % 30
    }
    return Triple(jy, jm, jd)
}

fun weekdayName(d: LocalDate): String {
    return when (d.dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یک‌شنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنج‌شنبه"
        DayOfWeek.FRIDAY -> "جمعه"
        else -> ""
    }
}

fun dateText(d: LocalDate): String {
    val j = gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
    return fa(weekdayName(d) + " " + j.third + " " + monthNames[j.second - 1] + " " + j.first)
}

fun shortDate(dateKey: String): String {
    val d = LocalDate.parse(dateKey)
    val j = gregorianToJalali(d.year, d.monthValue, d.dayOfMonth)
    return fa(j.first.toString() + "/" + j.second + "/" + j.third)
}

// ---------- Settings storage ----------

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("reset30", Context.MODE_PRIVATE)

    var startKey: String
        get() {
            val saved = sp.getString("start", null)
            if (saved != null) return saved
            val today = LocalDate.now().toString()
            sp.edit().putString("start", today).apply()
            return today
        }
        set(v) {
            sp.edit().putString("start", v).apply()
        }

    var goal: String
        get() = sp.getString("goal", "") ?: ""
        set(v) {
            sp.edit().putString("goal", v).apply()
        }
}

// ---------- Score logic ----------

data class DayStats(
    val tasksTotal: Int,
    val tasksDone: Int,
    val habitsTotal: Int,
    val habitsDone: Int,
    val moodLogged: Boolean,
    val score: Int
)

fun dayStats(
    date: LocalDate,
    tasks: List<TaskE>,
    habits: List<HabitE>,
    logs: List<HabitLogE>,
    moods: List<MoodE>
): DayStats {
    val k = date.toString()
    val dayTasks = tasks.filter { it.dateKey == k }
    val tDone = dayTasks.count { it.done }
    val hDone = habits.count { h -> logs.any { it.habitId == h.id && it.dateKey == k && it.done } }
    val ml = moods.any { it.dateKey == k }
    var weight = 0.0
    var sum = 0.0
    if (dayTasks.isNotEmpty()) {
        weight += 40.0
        sum += 40.0 * tDone / dayTasks.size
    }
    if (habits.isNotEmpty()) {
        weight += 40.0
        sum += 40.0 * hDone / habits.size
    }
    weight += 20.0
    if (ml) sum += 20.0
    val score = (sum / weight * 100.0).roundToInt()
    return DayStats(dayTasks.size, tDone, habits.size, hDone, ml, score)
}

fun streak(habitId: Long, logs: List<HabitLogE>, today: LocalDate): Int {
    val done = logs.filter { it.habitId == habitId && it.done }.map { it.dateKey }.toSet()
    var d = today
    if (!done.contains(d.toString())) d = d.minusDays(1)
    var n = 0
    while (done.contains(d.toString())) {
        n++
        d = d.minusDays(1)
    }
    return n
}
