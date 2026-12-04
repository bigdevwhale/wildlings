package app.wildling.notify

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import app.wildling.MainActivity
import app.wildling.R
import app.wildling.container
import app.wildling.data.Habit
import app.wildling.data.Mark
import app.wildling.domain.Cap
import app.wildling.domain.Engine
import app.wildling.domain.Kinds
import app.wildling.domain.Plan
import app.wildling.domain.Stages
import app.wildling.domain.plural
import app.wildling.domain.tr
import app.wildling.ui.art.frameOf
import kotlinx.coroutines.launch

/**
 * The lodge on the home screen (#15): today's habits with their creatures, as on the app's first screen. A plain good
 * habit is ticked with its heart right here; anything else opens the app. Redrawn on every change while the app
 * lives, and every half hour for the new day.
 */
class LodgeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = draw(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = draw(context)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TICK) {
            val id = intent.getLongExtra("habit", 0L)
            val result = goAsync()
            val c = context.container
            c.scope.launch {
                try {
                    c.dao.habitList().firstOrNull { it.id == id && !it.bad && !it.counts }?.let { c.toggleDone(it, c.clock()) }
                    render(context)
                } finally { result.finish() }
            }
        } else super.onReceive(context, intent)
    }

    private fun draw(context: Context) {
        val result = goAsync()
        context.container.scope.launch { try { render(context) } finally { result.finish() } }
    }

    companion object {
        private const val TICK = "app.wildling.widget.TICK"
        private const val ROWS = 5
        private val ROW = intArrayOf(R.id.w_row0, R.id.w_row1, R.id.w_row2, R.id.w_row3, R.id.w_row4)
        private val PET = intArrayOf(R.id.w_pet0, R.id.w_pet1, R.id.w_pet2, R.id.w_pet3, R.id.w_pet4)
        private val TITLE = intArrayOf(R.id.w_title0, R.id.w_title1, R.id.w_title2, R.id.w_title3, R.id.w_title4)
        private val SUB = intArrayOf(R.id.w_sub0, R.id.w_sub1, R.id.w_sub2, R.id.w_sub3, R.id.w_sub4)
        private val TICKS = intArrayOf(R.id.w_tick0, R.id.w_tick1, R.id.w_tick2, R.id.w_tick3, R.id.w_tick4)
        private val NUM = intArrayOf(R.id.w_num0, R.id.w_num1, R.id.w_num2, R.id.w_num3, R.id.w_num4)

        private const val INK = 0xFF2E2618.toInt()
        private const val MUTE = 0xFF857A62.toInt()
        private const val ACC = 0xFF4F7A45.toInt()
        private const val GOLD = 0xFFC98A2E.toInt()
        private const val BAD = 0xFFC4533A.toInt()

        /** Redraws the widgets, if any are placed. */
        fun refresh(context: Context) {
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, LodgeWidget::class.java))
            if (ids.isNotEmpty()) context.container.scope.launch { render(context) }
        }

        /** How many habits fit in a widget [heightDp] tall: a head line, then about 46 dp a habit. */
        fun rowsFor(heightDp: Int) = ((heightDp - 30) / 46).coerceIn(1, ROWS)

        /** What sits at a habit's right: its number, and the colour it is in. */
        fun status(h: Habit, marks: List<Mark>, today: Long): Pair<String, Int> = when {
            h.capped -> Cap.short(h, marks, today) to when (Cap.light(h, marks, today)) { Cap.Light.CALM -> ACC; Cap.Light.LAST -> GOLD; Cap.Light.OVER -> BAD }
            h.bad -> {
                val slipped = marks.any { it.habitId == h.id && it.day == today && it.kind == Mark.SLIP }
                val n = Engine.streak(h, marks, today)
                (if (slipped) tr("было ✕", "slipped ✕") else "$n " + tr(plural(n, "день", "дня", "дней"), if (n == 1L) "day" else "days")) to (if (slipped) BAD else ACC)
            }
            h.counts && h.weekly -> Engine.weekText(h, marks, today) to MUTE
            h.counts -> "${Engine.amount(h, marks, today)}/${h.goal}" to (if (Engine.amount(h, marks, today) >= h.goal) GOLD else MUTE)
            else -> Plan.short(h, marks, today) to MUTE
        }

        private suspend fun render(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LodgeWidget::class.java))
            for (wid in ids) manager.updateAppWidget(wid, views(context, rowsFor(manager.getAppWidgetOptions(wid).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180))))
        }

        /** The widget's face with room for [fit] habits. */
        @SuppressLint("DiscouragedApi")
        suspend fun views(context: Context, fit: Int): RemoteViews {
            val c = context.container
            val today = c.clock()
            // the ones to tick today first, so a small widget still has its hearts
            val habits = c.dao.habitList().filter { !it.archived }.let { a -> a.filter { !it.bad } + a.filter { it.bad } }
            val marks = c.dao.markList()
            val urges = c.dao.urgeList()
            val good = habits.filter { !it.bad }
            fun done(h: Habit) = marks.any { it.habitId == h.id && it.day == today && it.kind == Mark.DONE }
            val open = PendingIntent.getActivity(context, 41, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            run {
                val v = RemoteViews(context.packageName, R.layout.widget_lodge)
                v.setOnClickPendingIntent(R.id.w_root, open)
                v.setTextViewText(R.id.w_head, tr("СЕГОДНЯ", "TODAY"))
                v.setTextViewText(R.id.w_sum, when {
                    good.isNotEmpty() -> tr("приманено ${good.count { done(it) }} из ${good.size}", "lured ${good.count { done(it) }} of ${good.size}")
                    habits.isNotEmpty() -> habits.count { h -> marks.none { it.habitId == h.id && it.day == today && it.kind == Mark.SLIP } }
                        .let { tr("держатся $it из ${habits.size}", "holding $it of ${habits.size}") }
                    else -> ""
                })
                v.setViewVisibility(R.id.w_empty, if (habits.isEmpty()) View.VISIBLE else View.GONE)
                v.setTextViewText(R.id.w_empty, tr("Заведи привычку – и её зверь появится здесь.", "Add a habit and its creature shows up here."))
                for (i in 0 until ROWS) {
                    val h = habits.getOrNull(i)?.takeIf { i < fit }
                    v.setViewVisibility(ROW[i], if (h == null) View.GONE else View.VISIBLE)
                    if (h == null) continue
                    val stage = Engine.trust(h, marks, urges, today).stage
                    val frame = frameOf(stage).let { if (it == 5) 2 else it }
                    val pic = context.resources.getIdentifier("pet_${h.kind}_$frame", "drawable", context.packageName)
                    if (pic != 0) v.setImageViewResource(PET[i], pic) else v.setImageViewResource(PET[i], R.drawable.ic_launcher_fg)
                    v.setInt(PET[i], "setBackgroundResource", if (h.bad) R.drawable.widget_pet_bg_wild else R.drawable.widget_pet_bg)
                    v.setTextViewText(TITLE[i], h.title.ifBlank { Kinds.of(h.kind).habit })
                    v.setTextViewText(SUB[i], "${h.name} · ${Stages.name(stage, h.bad).lowercase()}")
                    v.setOnClickPendingIntent(ROW[i], open)
                    if (!h.bad && !h.counts) {
                        // a plain good habit: its heart, ticked from here
                        val on = done(h)
                        v.setViewVisibility(TICKS[i], View.VISIBLE)
                        v.setTextViewText(TICKS[i], if (on) "✓" else "♡")
                        v.setTextColor(TICKS[i], if (on) 0xFFFFFFFF.toInt() else MUTE)
                        v.setInt(TICKS[i], "setBackgroundResource", if (on) R.drawable.widget_tick_on else R.drawable.widget_tick_off)
                        val tick = Intent(context, LodgeWidget::class.java).setAction(TICK).putExtra("habit", h.id)
                        v.setOnClickPendingIntent(TICKS[i], PendingIntent.getBroadcast(context, 100 + h.id.toInt(), tick, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                        val s = Plan.short(h, marks, today)
                        v.setViewVisibility(NUM[i], if (s.isBlank() || s == "✓") View.GONE else View.VISIBLE)
                        v.setTextViewText(NUM[i], s)
                        v.setTextColor(NUM[i], if (s.endsWith("★")) GOLD else MUTE)
                    } else {
                        v.setViewVisibility(TICKS[i], View.GONE)
                        val (s, col) = status(h, marks, today)
                        v.setViewVisibility(NUM[i], View.VISIBLE)
                        v.setTextViewText(NUM[i], s)
                        v.setTextColor(NUM[i], col)
                    }
                }
                return v
            }
        }
    }
}
