package app.householdperiodic.sync

import app.householdperiodic.data.Asset
import app.householdperiodic.data.Completion
import app.householdperiodic.data.Item
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The whole household in one JSON file, stored in the Drive app data folder. */
@Serializable
data class Snapshot(
    val schemaVersion: Int = SCHEMA_VERSION,
    val assets: List<Asset> = emptyList(),
    val items: List<Item> = emptyList(),
    val completions: List<Completion> = emptyList(),
) {
    companion object {
        const val SCHEMA_VERSION = 1
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }
        fun decode(text: String): Snapshot = json.decodeFromString(serializer(), text)
    }
    fun encode(): String = json.encodeToString(serializer(), this)
}

object Merge {
    /**
     * Record-level last-writer-wins: for each id keep the copy with the newest updatedAt.
     * Deletions are tombstones (deleted = true) so they win over older edits on other devices.
     * Ties keep the local copy.
     */
    fun merge(local: Snapshot, remote: Snapshot): Snapshot = Snapshot(
        assets = pick(local.assets, remote.assets, Asset::id, Asset::updatedAt),
        items = pick(local.items, remote.items, Item::id, Item::updatedAt),
        completions = pick(local.completions, remote.completions, Completion::id, Completion::updatedAt),
    )

    private fun <T> pick(local: List<T>, remote: List<T>, id: (T) -> String, ts: (T) -> Long): List<T> {
        val out = LinkedHashMap<String, T>()
        remote.forEach { out[id(it)] = it }
        local.forEach { l ->
            val r = out[id(l)]
            if (r == null || ts(l) >= ts(r)) out[id(l)] = l
        }
        return out.values.sortedBy(id)
    }

    fun sameContent(a: Snapshot, b: Snapshot): Boolean =
        a.assets.sortedBy { it.id } == b.assets.sortedBy { it.id } &&
            a.items.sortedBy { it.id } == b.items.sortedBy { it.id } &&
            a.completions.sortedBy { it.id } == b.completions.sortedBy { it.id }
}
