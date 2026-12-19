package app.householdperiodic.data

import androidx.room.withTransaction
import app.householdperiodic.domain.AssetType
import app.householdperiodic.domain.Preset
import app.householdperiodic.domain.Recurrence
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Single entry point for reads and writes. Every write bumps updatedAt and calls [onLocalChange],
 * which schedules a Drive sync.
 */
class Repository(
    private val db: AppDatabase,
    private val onLocalChange: () -> Unit,
) {
    private fun now() = System.currentTimeMillis()

    val assets: Flow<List<Asset>> = db.assets().observeAll()
    val items: Flow<List<Item>> = db.items().observeAll()

    fun asset(id: String) = db.assets().observe(id)
    fun item(id: String) = db.items().observe(id)
    fun itemsForAsset(assetId: String) = db.items().observeForAsset(assetId)
    fun history(itemId: String) = db.completions().observeForItem(itemId)

    suspend fun getAsset(id: String) = db.assets().get(id)
    suspend fun getItem(id: String) = db.items().get(id)

    suspend fun saveAsset(asset: Asset) {
        db.assets().upsert(asset.copy(updatedAt = now()))
        onLocalChange()
    }

    suspend fun deleteAsset(id: String) {
        db.withTransaction {
            db.assets().get(id)?.let { db.assets().upsert(it.copy(deleted = true, updatedAt = now())) }
            db.items().forAsset(id).forEach { db.items().upsert(it.copy(deleted = true, updatedAt = now())) }
        }
        onLocalChange()
    }

    suspend fun updateOdometer(assetId: String, km: Int) {
        val a = db.assets().get(assetId) ?: return
        db.assets().upsert(a.copy(odometerKm = km, updatedAt = now()))
        onLocalChange()
    }

    suspend fun saveItem(item: Item) {
        val previous = db.items().get(item.id)
        db.items().upsert(item.copy(updatedAt = now()))
        // A changed due date is a new occurrence for notifications.
        if (previous != null && previous.nextDue != item.nextDue) db.reminderState().clear(item.id)
        onLocalChange()
    }

    suspend fun deleteItem(id: String) {
        db.items().get(id)?.let { db.items().upsert(it.copy(deleted = true, updatedAt = now())) }
        db.reminderState().clear(id)
        onLocalChange()
    }

    suspend fun addPresets(asset: Asset, presets: List<Preset>, firstDue: LocalDate) {
        db.items().upsertAll(presets.map {
            Item(
                assetId = asset.id,
                title = it.title,
                category = it.category,
                intervalCount = it.interval.count,
                intervalUnit = it.interval.unit,
                intervalKm = if (asset.type == AssetType.CAR) it.intervalKm else null,
                anchor = it.anchor,
                nextDue = firstDue,
                leadDays = it.leadDays,
            )
        })
        onLocalChange()
    }

    /** Records the work as done and rolls the item forward to its next occurrence. */
    suspend fun markDone(
        itemId: String,
        doneOn: LocalDate,
        odometerKm: Int?,
        costMinor: Long?,
        notes: String,
    ) {
        db.withTransaction {
            val item = db.items().get(itemId) ?: return@withTransaction
            db.completions().upsert(
                Completion(
                    itemId = itemId, doneOn = doneOn, forDue = item.nextDue,
                    odometerKm = odometerKm, costMinor = costMinor, notes = notes,
                )
            )
            val next = Recurrence.next(
                interval = item.interval,
                anchor = item.anchor,
                currentDue = item.nextDue,
                doneOn = doneOn,
                intervalKm = item.intervalKm,
                odometerAtDone = odometerKm,
                previousDueKm = item.nextDueKm,
            )
            db.items().upsert(item.copy(nextDue = next.dueDate, nextDueKm = next.dueKm, updatedAt = now()))
            if (odometerKm != null) {
                db.assets().get(item.assetId)?.let { a ->
                    if ((a.odometerKm ?: 0) < odometerKm) db.assets().upsert(a.copy(odometerKm = odometerKm, updatedAt = now()))
                }
            }
            db.reminderState().clear(itemId)
        }
        onLocalChange()
    }
}
