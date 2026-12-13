package org.recoverytrack.app.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import org.recoverytrack.app.MainActivity
import org.recoverytrack.app.R
import org.recoverytrack.app.data.RecoveryRepository
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        showQuietReminder(context)
        val settings = RecoveryRepository(context).load().settings
        if (settings.dailyReminder) {
            ReminderScheduler.schedule(context, settings.dailyReminderHour, settings.dailyReminderMinute)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val settings = RecoveryRepository(context).load().settings
        if (settings.dailyReminder) {
            ReminderScheduler.schedule(context, settings.dailyReminderHour, settings.dailyReminderMinute)
        }
    }
}

object ReminderScheduler {
    fun schedule(context: Context, hour: Int, minute: Int) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val whenMillis = nextTrigger(hour, minute)
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            whenMillis,
            AlarmManager.INTERVAL_DAY,
            pending(context),
        )
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pending(context))
    }

    private fun pending(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            41,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun nextTrigger(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        calendar.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }
}

private fun showQuietReminder(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= 33) {
        val allowed = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!allowed) return
    }
    if (Build.VERSION.SDK_INT >= 26) {
        val channel = NotificationChannel(
            "checkin",
            "Quiet check-in",
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = "A local reminder you can turn off in Settings."
        manager.createNotificationChannel(channel)
    }
    val open = PendingIntent.getActivity(
        context,
        42,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, "checkin")
        .setSmallIcon(R.drawable.ic_stat_sunrise)
        .setContentTitle("Still Rising")
        .setContentText("A quiet check-in is here if you want it.")
        .setContentIntent(open)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .build()
    manager.notify(7, notification)
}
