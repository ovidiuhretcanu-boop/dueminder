package app.householdperiodic.sync

import androidx.room.withTransaction
import app.householdperiodic.data.AppDatabase

class SyncEngine(private val db: AppDatabase) {

    suspend fun localSnapshot() = Snapshot(
        assets = db.assets().allIncludingDeleted(),
        items = db.items().allIncludingDeleted(),
        completions = db.completions().allIncludingDeleted(),
    )

    /** Pull, merge, write back locally, push if Drive is behind. Network calls run on the caller's dispatcher. */
    suspend fun sync(drive: DriveClient) {
        val local = localSnapshot()
        val remoteFile = drive.download()
        val remote = remoteFile?.let { Snapshot.decode(it.content) }
        if (remote != null && remote.schemaVersion > Snapshot.SCHEMA_VERSION) {
            throw IllegalStateException("Drive data was written by a newer app version. Please update the app.")
        }
        val merged = if (remote == null) local else Merge.merge(local, remote)

        if (!Merge.sameContent(merged, local)) {
            db.withTransaction {
                db.assets().upsertAll(merged.assets)
                db.items().upsertAll(merged.items)
                db.completions().upsertAll(merged.completions)
            }
        }
        if (remote == null || !Merge.sameContent(merged, remote)) {
            drive.upload(remoteFile?.id, merged.encode())
        }
    }
}
