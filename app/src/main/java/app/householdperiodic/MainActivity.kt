package app.householdperiodic

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.householdperiodic.notify.Notifier
import app.householdperiodic.notify.Scheduler
import app.householdperiodic.ui.AppNav
import app.householdperiodic.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    private var openItemId by mutableStateOf<String?>(null)
    private var notificationsAllowed by mutableStateOf(true)

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = Notifier.canPost(this)
        if (it) Scheduler.checkRemindersNow(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openItemId = intent.getStringExtra(Notifier.EXTRA_ITEM_ID)
        notificationsAllowed = Notifier.canPost(this)
        if (savedInstanceState == null && !notificationsAllowed) askNotifications()

        setContent {
            AppTheme {
                AppNav(
                    openItemId = openItemId,
                    onItemOpened = { openItemId = null },
                    notificationsAllowed = notificationsAllowed,
                    askNotifications = ::askNotifications,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        notificationsAllowed = Notifier.canPost(this)
        Scheduler.checkRemindersNow(this)
        val c = (application as HouseholdApp).container
        if (c.settings.state.value.syncEnabled) Scheduler.requestSync(this, delaySeconds = 0)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Notifier.EXTRA_ITEM_ID)?.let { openItemId = it }
    }

    private fun askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
