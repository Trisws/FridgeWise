package com.example.fridgewise.work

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
import com.example.fridgewise.MainActivity
import com.example.fridgewise.R
import com.example.fridgewise.data.model.ExpiryStatus

/** Posts one summary notification that opens the dashboard when tapped (AC 4.2, 4.6). */
class AndroidReminderNotifier(context: Context) : ReminderNotifier {
    private val appContext = context.applicationContext

    override fun notify(content: ReminderContent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel()

        val resources = appContext.resources
        val title = resources.getString(R.string.reminder_title, content.total)
        val style = NotificationCompat.InboxStyle().setBigContentTitle(title)
        content.lines.forEach { style.addLine(lineText(it)) }
        val collapsedParts = content.lines.map { it.name }.toMutableList()
        if (content.moreCount > 0) {
            val more = resources.getString(R.string.reminder_more, content.moreCount)
            style.addLine(more)
            collapsedParts += more
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(title)
            .setContentText(collapsedParts.joinToString(resources.getString(R.string.reminder_names_separator)))
            .setStyle(style)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(dashboardIntent())
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
    }

    private fun lineText(line: ReminderLine): String {
        val resources = appContext.resources
        return if (line.status == ExpiryStatus.TODAY) {
            resources.getString(R.string.reminder_line_today, line.name)
        } else {
            resources.getString(R.string.reminder_line_days, line.name, line.daysLeft)
        }
    }

    private fun ensureChannel() {
        val manager = appContext.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    /**
     * Opens the app (AC 4.6). If the process was killed or the app is not running, MainActivity starts fresh on
     * the dashboard. If it is in the background, the existing MainActivity is reused (SINGLE_TOP), so the user
     * resumes the screen they were on and keeps their back stack.
     */
    private fun dashboardIntent(): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        )
        return PendingIntent.getActivity(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private companion object {
        const val CHANNEL_ID = "expiry_reminders"
        const val NOTIFICATION_ID = 4001
    }
}
