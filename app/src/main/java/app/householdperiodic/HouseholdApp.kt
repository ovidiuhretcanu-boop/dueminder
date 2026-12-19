package app.householdperiodic

import android.app.Application
import android.content.Context
import app.householdperiodic.data.AppDatabase
import app.householdperiodic.data.Repository
import app.householdperiodic.notify.Notifier
import app.householdperiodic.notify.Scheduler
import app.householdperiodic.sync.GoogleAuth
import app.householdperiodic.sync.SyncEngine

/** Manual dependency container; the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val db = AppDatabase.build(app)
    val settings = Settings(app)
    val auth = GoogleAuth(app)
    val syncEngine = SyncEngine(db)
    val repository = Repository(db) {
        if (settings.state.value.syncEnabled) Scheduler.requestSync(app)
    }
}

class HouseholdApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifier.createChannels(this)
        Scheduler.scheduleDailyReminders(this, container.settings.state.value.reminderHour)
        Scheduler.scheduleDailySync(this)
    }
}
