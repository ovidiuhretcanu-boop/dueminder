package app.householdperiodic.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets WHERE deleted = 0 ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Asset>>

    @Query("SELECT * FROM assets WHERE id = :id")
    fun observe(id: String): Flow<Asset?>

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun get(id: String): Asset?

    @Query("SELECT * FROM assets")
    suspend fun allIncludingDeleted(): List<Asset>

    @Upsert suspend fun upsert(asset: Asset)
    @Upsert suspend fun upsertAll(assets: List<Asset>)
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM items WHERE deleted = 0 ORDER BY nextDue")
    fun observeAll(): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE deleted = 0 AND assetId = :assetId ORDER BY nextDue")
    fun observeForAsset(assetId: String): Flow<List<Item>>

    @Query("SELECT * FROM items WHERE id = :id")
    fun observe(id: String): Flow<Item?>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun get(id: String): Item?

    @Query("SELECT * FROM items WHERE deleted = 0")
    suspend fun allActive(): List<Item>

    @Query("SELECT * FROM items")
    suspend fun allIncludingDeleted(): List<Item>

    @Query("SELECT * FROM items WHERE assetId = :assetId AND deleted = 0")
    suspend fun forAsset(assetId: String): List<Item>

    @Upsert suspend fun upsert(item: Item)
    @Upsert suspend fun upsertAll(items: List<Item>)
}

@Dao
interface CompletionDao {
    @Query("SELECT * FROM completions WHERE deleted = 0 AND itemId = :itemId ORDER BY doneOn DESC")
    fun observeForItem(itemId: String): Flow<List<Completion>>

    @Query("SELECT * FROM completions")
    suspend fun allIncludingDeleted(): List<Completion>

    @Upsert suspend fun upsert(c: Completion)
    @Upsert suspend fun upsertAll(cs: List<Completion>)
}

@Dao
interface ReminderStateDao {
    @Query("SELECT * FROM reminder_state")
    suspend fun all(): List<ReminderStateRow>

    @Upsert suspend fun upsert(row: ReminderStateRow)

    @Query("DELETE FROM reminder_state WHERE itemId = :itemId")
    suspend fun clear(itemId: String)
}
