package app.wildling.domain

import app.wildling.data.Habit
import app.wildling.data.Mark

/**
 * A bad habit kept within a limit rather than given up: no more than so much a day and/or a week, a week being Monday
 * to Sunday. Each time is put in; within the limit the beast stays calm, and only a day that goes past it is a slip,
 * so the run, the trust and the slips allowed a month work on as for any bad habit.
 */
object Cap {
    /** Within the limit; just at it (the last one allowed); past it. */
    enum class Light { CALM, LAST, OVER }

    /** The days of the week from [w] past the limit: more than a day's, or what took the week past its own. */
    fun overDays(h: Habit, marks: List<Mark>, w: Long): Set<Long> {
        if (!h.capped) return emptySet()
        val out = HashSet<Long>(); var sum = 0
        for (d in w..w + 6) {
            val a = Engine.amount(h, marks, d)
            if (a <= 0) continue
            sum += a
            if ((h.capDay > 0 && a > h.capDay) || (h.capWeek > 0 && sum > h.capWeek)) out += d
        }
        return out
    }

    /** The week so far, up to and with [day]. */
    fun weekSoFar(h: Habit, marks: List<Mark>, day: Long) = Engine.amount(h, marks, weekStart(day), day)

    /** How [day] stands. A day with nothing in it is calm. */
    fun light(h: Habit, marks: List<Mark>, day: Long): Light {
        val a = Engine.amount(h, marks, day)
        return when {
            a <= 0 -> Light.CALM
            day in overDays(h, marks, weekStart(day)) -> Light.OVER
            (h.capDay > 0 && a == h.capDay) || (h.capWeek > 0 && weekSoFar(h, marks, day) == h.capWeek) -> Light.LAST
            else -> Light.CALM
        }
    }

    /** The marks as they would be with [total] on [day]: to say beforehand what one more would mean. */
    fun withTotal(h: Habit, marks: List<Mark>, day: Long, total: Int): List<Mark> =
        marks.filterNot { it.habitId == h.id && it.day == day && it.kind == Mark.LOG } + Mark(habitId = h.id, day = day, kind = Mark.LOG, amount = total)

    /** How many more are allowed on [day] before it goes past the limit (never below nought). */
    fun left(h: Habit, marks: List<Mark>, day: Long): Int {
        val a = Engine.amount(h, marks, day)
        return listOfNotNull(if (h.capDay > 0) h.capDay - a else null, if (h.capWeek > 0) h.capWeek - weekSoFar(h, marks, day) else null)
            .minOrNull()?.coerceAtLeast(0) ?: 0
    }

    /** «2 в день · 10 в неделю». */
    fun label(h: Habit): String = listOfNotNull(
        h.capDay.takeIf { it > 0 }?.let { tr("$it в день", "$it a day") },
        h.capWeek.takeIf { it > 0 }?.let { tr("$it в неделю", "$it a week") }).joinToString(" · ")

    /** The short label by the button: «1/2» for the day, or «6/10» for the week when only the week has a limit. */
    fun short(h: Habit, marks: List<Mark>, day: Long): String =
        if (h.capDay > 0) "${Engine.amount(h, marks, day)}/${h.capDay}" else "${weekSoFar(h, marks, day)}/${h.capWeek}"

    /** «сегодня 1 из 2 · за неделю 6 из 10»; a day gone by says «за день». */
    fun line(h: Habit, marks: List<Mark>, day: Long, today: Long = day): String = listOfNotNull(
        h.capDay.takeIf { it > 0 }?.let { if (day == today) tr("сегодня ${Engine.amount(h, marks, day)} из $it", "today ${Engine.amount(h, marks, day)} of $it")
            else tr("за день ${Engine.amount(h, marks, day)} из $it", "that day ${Engine.amount(h, marks, day)} of $it") },
        h.capWeek.takeIf { it > 0 }?.let { tr("за неделю ${weekSoFar(h, marks, day)} из $it", "this week ${weekSoFar(h, marks, day)} of $it") }).joinToString(" · ")
}
