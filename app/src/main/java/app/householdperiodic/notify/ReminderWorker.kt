package app.householdperiodic.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.householdperiodic.HouseholdApp
import app.householdperiodic.data.ReminderStateRow
import app.householdperiodic.domain.DueStatus
import app.householdperiodic.domain.Recurrence
import app.householdperiodic.domain.ReminderMemory
import app.householdperiodic.domain.ReminderPolicy
import app.householdperiodic.ui.describeDue
import java.time.LocalDate

/** Runs once a day: checks every item and posts heads-up, due and overdue notifications. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val db = (applicationContext as HouseholdApp).container.db
        val today = LocalDate.now()
        val assets = db.assets().allIncludingDeleted().associateBy { it.id }
        val memory = db.reminderState().all().associateBy { it.itemId }

        for (item in db.items().allActive()) {
            if (item.paused) continue
            val asset = assets[item.assetId]?.takeIf { !it.deleted } ?: continue
            val status = Recurrence.status(today, item.nextDue, item.leadDays, item.nextDueKm, asset.odometerKm)
            val mem = memory[item.id]?.let {
                ReminderMemory(it.occurrenceDue, DueStatus.valueOf(it.lastStage), it.lastNotifiedOn)
            }
            val stage = ReminderPolicy.decide(status, item.nextDue, today, item.overdueRepeatDays, mem) ?: continue

            val title = when (stage) {
                DueStatus.OVERDUE -> "Overdue: ${item.title}"
                DueStatus.DUE -> "Due today: ${item.title}"
                else -> "Coming up: ${item.title}"
            }
            Notifier.show(applicationContext, item.id, stage, title, "${asset.name} · ${describeDue(item, asset, today)}")
            db.reminderState().upsert(ReminderStateRow(item.id, item.nextDue, stage.name, today))
        }
        return Result.success()
    }
}
