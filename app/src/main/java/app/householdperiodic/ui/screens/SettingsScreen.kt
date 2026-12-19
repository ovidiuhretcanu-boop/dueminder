package app.householdperiodic.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.householdperiodic.ui.AppViewModel
import app.householdperiodic.ui.FormSpacing
import app.householdperiodic.ui.Picker
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    vm: AppViewModel, padding: PaddingValues,
    connect: () -> Unit, notificationsAllowed: Boolean, askNotifications: () -> Unit,
) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val busy by vm.syncBusy.collectAsStateWithLifecycle()
    Column(
        Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = FormSpacing,
    ) {
        Text("Google Drive backup and sync", style = MaterialTheme.typography.titleMedium)
        Text(
            "Your data is kept in a hidden app folder in your own Google Drive. The app can't see any of your other files.",
            style = MaterialTheme.typography.bodySmall,
        )
        if (s.syncEnabled) {
            Text("Connected as ${s.accountEmail ?: "your Google account"}")
            s.lastSyncAt?.let { Text("Last synced ${DateFormat.getDateTimeInstance().format(Date(it))}", style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = FormSpacing) {
                Button(onClick = vm::syncNow) { Text("Sync now") }
                OutlinedButton(onClick = vm::disconnect) { Text("Disconnect") }
            }
        } else {
            Button(onClick = connect, enabled = !busy) { Text("Connect Google account") }
        }
        if (busy) CircularProgressIndicator()
        s.lastSyncError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        Text("Reminders", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        if (!notificationsAllowed) {
            Text("Notifications are off, so you won't get reminders.", color = MaterialTheme.colorScheme.error)
            Button(onClick = askNotifications) { Text("Allow notifications") }
        }
        Picker("Daily check time", s.reminderHour, (6..22).toList(), { "%02d:00".format(it) }, vm::setReminderHour, Modifier.fillMaxWidth())
        Text(
            "Each item has its own heads-up days and overdue repeat, set when you edit it.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
