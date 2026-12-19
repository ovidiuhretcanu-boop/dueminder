package app.householdperiodic

import app.householdperiodic.domain.DueStatus
import app.householdperiodic.domain.ReminderMemory
import app.householdperiodic.domain.ReminderPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ReminderPolicyTest {
    private val due = LocalDate.parse("2027-01-10")
    private val today = LocalDate.parse("2027-01-12")

    @Test fun quietWhenOk() = assertNull(ReminderPolicy.decide(DueStatus.OK, due, today, 3, null))

    @Test fun firstNoticeForNewOccurrence() =
        assertEquals(DueStatus.UPCOMING, ReminderPolicy.decide(DueStatus.UPCOMING, due, today, 3, null))

    @Test fun upcomingOnlyOnce() {
        val mem = ReminderMemory(due, DueStatus.UPCOMING, today.minusDays(5))
        assertNull(ReminderPolicy.decide(DueStatus.UPCOMING, due, today, 3, mem))
    }

    @Test fun escalatesToDue() {
        val mem = ReminderMemory(due, DueStatus.UPCOMING, today.minusDays(1))
        assertEquals(DueStatus.DUE, ReminderPolicy.decide(DueStatus.DUE, due, today, 3, mem))
    }

    @Test fun overdueRepeatsEveryNDays() {
        val mem = ReminderMemory(due, DueStatus.OVERDUE, today.minusDays(2))
        assertNull(ReminderPolicy.decide(DueStatus.OVERDUE, due, today, 3, mem))
        assertEquals(DueStatus.OVERDUE, ReminderPolicy.decide(DueStatus.OVERDUE, due, today.plusDays(1), 3, mem))
    }

    @Test fun newOccurrenceResetsMemory() {
        val mem = ReminderMemory(due.minusYears(1), DueStatus.OVERDUE, today.minusDays(1))
        assertEquals(DueStatus.UPCOMING, ReminderPolicy.decide(DueStatus.UPCOMING, due, today, 3, mem))
    }
}
