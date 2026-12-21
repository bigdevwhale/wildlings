package app.wildling.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.wildling.MainActivity
import app.wildling.R
import app.wildling.container
import app.wildling.domain.Lang
import app.wildling.domain.Plan
import app.wildling.domain.today
import app.wildling.domain.tr
import app.wildling.ui.home.label
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * A habit's own reminder (#17): at the hour set on a good habit, its creature knocks if the habit still waits today.
 * Runs hourly like the evening question; a run that slips past the hour still knocks within the next one,
 * and once a day at most.
 */
class Remind(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val c = applicationContext.container
        if (!c.settings.now().onboarded) return Result.success()
        val hour = LocalDateTime.now().hour
        val due = c.dao.habitList().filter { !it.bad && !it.archived && it.remind >= 0 && hour >= it.remind && hour <= it.remind + 1 }
        if (due.isEmpty()) return Result.success()
        val t = today()
        val marks = c.dao.markList()
        val told = applicationContext.getSharedPreferences("remind", Context.MODE_PRIVATE)
        Lang.ru = applicationContext.resources.configuration.locales[0].language == "ru"
        for (h in due) {
            if (told.getLong("h${h.id}", -1) == t || !Plan.waits(h, marks, t)) continue
            if (show(applicationContext, h.id,
                    tr("${h.name} стучится в окно", "${h.name} knocks at the window"),
                    tr("${h.label()} – сегодня ещё не отмечено. Отметь, когда сделаешь.", "${h.label()} – not ticked yet today. Tick it once it's done.")))
                told.edit().putLong("h${h.id}", t).apply()
        }
        return Result.success()
    }

    companion object {
        private const val CH = "remind"
        fun schedule(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("remind", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<Remind>(1, TimeUnit.HOURS).build())
        }

        /** Shows a habit's knock; false when notifications aren't allowed. */
        fun show(ctx: Context, id: Long, title: String, text: String): Boolean {
            if (android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH, tr("Напоминания привычек", "Habit reminders"), NotificationManager.IMPORTANCE_DEFAULT))
            val pi = PendingIntent.getActivity(ctx, id.toInt(), Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
            val n = NotificationCompat.Builder(ctx, CH).setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentIntent(pi).setAutoCancel(true).build()
            NotificationManagerCompat.from(ctx).notify(1000 + id.toInt(), n)
            return true
        }
    }
}
