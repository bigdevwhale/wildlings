package app.wildling.domain

import app.wildling.data.Habit
import app.wildling.data.Mark
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * How often a good habit is meant to be done (#14): so many days a week as it falls, on set days of the week,
 * once in so many days, or so many times a month. A counted-by-the-week habit keeps its own weekly amount.
 */
enum class Mode { WEEK, DAYS, EVERY, MONTH }

object Plan {
    /** Trust kept after a set day missed, and after an interval run over. */
    const val DAY_KEEP = .96
    const val EVERY_KEEP = .92

    fun mode(h: Habit): Mode = when {
        h.bad || (h.counts && h.weekly) -> Mode.WEEK
        h.days != 0 -> Mode.DAYS
        h.every > 0 -> Mode.EVERY
        h.perMonth > 0 -> Mode.MONTH
        else -> Mode.WEEK
    }

    /**
     * Whether a good habit still waits for today, so its reminder may knock (#17): not done, not on holiday,
     * a set day if it has set days, due if it runs by intervals, and its week's or month's plan not met yet.
     */
    fun waits(h: Habit, marks: List<Mark>, today: Long): Boolean {
        if (h.bad || h.archived || today < h.since) return false
        if (today in Engine.dones(h, marks) || today in Engine.rests(h, marks)) return false
        if (h.counts) {
            if (h.weekly) return Engine.amount(h, marks, weekStart(today), weekStart(today) + 6) < h.goal
            if (Engine.amount(h, marks, today) >= h.goal) return false
        }
        return when (mode(h)) {
            Mode.DAYS -> setDay(h, today)
            Mode.EVERY -> nextDue(h, marks, today) <= today
            else -> period(h, marks, today).let { (a, b) -> a < b }
        }
    }

    /** Monday is bit 0. */
    fun wd(day: Long) = LocalDate.ofEpochDay(day).dayOfWeek.value - 1
    fun setDay(h: Habit, day: Long) = (h.days shr wd(day)) and 1 == 1
    fun dayCount(h: Habit) = Integer.bitCount(h.days and 0x7F).coerceAtLeast(1)

    private val PREP_RU = listOf("январе", "феврале", "марте", "апреле", "мае", "июне", "июле", "августе", "сентябре", "октябре", "ноябре", "декабре")
    /** «в ноябре» / «in November». */
    fun inMonth(day: Long): String = LocalDate.ofEpochDay(day).monthValue.let { m -> tr("в ${PREP_RU[m - 1]}", "in ${monthName(m)}") }

    /** The plan in words: «3 раза в неделю», «пн, ср, пт», «раз в 3 дня», «8 раз в месяц». */
    fun label(h: Habit): String = when (mode(h)) {
        Mode.WEEK -> when (h.perWeek) { 7 -> tr("каждый день", "every day"); 1 -> tr("раз в неделю", "once a week")
            else -> tr("${h.perWeek} ${plural(h.perWeek.toLong(), "раз", "раза", "раз")} в неделю", "${h.perWeek} times a week") }
        Mode.DAYS -> (0..6).filter { (h.days shr it) and 1 == 1 }.joinToString(", ") { dayShort(it) }
        Mode.EVERY -> if (h.every == 1) tr("каждый день", "every day") else tr("раз в ${h.every} ${plural(h.every.toLong(), "день", "дня", "дней")}", "once every ${h.every} days")
        Mode.MONTH -> tr("${h.perMonth} ${plural(h.perMonth.toLong(), "раз", "раза", "раз")} в месяц", "${h.perMonth} times a month")
    }

    /** Doings planned for a week, on average: for the statistics. */
    fun perWeek(h: Habit): Double = when (mode(h)) {
        Mode.WEEK -> h.perWeek.coerceIn(1, 7).toDouble()
        Mode.DAYS -> dayCount(h).toDouble()
        Mode.EVERY -> 7.0 / h.every.coerceAtLeast(1)
        Mode.MONTH -> h.perMonth * 12 / 52.0
    }

    private fun monthStart(day: Long) = LocalDate.ofEpochDay(day).withDayOfMonth(1).toEpochDay()
    private fun monthEnd(day: Long) = LocalDate.ofEpochDay(day).let { it.withDayOfMonth(it.lengthOfMonth()) }.toEpochDay()

    /** The last day an interval habit was done by [day] (or the day before it began). */
    private fun lastDone(h: Habit, done: Set<Long>, rest: Set<Long>, day: Long): Long {
        var last = h.since - 1
        for (d in h.since..day) if (d in done || d in rest) last = d
        return last
    }

    /** An interval habit: the day it is next due. */
    fun nextDue(h: Habit, marks: List<Mark>, today: Long): Long {
        val done = Engine.dones(h, marks); val rest = Engine.rests(h, marks)
        val n = h.every.coerceAtLeast(1)
        // a run-over interval starts again the day it ran over, as the trust counts it
        var last = h.since - 1
        for (d in h.since until today) { if (d in done || d in rest) last = d else if (d - last >= n) last = d }
        if (today in done) last = today
        return last + n
    }

    /** Done this period, and the plan for it: this week's days, this week's set days, this month's times. */
    fun period(h: Habit, marks: List<Mark>, today: Long): Pair<Int, Int> {
        val done = Engine.dones(h, marks)
        return when (mode(h)) {
            Mode.WEEK -> Engine.thisWeek(h, marks, today) to h.perWeek
            Mode.DAYS -> weekStart(today).let { w -> (w..w + 6).count { it in done && setDay(h, it) } to dayCount(h) }
            Mode.EVERY -> (if (today in done) 1 else 0) to 1
            Mode.MONTH -> (monthStart(today)..today).count { it in done } to h.perMonth
        }
    }

    /** The short label by the tick: «3/5», or for an interval «сегодня» / «через 2 дн.». */
    fun short(h: Habit, marks: List<Mark>, today: Long): String = when (mode(h)) {
        Mode.EVERY -> {
            val left = nextDue(h, marks, today) - today
            when { today in Engine.dones(h, marks) -> "✓"; left <= 0 -> tr("сегодня", "today"); else -> tr("через $left", "in $left") }
        }
        else -> period(h, marks, today).let { (a, b) -> "$a/$b" + if (a > b) "★" else "" }
    }

    /** The line under the habit's name, about its plan. */
    fun line(h: Habit, marks: List<Mark>, today: Long): String {
        val (a, b) = period(h, marks, today)
        val over = if (a > b) tr(" · сверх плана +${a - b}", " · +${a - b} over plan") else ""
        return when (mode(h)) {
            Mode.WEEK -> tr("$a из $b на неделе", "$a of $b this week") + over
            Mode.DAYS -> tr("${label(h)} · $a из $b на неделе", "${label(h)} · $a of $b this week")
            Mode.EVERY -> {
                val left = nextDue(h, marks, today) - today
                label(h).cap() + " · " + when {
                    today in Engine.dones(h, marks) -> tr("сегодня сделано", "done today")
                    left <= 0 -> tr("сегодня пора", "due today")
                    else -> tr("следующий раз через ${count(left.toInt(), "день", "дня", "дней", "day", "days")}", "next in ${count(left.toInt(), "день", "дня", "дней", "day", "days")}")
                }
            }
            Mode.MONTH -> tr("$a из $b ${inMonth(today)}", "$a of $b ${inMonth(today)}") + over
        }
    }

    /** How full the bar under the habit is. */
    fun bar(h: Habit, marks: List<Mark>, today: Long): Float = when (mode(h)) {
        Mode.EVERY -> {
            val n = h.every.coerceAtLeast(1)
            val left = nextDue(h, marks, today) - today
            (left.toFloat() / n).coerceIn(0f, 1f)
        }
        else -> period(h, marks, today).let { (a, b) -> a / b.coerceAtLeast(1).toFloat() }
    }

    /** Kept in a row, counting back: weeks, set days, intervals or months; and how to say the unit. */
    fun run(h: Habit, marks: List<Mark>, today: Long): Pair<Int, String> {
        val done = Engine.dones(h, marks); val rest = Engine.rests(h, marks)
        return when (mode(h)) {
            Mode.WEEK -> Engine.weeksInRow(h, marks, today).let { it to count(it, "нед.", "нед.", "нед.", "wk", "wks") }
            Mode.DAYS -> {
                var n = 0; var d = today
                if (setDay(h, d) && d in done) n++
                d--
                while (d >= h.since) { if (setDay(h, d) && d !in rest) { if (d in done) n++ else break }; d-- }
                n to count(n, "день", "дня", "дней", "day", "days")
            }
            Mode.EVERY -> {
                val days = done.filter { it <= today }.sortedDescending()
                // an interval already run over breaks the run
                if (days.isEmpty() || nextDue(h, marks, today) < today) return 0 to count(0, "раз", "раза", "раз", "time", "times")
                var n = 0; var prev: Long? = null
                for (d in days) { if (prev == null || prev - d <= h.every || (d + 1 until prev).any { it in rest }) n++ else break; prev = d }
                n to count(n, "раз", "раза", "раз", "time", "times")
            }
            Mode.MONTH -> {
                var n = 0; var m = monthStart(today)
                if ((m..today).count { it in done } >= h.perMonth) n++
                m = monthStart(m - 1)
                while (monthEnd(m) >= h.since) { if ((m..monthEnd(m)).count { it in done } >= h.perMonth) n++ else break; m = monthStart(m - 1) }
                n to count(n, "мес.", "мес.", "мес.", "mo", "mos")
            }
        }
    }

    /**
     * The trust of a ticked habit on a plan other than days a week. A set day done brings its share of the week, a
     * doing on an off day half a point; a set day missed, an interval run over or a month under half its plan costs
     * a little. Days off on holiday neither bring nor cost.
     */
    fun trust(h: Habit, marks: List<Mark>, held: Map<Long, Int>, today: Long, onDay: (Long, Double) -> Unit): Double {
        val done = Engine.dones(h, marks); val rest = Engine.rests(h, marks)
        var p = 0.0
        when (mode(h)) {
            Mode.DAYS -> {
                val step = 7.0 / dayCount(h)
                for (d in h.since..today) {
                    if (d in done) p += if (setDay(h, d)) step else .5
                    else if (setDay(h, d) && d < today && d !in rest) p *= DAY_KEEP
                    p += .5 * min(2, held[d] ?: 0)
                    onDay(d, p)
                }
            }
            Mode.EVERY -> {
                val n = h.every.coerceAtLeast(1)
                var last = h.since - 1
                for (d in h.since..today) {
                    when {
                        d in done -> { p += min(n.toLong(), d - last).toDouble(); last = d }
                        d in rest -> last = d
                        d - last >= n && d < today -> { p *= EVERY_KEEP; last = d }
                    }
                    p += .5 * min(2, held[d] ?: 0)
                    onDay(d, p)
                }
            }
            Mode.MONTH -> {
                val per = h.perMonth.coerceAtLeast(1)
                var inMonth = 0
                val first = monthStart(h.since)
                for (d in h.since..today) {
                    if (monthStart(d) == d) inMonth = 0
                    val len = LocalDate.ofEpochDay(d).lengthOfMonth()
                    if (d in done) { inMonth++; p += if (inMonth <= per) len.toDouble() / per else .5 }
                    p += .5 * min(2, held[d] ?: 0)
                    val m = monthStart(d)
                    if (monthEnd(d) == d && m != first && d < today && inMonth < ceil(per / 2.0) && (m..d).count { it in rest } < len / 2) p *= Engine.WEEK_KEEP
                    onDay(d, p)
                }
            }
            Mode.WEEK -> Unit
        }
        return max(0.0, p)
    }

    // ---------- slips allowed by the month (#13) ----------

    /** The slips of a bad habit within its allowance: the first [Habit.allowed] of each month. */
    fun free(h: Habit, marks: List<Mark>): Set<Long> {
        if (h.allowed <= 0) return emptySet()
        return Engine.slips(h, marks).groupBy { monthStart(it) }.values.flatMap { it.sorted().take(h.allowed) }.toSet()
    }

    /** Slips allowed still left this month. */
    fun freeLeft(h: Habit, marks: List<Mark>, today: Long): Int {
        if (h.allowed <= 0) return 0
        val m = monthStart(today)
        return max(0, h.allowed - Engine.slips(h, marks).count { it in m..monthEnd(today) })
    }

    /** «можно ещё 1 в ноябре» / «allowance used up in November», or null when the habit allows none. */
    fun freeLine(h: Habit, marks: List<Mark>, today: Long): String? {
        if (h.allowed <= 0) return null
        val left = freeLeft(h, marks, today)
        return if (left > 0) tr("можно ещё $left ${inMonth(today)}", "$left more allowed ${inMonth(today)}") else tr("${inMonth(today).cap()} шансы кончились", "no more allowed ${inMonth(today)}")
    }
}
