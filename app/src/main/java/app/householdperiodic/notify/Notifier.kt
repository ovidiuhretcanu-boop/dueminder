package app.householdperiodic.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.householdperiodic.MainActivity
import app.householdperiodic.R
import app.householdperiodic.domain.DueStatus

object Notifier {
    private const val CHANNEL_UPCOMING = "upcoming"
    private const val CHANNEL_DUE = "due"
    const val EXTRA_ITEM_ID = "itemId"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(listOf(
            NotificationChannel(CHANNEL_UPCOMING, "Coming up", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Heads-up before something is due" },
            NotificationChannel(CHANNEL_DUE, "Due and overdue", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Things due today or already late" },
        ))
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, itemId: String, stage: DueStatus, title: String, text: String) {
        if (!canPost(context)) return
        val open = PendingIntent.getActivity(
            context, itemId.hashCode(),
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_ITEM_ID, itemId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val channel = if (stage == DueStatus.UPCOMING) CHANNEL_UPCOMING else CHANNEL_DUE
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(itemId.hashCode(), n)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post.
        }
    }
}
