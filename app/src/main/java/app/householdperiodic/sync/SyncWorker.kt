package app.householdperiodic.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.householdperiodic.HouseholdApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as HouseholdApp).container
        if (!c.settings.state.value.syncEnabled) return Result.success()
        return try {
            val token = c.auth.tokenSilently()
            if (token == null) {
                c.settings.update { it.copy(lastSyncError = "Reconnect your Google account in Settings") }
                return Result.success()
            }
            withContext(Dispatchers.IO) { c.syncEngine.sync(DriveClient(token)) }
            c.settings.update { it.copy(lastSyncAt = System.currentTimeMillis(), lastSyncError = null) }
            Result.success()
        } catch (e: DriveClient.AuthException) {
            c.settings.update { it.copy(lastSyncError = "Reconnect your Google account in Settings") }
            Result.success()
        } catch (e: Exception) {
            c.settings.update { it.copy(lastSyncError = e.message ?: e.javaClass.simpleName) }
            if (runAttemptCount < 5) Result.retry() else Result.failure()
        }
    }
}
