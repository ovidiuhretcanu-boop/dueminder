package app.householdperiodic

import app.householdperiodic.data.Asset
import app.householdperiodic.data.Item
import app.householdperiodic.domain.AssetType
import app.householdperiodic.sync.Merge
import app.householdperiodic.sync.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MergeTest {
    private val car = Asset(id = "a1", name = "Car", type = AssetType.CAR, updatedAt = 100)
    private fun item(id: String, title: String, ts: Long, deleted: Boolean = false) =
        Item(id = id, assetId = "a1", title = title, nextDue = LocalDate.parse("2027-03-01"), updatedAt = ts, deleted = deleted)

    @Test fun newerEditWins() {
        val local = Snapshot(assets = listOf(car), items = listOf(item("i1", "local", 200)))
        val remote = Snapshot(assets = listOf(car), items = listOf(item("i1", "remote", 300)))
        assertEquals("remote", Merge.merge(local, remote).items.single().title)
        assertEquals("local", Merge.merge(local.copy(items = listOf(item("i1", "local", 400))), remote).items.single().title)
    }

    @Test fun unionOfBothSides() {
        val local = Snapshot(assets = listOf(car), items = listOf(item("i1", "a", 1)))
        val remote = Snapshot(items = listOf(item("i2", "b", 1)))
        val m = Merge.merge(local, remote)
        assertEquals(listOf("i1", "i2"), m.items.map { it.id })
        assertEquals(1, m.assets.size)
    }

    @Test fun deletionTombstoneWinsOverOlderEdit() {
        val local = Snapshot(items = listOf(item("i1", "x", 500, deleted = true)))
        val remote = Snapshot(items = listOf(item("i1", "edited", 400)))
        assertTrue(Merge.merge(local, remote).items.single().deleted)
    }

    @Test fun jsonRoundTrip() {
        val s = Snapshot(assets = listOf(car), items = listOf(item("i1", "RCA", 5)))
        val text = s.encode()
        assertTrue(text.contains("\"nextDue\": \"2027-03-01\""))
        assertTrue(Merge.sameContent(s, Snapshot.decode(text)))
    }
}
