package app.householdperiodic.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.householdperiodic.domain.Anchor
import app.householdperiodic.domain.AssetType
import app.householdperiodic.domain.Category
import app.householdperiodic.domain.Interval
import app.householdperiodic.domain.IntervalUnit
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID

/*
 * Synced entities carry a UUID, an updatedAt timestamp (epoch millis) and a `deleted` tombstone,
 * so two phones (or a reinstall) can merge their copies through Drive without losing edits.
 */

@Serializable
@Entity(tableName = "assets")
data class Asset(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: AssetType,
    /** Latest known odometer reading, cars only. */
    val odometerKm: Int? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

@Serializable
@Entity(tableName = "items", indices = [Index("assetId")])
data class Item(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val assetId: String,
    val title: String,
    val category: Category = Category.OTHER,
    val intervalCount: Int = 1,
    val intervalUnit: IntervalUnit = IntervalUnit.YEARS,
    /** Optional distance interval for cars, e.g. service every 15,000 km. */
    val intervalKm: Int? = null,
    val anchor: Anchor = Anchor.FIXED_SCHEDULE,
    @Serializable(with = LocalDateSerializer::class) val nextDue: LocalDate,
    val nextDueKm: Int? = null,
    /** Days before the due date when the heads-up notification fires. */
    val leadDays: Int = 14,
    /** Repeat overdue reminders every N days until marked done. */
    val overdueRepeatDays: Int = 3,
    /** Expected cost in minor units (bani / cents). */
    val estimatedCostMinor: Long? = null,
    val currency: String = "RON",
    val notes: String = "",
    val paused: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
) {
    val interval: Interval get() = Interval(intervalCount, intervalUnit)
}

@Serializable
@Entity(tableName = "completions", indices = [Index("itemId")])
data class Completion(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val itemId: String,
    @Serializable(with = LocalDateSerializer::class) val doneOn: LocalDate,
    /** The due date this completion closed, for history. */
    @Serializable(with = LocalDateSerializer::class) val forDue: LocalDate,
    val odometerKm: Int? = null,
    val costMinor: Long? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

/** Device-local notification bookkeeping. Not synced: each phone tracks what it has shown. */
@Entity(tableName = "reminder_state")
data class ReminderStateRow(
    @PrimaryKey val itemId: String,
    val occurrenceDue: LocalDate,
    val lastStage: String,
    val lastNotifiedOn: LocalDate,
)
