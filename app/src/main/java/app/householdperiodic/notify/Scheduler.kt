package app.householdperiodic.notify

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.householdperiodic.sync.SyncWorker
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object Scheduler {
    private const val DAILY_REMINDERS = "daily-reminders"
    private const val REMINDERS_NOW = "reminders-now"
    private const val SYNC_SOON = "sync-soon"
    private const val SYNC_DAILY = "sync-daily"

    /** Daily check near [hour] local time. WorkManager may shift it a little to save battery. */
    fun scheduleDailyReminders(context: Context, hour: Int, replace: Boolean = false) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMinutes()
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY_REMINDERS,
            if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
            req,
        )
    }

    /** Re-checks right away, e.g. after the app opens, so new overdue items show without waiting a day. */
    fun checkRemindersNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            REMINDERS_NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<ReminderWorker>().build(),
        )
    }

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Debounced push after local edits. */
    fun requestSync(context: Context, delaySeconds: Long = 10) {
        val req = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(online)
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(SYNC_SOON, ExistingWorkPolicy.REPLACE, req)
    }

    fun scheduleDailySync(context: Context) {
        val req = PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.DAYS).setConstraints(online).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(SYNC_DAILY, ExistingPeriodicWorkPolicy.KEEP, req)
    }
}
