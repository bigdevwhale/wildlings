package app.wildling

import app.wildling.data.Habit
import app.wildling.data.Mark
import app.wildling.domain.Cap
import app.wildling.domain.Engine
import app.wildling.domain.Mode
import app.wildling.domain.Plan
import app.wildling.domain.weekStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanTest {
    private val monday = weekStart(20_000L)
    private fun done(id: Long, vararg days: Long) = days.map { Mark(habitId = id, day = it, kind = Mark.DONE) }

    /** Once in three days (#14): the clock runs from the last time; only a run-over costs. */
    @Test fun everyThreeDays() {
        val h = Habit(id = 1, kind = "x", bad = false, title = "", name = "", since = monday, every = 3)
        assertEquals(Mode.EVERY, Plan.mode(h))
        val kept = done(1, monday + 2, monday + 5, monday + 8)
        assertEquals(monday + 11, Plan.nextDue(h, kept, monday + 9))
        assertEquals(3, Plan.run(h, kept, monday + 9).first)
        val late = done(1, monday + 2, monday + 9)
        val a = Engine.trust(h, kept, emptyList(), monday + 9).points
        val b = Engine.trust(h, late, emptyList(), monday + 9).points
        assertTrue("kept $a, late $b", a > b)
        // early again and again earns no more than on time
        val daily = done(1, *(monday..monday + 8).toList().toLongArray())
        assertTrue(Engine.trust(h, daily, emptyList(), monday + 9).points <= a + 1.0)
    }

    /** On set weekdays (#14): Monday, Wednesday, Friday; a Tuesday off is no miss. */
    @Test fun setDays() {
        val h = Habit(id = 2, kind = "x", bad = false, title = "", name = "", since = monday - 7, days = 0b0010101)
        assertEquals(Mode.DAYS, Plan.mode(h))
        val all = done(2, monday - 7, monday - 5, monday - 3, monday, monday + 2)
        assertEquals(2 to 3, Plan.period(h, all, monday + 3))
        assertEquals(5, Plan.run(h, all, monday + 3).first)
        val missed = done(2, monday - 7, monday - 3, monday, monday + 2)
        assertEquals(3, Plan.run(h, missed, monday + 3).first)
    }

    /** So many a month (#14), and past the plan shows a star (#11). */
    @Test fun aMonth() {
        val first = java.time.LocalDate.ofEpochDay(monday).withDayOfMonth(1).toEpochDay()
        val h = Habit(id = 3, kind = "x", bad = false, title = "", name = "", since = first, perMonth = 2)
        val m = done(3, first, first + 1, first + 2)
        assertEquals(3 to 2, Plan.period(h, m, first + 3))
        assertTrue(Plan.short(h, m, first + 3).endsWith("★"))
    }

    /** Two slips allowed a month (#13): they keep the run; the third breaks it. */
    @Test fun allowedSlips() {
        val first = java.time.LocalDate.ofEpochDay(monday).withDayOfMonth(1).toEpochDay()
        val h = Habit(id = 4, kind = "x", bad = true, title = "", name = "", since = first - 40, allowed = 2)
        val two = listOf(first + 3, first + 6).map { Mark(habitId = 4, day = it, kind = Mark.SLIP) }
        assertEquals(50L, Engine.streak(h, two, first + 10))
        assertEquals(0, Plan.freeLeft(h, two, first + 10))
        val three = two + Mark(habitId = 4, day = first + 8, kind = Mark.SLIP)
        assertEquals(1L, Engine.streak(h, three, first + 10))
        val strict = h.copy(allowed = 0)
        assertTrue(Engine.trust(h, two, emptyList(), first + 10).points > Engine.trust(strict, two, emptyList(), first + 10).points)
    }

    /** No more than 2 sweets a day and 10 a week: the second lights the lamp, the third is a slip, and so is the day that takes the week past ten. */
    @Test fun withinALimit() {
        val h = Habit(id = 5, kind = "x", bad = true, title = "", name = "", since = monday - 14, capDay = 2, capWeek = 10)
        assertTrue(h.capped)
        fun log(vararg a: Pair<Long, Int>) = a.map { (d, n) -> Mark(habitId = 5, day = d, kind = Mark.LOG, amount = n) }
        assertEquals(Cap.Light.CALM, Cap.light(h, log(monday to 1), monday))
        assertEquals(Cap.Light.LAST, Cap.light(h, log(monday to 2), monday))
        assertEquals(Cap.Light.OVER, Cap.light(h, log(monday to 3), monday))
        assertEquals(1, Cap.left(h, log(monday to 1), monday))
        // 2 a day for five days is ten: Friday is the last, Saturday's one is past the week
        val week = log(*(0L..4L).map { monday + it to 2 }.toTypedArray(), monday + 5 to 1)
        assertEquals(setOf(monday + 5), Cap.overDays(h, week, monday))
        assertEquals(Cap.Light.LAST, Cap.light(h, week, monday + 4))
        assertEquals(0, Cap.left(h, week, monday + 4))
        // the days past the limit are the slips; the rest are clean days of the run
        val slips = Cap.overDays(h, week, monday).map { Mark(habitId = 5, day = it, kind = Mark.SLIP) }
        assertEquals(1L, Engine.streak(h, week + slips, monday + 7))
        assertEquals(Cap.Light.CALM, Cap.light(h, week, monday + 7))
    }

    /** A reminder knocks only while the habit still waits today (#17). */
    @Test fun remindWaits() {
        val daily = Habit(id = 2, kind = "x", bad = false, title = "", name = "", since = monday - 30)
        assertTrue(Plan.waits(daily, emptyList(), monday))
        assertEquals(false, Plan.waits(daily, done(2, monday), monday))
        assertEquals(false, Plan.waits(daily, listOf(Mark(habitId = 2, day = monday, kind = Mark.REST)), monday))
        // set days: Monday and Wednesday only
        val set = daily.copy(days = 0b101)
        assertTrue(Plan.waits(set, emptyList(), monday))
        assertEquals(false, Plan.waits(set, emptyList(), monday + 1))
        // three days a week, three already done this week: quiet for the rest of it
        val three = daily.copy(perWeek = 3)
        assertEquals(false, Plan.waits(three, done(2, monday, monday + 1, monday + 2), monday + 3))
        assertTrue(Plan.waits(three, done(2, monday), monday + 3))
        // counted: 5 glasses a day, 3 so far
        val glasses = daily.copy(goal = 5)
        assertTrue(Plan.waits(glasses, listOf(Mark(habitId = 2, day = monday, kind = Mark.LOG, amount = 3)), monday))
        assertEquals(false, Plan.waits(glasses, listOf(Mark(habitId = 2, day = monday, kind = Mark.LOG, amount = 5)), monday))
        // a bad habit never knocks
        assertEquals(false, Plan.waits(daily.copy(bad = true), emptyList(), monday))
    }
}
