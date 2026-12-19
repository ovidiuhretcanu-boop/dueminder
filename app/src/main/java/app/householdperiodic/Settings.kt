package app.householdperiodic

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Small device-local preferences. Not synced. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    data class State(
        val syncEnabled: Boolean,
        val accountEmail: String?,
        val lastSyncAt: Long?,
        val lastSyncError: String?,
        val reminderHour: Int,
    )

    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state

    private fun read() = State(
        syncEnabled = prefs.getBoolean("syncEnabled", false),
        accountEmail = prefs.getString("accountEmail", null),
        lastSyncAt = prefs.getLong("lastSyncAt", 0L).takeIf { it > 0 },
        lastSyncError = prefs.getString("lastSyncError", null),
        reminderHour = prefs.getInt("reminderHour", 9),
    )

    fun update(block: (State) -> State) {
        val s = block(_state.value)
        prefs.edit {
            putBoolean("syncEnabled", s.syncEnabled)
            putString("accountEmail", s.accountEmail)
            putLong("lastSyncAt", s.lastSyncAt ?: 0L)
            putString("lastSyncError", s.lastSyncError)
            putInt("reminderHour", s.reminderHour)
        }
        _state.value = s
    }
}
