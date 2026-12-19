package app.householdperiodic.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** What has already been notified for one occurrence of an item, on this device. */
data class ReminderMemory(
    val occurrenceDue: LocalDate,
    val lastStage: DueStatus,
    val lastNotifiedOn: LocalDate,
)

object ReminderPolicy {
    /**
     * Decides whether to notify today.
     * - UPCOMING and DUE fire once per occurrence.
     * - OVERDUE fires once, then again every [overdueRepeatDays] until the item is marked done.
     * Returns the stage to notify for, or null to stay quiet.
     */
    fun decide(
        status: DueStatus,
        occurrenceDue: LocalDate,
        today: LocalDate,
        overdueRepeatDays: Int,
        memory: ReminderMemory?,
    ): DueStatus? {
        if (status == DueStatus.OK) return null
        val mem = memory?.takeIf { it.occurrenceDue == occurrenceDue }
            ?: return status // new occurrence, nothing notified yet
        return when {
            status > mem.lastStage -> status
            status == DueStatus.OVERDUE -> {
                val since = ChronoUnit.DAYS.between(mem.lastNotifiedOn, today)
                if (since >= overdueRepeatDays.coerceAtLeast(1)) status else null
            }
            else -> null
        }
    }
}
