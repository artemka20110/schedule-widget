package com.jopkw.schedule

import java.util.Calendar

class Lesson(val num: Int, val name: String, val room: String?)

class Ui(
    val head: String,
    val main: String,
    val sub: String,
    val next: String,
    val nextAtMillis: Long
) {
    var tomorrow: String = ""
}

object Schedule {

    // 1 = перша зміна (08:00), 2 = друга зміна (14:15). Зміни тут.
    const val SHIFT = 1

    // Дзвінки 2026-2027 у хвилинах від півночі: (початок, кінець)
    private val B1 = arrayOf(
        480 to 525, 530 to 575, 585 to 630, 640 to 685,
        695 to 740, 750 to 795, 805 to 850
    )
    private val B2 = arrayOf(
        855 to 900, 905 to 950, 960 to 1005,
        1015 to 1060, 1065 to 1110, 1115 to 1160
    )

    private fun l(name: String, room: String? = null) = Pair(name, room)

    // Порядок = номер уроку (1..7). null = уроку немає.
    private val WEEK: Map<Int, List<Pair<String, String?>?>> = mapOf(
        Calendar.MONDAY to listOf<Pair<String, String?>?>(
            l("Алгебра", "305"),
            l("Інформатика", "200/216"),
            l("Зарубіжна література", "221"),
            l("Фізика", "212"),
            l("Правознавство", "214"),
            l("Фізична культура"),
            l("Українська мова", "209")
        ),
        Calendar.TUESDAY to listOf<Pair<String, String?>?>(
            l("Географія", "306"),
            l("Англійська мова", "305/306"),
            l("Польська мова", "220"),
            l("Алгебра", "305"),
            l("Історія України", "Укриття 10"),
            l("Українська мова", "221"),
            l("Всесвітня історія", "306")
        ),
        Calendar.WEDNESDAY to listOf<Pair<String, String?>?>(
            l("Геометрія", "305"),
            l("Інформатика", "200/216"),
            l("Мистецтво", "Укриття 8"),
            l("Хімія", "302"),
            l("Англійська мова", "Укриття 8/9"),
            l("Громадянська освіта", "214"),
            null
        ),
        Calendar.THURSDAY to listOf<Pair<String, String?>?>(
            l("Фізична культура"),
            l("Алгебра", "305"),
            l("Українська література", "119"),
            l("Технологія"),
            l("Англійська мова", "211 / Артпростір"),
            l("Біологія", "304"),
            l("Фізика", "212")
        ),
        Calendar.FRIDAY to listOf<Pair<String, String?>?>(
            l("Біологія", "Укриття 8"),
            l("Фізика", "212"),
            l("Хімія", "302"),
            l("Фізична культура"),
            l("Польська мова", "220"),
            l("Українська мова", "221"),
            l("ЗБД", "Укриття 4")
        )
    )

    // Індекс = Calendar.DAY_OF_WEEK (1 = неділя)
    private val DAY_ACC = arrayOf(
        "", "у неділю", "у понеділок", "у вівторок",
        "у середу", "у четвер", "у п'ятницю", "у суботу"
    )

    private fun bells() = if (SHIFT == 1) B1 else B2

    private fun lessonsFor(dow: Int): List<Lesson> {
        val b = bells()
        val day = WEEK[dow] ?: return emptyList()
        return day.mapIndexedNotNull { i, p ->
            if (p == null || i >= b.size) null else Lesson(i + 1, p.first, p.second)
        }
    }

    private fun t(m: Int) = String.format("%02d:%02d", m / 60, m % 60)

    private fun desc(x: Lesson): String {
        val r = x.room ?: return x.name
        val room = if (r.first().isDigit()) "каб. $r" else r
        return "${x.name} — $room"
    }

    fun compute(now: Calendar): Ui {
        val ui = computeMain(now)
        ui.tomorrow = nextDayText(now)
        return ui
    }

    private val DAY_SHORT = arrayOf("", "Нд", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")

    // Список предметів наступного навчального дня (без часу і кабінетів)
    private fun nextDayText(now: Calendar): String {
        val dow = now.get(Calendar.DAY_OF_WEEK)
        for (d in 1..7) {
            val dd = (dow - 1 + d) % 7 + 1
            val ls = lessonsFor(dd)
            if (ls.isNotEmpty()) {
                val label = if (d == 1) "Завтра" else DAY_SHORT[dd]
                return label + ":\n" + ls.joinToString("\n") { "${it.num}. ${it.name}" }
            }
        }
        return ""
    }

    private fun computeMain(now: Calendar): Ui {
        val b = bells()
        val dow = now.get(Calendar.DAY_OF_WEEK)
        val min = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val today = lessonsFor(dow)

        fun at(m: Int): Long {
            val c = now.clone() as Calendar
            c.set(Calendar.HOUR_OF_DAY, m / 60)
            c.set(Calendar.MINUTE, m % 60)
            c.set(Calendar.SECOND, 2)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }

        if (today.isNotEmpty()) {
            val first = today.first()
            val firstStart = b[first.num - 1].first

            // Йде урок
            for ((idx, x) in today.withIndex()) {
                val (s, e) = b[x.num - 1]
                if (min in s until e) {
                    val nxt = today.getOrNull(idx + 1)
                    val nextTxt = if (nxt == null) {
                        "Це останній урок на сьогодні"
                    } else {
                        val ns = b[nxt.num - 1].first
                        "Далі о ${t(ns)}: ${nxt.num} урок — ${desc(nxt)}"
                    }
                    return Ui(
                        "${x.num} УРОК · ЗАРАЗ",
                        desc(x),
                        "${t(s)} – ${t(e)} · закінчується через ${e - min} хв",
                        nextTxt,
                        at(e)
                    )
                }
            }

            // Ще не почались
            if (min < firstStart) {
                val e = b[first.num - 1].second
                return Ui(
                    "УРОКИ ЩЕ НЕ ПОЧАЛИСЬ",
                    "${first.num} урок о ${t(firstStart)}",
                    desc(first),
                    "Закінчується о ${t(e)}",
                    at(firstStart)
                )
            }

            // Перерва
            val nxt = today.firstOrNull { b[it.num - 1].first > min }
            if (nxt != null) {
                val (ns, ne) = b[nxt.num - 1]
                return Ui(
                    "ПЕРЕРВА",
                    "Іди на ${nxt.num} урок: ${desc(nxt)}",
                    "Початок о ${t(ns)} · через ${ns - min} хв",
                    "Закінчується о ${t(ne)}",
                    at(ns)
                )
            }
        }

        // Уроки закінчились або вихідний: шукаємо наступний навчальний день
        for (d in 1..7) {
            val dd = (dow - 1 + d) % 7 + 1
            val ls = lessonsFor(dd)
            if (ls.isNotEmpty()) {
                val f = ls.first()
                val (s, e) = b[f.num - 1]
                val label = if (d == 1) "завтра" else DAY_ACC[dd]
                val head = if (today.isEmpty()) "СЬОГОДНІ ВИХІДНИЙ" else "УРОКИ ЗАКІНЧИЛИСЬ"
                val c = now.clone() as Calendar
                c.add(Calendar.DAY_OF_YEAR, 1)
                c.set(Calendar.HOUR_OF_DAY, 6)
                c.set(Calendar.MINUTE, 0)
                c.set(Calendar.SECOND, 2)
                c.set(Calendar.MILLISECOND, 0)
                return Ui(
                    head,
                    "Перший урок $label о ${t(s)}",
                    "${f.num} урок — ${desc(f)}",
                    "Закінчується о ${t(e)}",
                    c.timeInMillis
                )
            }
        }
        return Ui("РОЗКЛАД", "Уроків не знайдено", "", "", now.timeInMillis + 3600_000L)
    }
}
