package app.householdperiodic.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Interval(val count: Int, val unit: IntervalUnit) {
    init { require(count > 0) { "Interval must be positive" } }

    fun addTo(date: LocalDate, times: Long = 1): LocalDate = when (unit) {
        IntervalUnit.DAYS -> date.plusDays(count * times)
        IntervalUnit.WEEKS -> date.plusWeeks(count * times)
        // plusMonths clamps to the last valid day (Jan 31 + 1 month = Feb 28/29).
        IntervalUnit.MONTHS -> date.plusMonths(count * times)
        IntervalUnit.YEARS -> date.plusYears(count * times)
    }
}

data class NextOccurrence(val dueDate: LocalDate, val dueKm: Int?)

object Recurrence {
    /** Distance before a km-based due point at which the item counts as upcoming. */
    const val KM_LEAD = 1_000

    /**
     * Computes the next occurrence after an item is marked done.
     *
     * @param currentDue the due date of the occurrence being completed
     * @param doneOn the day the work was actually done
     * @param odometerAtDone odometer reading when done (cars only, optional)
     */
    fun next(
        interval: Interval,
        anchor: Anchor,
        currentDue: LocalDate,
        doneOn: LocalDate,
        intervalKm: Int?,
        odometerAtDone: Int?,
        previousDueKm: Int?,
    ): NextOccurrence {
        val date = when (anchor) {
            Anchor.FROM_COMPLETION -> interval.addTo(doneOn)
            Anchor.FIXED_SCHEDULE -> {
                // Step forward on the original schedule until the date is after the completion,
                // so a renewal paid very late doesn't leave the next one already overdue.
                // Always step from the anchor date (not cumulatively) so month clamping doesn't drift.
                var n = 1L
                var candidate = interval.addTo(currentDue, n)
                while (!candidate.isAfter(doneOn)) {
                    n++
                    candidate = interval.addTo(currentDue, n)
                }
                candidate
            }
        }
        val km = when {
            intervalKm == null -> null
            odometerAtDone != null -> odometerAtDone + intervalKm
            previousDueKm != null -> previousDueKm + intervalKm
            else -> null
        }
        return NextOccurrence(date, km)
    }

    fun status(
        today: LocalDate,
        dueDate: LocalDate,
        leadDays: Int,
        dueKm: Int? = null,
        odometer: Int? = null,
    ): DueStatus {
        val days = ChronoUnit.DAYS.between(today, dueDate)
        val byDate = when {
            days < 0 -> DueStatus.OVERDUE
            days == 0L -> DueStatus.DUE
            days <= leadDays -> DueStatus.UPCOMING
            else -> DueStatus.OK
        }
        val byKm = if (dueKm != null && odometer != null) {
            val left = dueKm - odometer
            when {
                left < 0 -> DueStatus.OVERDUE
                left == 0 -> DueStatus.DUE
                left <= KM_LEAD -> DueStatus.UPCOMING
                else -> DueStatus.OK
            }
        } else DueStatus.OK
        return maxOf(byDate, byKm)
    }

    fun daysLeft(today: LocalDate, dueDate: LocalDate): Long = ChronoUnit.DAYS.between(today, dueDate)
}
