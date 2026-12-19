package app.householdperiodic.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.householdperiodic.HouseholdApp
import app.householdperiodic.data.Asset
import app.householdperiodic.data.Item
import app.householdperiodic.domain.DueStatus
import app.householdperiodic.domain.Preset
import app.householdperiodic.domain.Recurrence
import app.householdperiodic.notify.Scheduler
import app.householdperiodic.sync.DriveClient
import app.householdperiodic.sync.GoogleAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class Row(val item: Item, val asset: Asset, val status: DueStatus)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as HouseholdApp).container
    val repo = c.repository
    val settings = c.settings.state

    val assets: StateFlow<List<Asset>> =
        repo.assets.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Every active item with its asset and current status, most urgent first. */
    val rows: StateFlow<List<Row>> = combine(repo.items, repo.assets) { items, assets ->
        val byId = assets.associateBy { it.id }
        val today = LocalDate.now()
        items.mapNotNull { item ->
            val a = byId[item.assetId] ?: return@mapNotNull null
            Row(item, a, if (item.paused) DueStatus.OK else Recurrence.status(today, item.nextDue, item.leadDays, item.nextDueKm, a.odometerKm))
        }.sortedWith(compareByDescending<Row> { it.status }.thenBy { it.item.nextDue })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _syncBusy = MutableStateFlow(false)
    val syncBusy: StateFlow<Boolean> = _syncBusy

    fun saveAsset(a: Asset, presets: List<Preset> = emptyList(), presetsDue: LocalDate = LocalDate.now()) =
        viewModelScope.launch {
            repo.saveAsset(a)
            if (presets.isNotEmpty()) repo.addPresets(a, presets, presetsDue)
        }

    fun deleteAsset(id: String) = viewModelScope.launch { repo.deleteAsset(id) }
    fun updateOdometer(id: String, km: Int) = viewModelScope.launch { repo.updateOdometer(id, km) }
    fun saveItem(i: Item) = viewModelScope.launch { repo.saveItem(i) }
    fun deleteItem(id: String) = viewModelScope.launch { repo.deleteItem(id) }
    fun markDone(id: String, on: LocalDate, km: Int?, cost: Long?, notes: String) =
        viewModelScope.launch { repo.markDone(id, on, km, cost, notes) }

    fun setReminderHour(h: Int) {
        c.settings.update { it.copy(reminderHour = h) }
        Scheduler.scheduleDailyReminders(getApplication(), h, replace = true)
    }

    /** Step 1 of connecting: may return an intent the Activity must launch for account choice and consent. */
    suspend fun startConnect(): GoogleAuth.Result = c.auth.authorize()

    /** Step 2: with a token, enable sync, learn which account was chosen and do the first merge. */
    fun finishConnect(token: String) = viewModelScope.launch {
        _syncBusy.value = true
        try {
            val drive = DriveClient(token)
            val email = withContext(Dispatchers.IO) { drive.accountEmail() }
            withContext(Dispatchers.IO) { c.syncEngine.sync(drive) }
            c.settings.update {
                it.copy(syncEnabled = true, accountEmail = email, lastSyncAt = System.currentTimeMillis(), lastSyncError = null)
            }
        } catch (e: Exception) {
            c.settings.update { it.copy(lastSyncError = e.message ?: e.javaClass.simpleName) }
        } finally {
            _syncBusy.value = false
        }
    }

    fun handleAuthResult(data: android.content.Intent?) {
        when (val r = c.auth.resultFromIntent(data)) {
            is GoogleAuth.Result.Token -> finishConnect(r.accessToken)
            else -> connectFailed("Google sign-in was cancelled")
        }
    }

    fun connectFailed(message: String) = c.settings.update { it.copy(lastSyncError = message) }

    fun syncNow() = Scheduler.requestSync(getApplication(), delaySeconds = 0)

    /** Stops syncing on this phone. Data stays on the phone and in Drive. */
    fun disconnect() = c.settings.update { it.copy(syncEnabled = false, accountEmail = null, lastSyncError = null) }
}
