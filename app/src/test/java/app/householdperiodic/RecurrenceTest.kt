package app.householdperiodic

import app.householdperiodic.domain.Anchor
import app.householdperiodic.domain.DueStatus
import app.householdperiodic.domain.Interval
import app.householdperiodic.domain.IntervalUnit
import app.householdperiodic.domain.Recurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RecurrenceTest {
    private fun d(s: String) = LocalDate.parse(s)
    private val yearly = Interval(1, IntervalUnit.YEARS)

    @Test fun fixedScheduleKeepsAnniversaryWhenPaidEarly() {
        val n = Recurrence.next(yearly, Anchor.FIXED_SCHEDULE, d("2026-03-15"), d("2026-03-01"), null, null, null)
        assertEquals(d("2027-03-15"), n.dueDate)
    }

    @Test fun fixedScheduleKeepsAnniversaryWhenPaidLate() {
        val n = Recurrence.next(yearly, Anchor.FIXED_SCHEDULE, d("2026-03-15"), d("2026-04-02"), null, null, null)
        assertEquals(d("2027-03-15"), n.dueDate)
    }

    @Test fun fixedScheduleSkipsMissedPeriods() {
        val n = Recurrence.next(Interval(6, IntervalUnit.MONTHS), Anchor.FIXED_SCHEDULE, d("2025-04-01"), d("2026-05-01"), null, null, null)
        assertEquals(d("2026-10-01"), n.dueDate)
    }

    @Test fun fixedScheduleMonthEndDoesNotDrift() {
        // Jan 31 + 1, 2, 3 months = Feb 28, Mar 31, Apr 30 (not Mar 28 after clamping once).
        val n = Recurrence.next(Interval(1, IntervalUnit.MONTHS), Anchor.FIXED_SCHEDULE, d("2026-01-31"), d("2026-03-05"), null, null, null)
        assertEquals(d("2026-03-31"), n.dueDate)
    }

    @Test fun fromCompletionRestartsClock() {
        val n = Recurrence.next(Interval(2, IntervalUnit.YEARS), Anchor.FROM_COMPLETION, d("2026-01-10"), d("2026-02-20"), null, null, null)
        assertEquals(d("2028-02-20"), n.dueDate)
    }

    @Test fun kmIntervalUsesOdometerAtCompletion() {
        val n = Recurrence.next(yearly, Anchor.FROM_COMPLETION, d("2026-01-10"), d("2026-01-10"), 15_000, 82_300, 80_000)
        assertEquals(97_300, n.dueKm)
    }

    @Test fun kmIntervalFallsBackToPreviousDueKm() {
        val n = Recurrence.next(yearly, Anchor.FROM_COMPLETION, d("2026-01-10"), d("2026-01-10"), 15_000, null, 80_000)
        assertEquals(95_000, n.dueKm)
    }

    @Test fun noKmIntervalMeansNoKmDue() {
        assertNull(Recurrence.next(yearly, Anchor.FROM_COMPLETION, d("2026-01-10"), d("2026-01-10"), null, 50_000, null).dueKm)
    }

    @Test fun statusByDate() {
        val today = d("2026-12-19")
        assertEquals(DueStatus.OVERDUE, Recurrence.status(today, d("2026-12-18"), 14))
        assertEquals(DueStatus.DUE, Recurrence.status(today, today, 14))
        assertEquals(DueStatus.UPCOMING, Recurrence.status(today, d("2027-01-02"), 14))
        assertEquals(DueStatus.OK, Recurrence.status(today, d("2027-01-03"), 14))
    }

    @Test fun statusTakesWorseOfDateAndKm() {
        val today = d("2026-12-19")
        assertEquals(DueStatus.OVERDUE, Recurrence.status(today, d("2027-06-01"), 14, dueKm = 90_000, odometer = 90_100))
        assertEquals(DueStatus.UPCOMING, Recurrence.status(today, d("2027-06-01"), 14, dueKm = 90_000, odometer = 89_500))
        assertEquals(DueStatus.OK, Recurrence.status(today, d("2027-06-01"), 14, dueKm = 90_000, odometer = 80_000))
    }
}
