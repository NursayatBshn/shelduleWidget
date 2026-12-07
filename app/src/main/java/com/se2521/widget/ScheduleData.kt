package com.se2521.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class Lesson(
    val startHour: Int,
    val startMin: Int,
    val endHour: Int,
    val endMin: Int,
    val title: String,
    val room: String,
    val isOnline: Boolean = false
) {
    val startTime: LocalTime get() = LocalTime.of(startHour, startMin)
    val endTime: LocalTime get() = LocalTime.of(endHour, endMin)
    val timeRange: String get() = String.format("%02d:%02d – %02d:%02d", startHour, startMin, endHour, endMin)
    val startShort: String get() = String.format("%02d:%02d", startHour, startMin)
    val endShort: String get() = String.format("%02d:%02d", endHour, endMin)
}

data class WidgetState(
    val statusText: String,
    val mainLesson: Lesson,
    val progress: Int,
    val nextHeader: String,
    val upcoming: List<Lesson>
)

object ScheduleData {
    val defaultSchedule: Map<DayOfWeek, List<Lesson>> = mapOf(
        DayOfWeek.MONDAY to listOf(
            Lesson(8, 0, 8, 50, "Вычислительная математика", "Онлайн", true),
            Lesson(9, 0, 9, 50, "Вычислительная математика", "Онлайн", true),
            Lesson(14, 0, 14, 50, "Расширенные базы данных (NoSQL)", "Онлайн", true),
            Lesson(15, 0, 15, 50, "Расширенные базы данных (NoSQL)", "Онлайн", true)
        ),
        DayOfWeek.TUESDAY to listOf(
            Lesson(14, 0, 14, 50, "Продвинутое программирование 1", "C1.2.252K"),
            Lesson(15, 0, 15, 50, "Продвинутое программирование 1", "C1.2.252K"),
            Lesson(16, 0, 16, 50, "Казахский (русский) язык 2 (C1)", "C1.2.232P"),
            Lesson(17, 0, 17, 50, "Казахский (русский) язык 2 (C1)", "C1.2.232P")
        ),
        DayOfWeek.WEDNESDAY to listOf(
            Lesson(12, 0, 12, 50, "Вычислительная математика", "IEC-301"),
            Lesson(14, 0, 14, 50, "Продвинутое программирование 1", "C1.1.334L"),
            Lesson(15, 0, 15, 50, "Продвинутое программирование 1", "C1.1.334L"),
            Lesson(16, 0, 16, 50, "WEB технологии 2 (Бакенд)", "C1.1.348K"),
            Lesson(17, 0, 17, 50, "WEB технологии 2 (Бакенд)", "C1.1.348K")
        ),
        DayOfWeek.THURSDAY to listOf(
            Lesson(12, 0, 12, 50, "Продвинутое программирование 1", "C1.1.355P"),
            Lesson(13, 5, 13, 55, "Компьютерная структура и архитектура", "C1.1.260L"),
            Lesson(14, 0, 14, 50, "Компьютерная структура и архитектура", "C1.1.260L"),
            Lesson(15, 0, 15, 50, "Компьютерная структура и архитектура", "C1.1.260L"),
            Lesson(16, 0, 16, 50, "WEB технологии 2 (Бакенд)", "C1.3.366L"),
            Lesson(17, 0, 17, 50, "WEB технологии 2 (Бакенд)", "C1.3.366L"),
            Lesson(18, 0, 18, 50, "Компьютерная структура и архитектура", "Онлайн", true),
            Lesson(19, 0, 19, 50, "Компьютерная структура и архитектура", "Онлайн", true)
        ),
        DayOfWeek.FRIDAY to listOf(
            Lesson(13, 5, 13, 55, "WEB технологии 2 (Бакенд)", "C1.3.236"),
            Lesson(14, 0, 14, 50, "Вычислительная математика", "C1.2.250L"),
            Lesson(15, 0, 15, 50, "Вычислительная математика", "C1.2.250L"),
            Lesson(16, 0, 16, 50, "Расширенные базы данных (NoSQL)", "C1.2.242K")
        ),
        DayOfWeek.SATURDAY to listOf(
            Lesson(11, 0, 11, 50, "Казахский (русский) язык 2 (C1)", "Онлайн", true),
            Lesson(12, 0, 12, 50, "Казахский (русский) язык 2 (C1)", "Онлайн", true),
            Lesson(13, 5, 13, 55, "Казахский (русский) язык 2 (C1)", "Онлайн", true),
            Lesson(15, 0, 15, 50, "Расширенные базы данных (NoSQL)", "C1.2.242K"),
            Lesson(16, 0, 16, 50, "Расширенные базы данных (NoSQL)", "C1.2.242K")
        )
    )

    fun loadSchedule(context: Context): Map<DayOfWeek, List<Lesson>> {
        val raw = WidgetPrefs.getScheduleJson(context) ?: return defaultSchedule
        return try {
            parseJson(raw)
        } catch (_: Exception) {
            defaultSchedule
        }
    }

    fun parseJson(raw: String): Map<DayOfWeek, List<Lesson>> {
        val root = JSONObject(raw)
        val result = mutableMapOf<DayOfWeek, List<Lesson>>()
        for (day in DayOfWeek.values()) {
            val arr = root.optJSONArray(day.name) ?: continue
            val list = mutableListOf<Lesson>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val (sh, sm) = parseTime(obj.getString("start"))
                val (eh, em) = parseTime(obj.getString("end"))
                list.add(
                    Lesson(
                        startHour = sh,
                        startMin = sm,
                        endHour = eh,
                        endMin = em,
                        title = obj.getString("title"),
                        room = obj.optString("room", "Онлайн"),
                        isOnline = obj.optBoolean("online", false)
                    )
                )
            }
            result[day] = list.sortedBy { it.startTime }
        }
        return result
    }

    fun toJson(map: Map<DayOfWeek, List<Lesson>>): String {
        val root = JSONObject()
        for (day in DayOfWeek.values()) {
            val lessons = map[day] ?: continue
            val arr = JSONArray()
            for (l in lessons.sortedBy { it.startTime }) {
                arr.put(JSONObject().apply {
                    put("start", l.startShort)
                    put("end", l.endShort)
                    put("title", l.title)
                    put("room", l.room)
                    put("online", l.isOnline)
                })
            }
            root.put(day.name, arr)
        }
        return root.toString(2)
    }

    private fun parseTime(str: String): Pair<Int, Int> {
        val parts = str.trim().split(":")
        return parts[0].toInt() to parts[1].toInt()
    }

    fun shortDayName(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "ПН"
        DayOfWeek.TUESDAY -> "ВТ"
        DayOfWeek.WEDNESDAY -> "СР"
        DayOfWeek.THURSDAY -> "ЧТ"
        DayOfWeek.FRIDAY -> "ПТ"
        DayOfWeek.SATURDAY -> "СБ"
        DayOfWeek.SUNDAY -> "ВС"
    }

    fun getState(context: Context, now: LocalDateTime = LocalDateTime.now()): WidgetState {
        val schedule = loadSchedule(context)
        val today = now.dayOfWeek
        val time = now.toLocalTime()
        val todayLessons = schedule[today].orEmpty()

        val currentIdx = todayLessons.indexOfFirst { !time.isBefore(it.startTime) && time.isBefore(it.endTime) }
        if (currentIdx != -1) {
            val current = todayLessons[currentIdx]
            val totalMins = ChronoUnit.MINUTES.between(current.startTime, current.endTime).coerceAtLeast(1)
            val elapsed = ChronoUnit.MINUTES.between(current.startTime, time).coerceIn(0, totalMins)
            val left = (totalMins - elapsed).coerceAtLeast(1)
            val progress = ((elapsed * 100) / totalMins).toInt().coerceIn(5, 100)
            return WidgetState(
                statusText = "Идёт пара · ещё ${left}м",
                mainLesson = current,
                progress = progress,
                nextHeader = "ДАЛЬШЕ · ${shortDayName(today)}",
                upcoming = todayLessons.drop(currentIdx + 1).take(3)
            )
        }

        val nextIdx = todayLessons.indexOfFirst { time.isBefore(it.startTime) }
        if (nextIdx != -1) {
            val next = todayLessons[nextIdx]
            val minsUntil = ChronoUnit.MINUTES.between(time, next.startTime)
            val waitText = if (minsUntil >= 60) {
                "Через ${minsUntil / 60}ч ${minsUntil % 60}м"
            } else {
                "Через ${minsUntil} мин"
            }
            return WidgetState(
                statusText = waitText,
                mainLesson = next,
                progress = 12,
                nextHeader = "ДАЛЬШЕ · ${shortDayName(today)}",
                upcoming = todayLessons.drop(nextIdx + 1).take(3)
            )
        }

        var checkDay = today.plus(1)
        var daysAhead = 1
        while (schedule[checkDay].isNullOrEmpty() && daysAhead <= 7) {
            checkDay = checkDay.plus(1)
            daysAhead++
        }
        val nextDayLessons = schedule[checkDay].orEmpty()
        if (nextDayLessons.isEmpty()) {
            val empty = Lesson(0, 0, 0, 0, "Нет пар", "—", false)
            return WidgetState("Расписание пусто", empty, 0, "ДАЛЬШЕ", emptyList())
        }
        val prefix = if (daysAhead == 1) "Завтра" else shortDayName(checkDay)
        return WidgetState(
            statusText = "$prefix · первая пара",
            mainLesson = nextDayLessons.first(),
            progress = 0,
            nextHeader = "ДАЛЬШЕ · ${shortDayName(checkDay)}",
            upcoming = nextDayLessons.drop(1).take(3)
        )
    }
}
