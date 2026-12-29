package com.example.core.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ProgramReminderScheduler {
    const val CHANNEL_ID = "rahaal_reminders"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_STREAM_ID = "extra_stream_id"
    const val EXTRA_CHANNEL_NAME = "extra_channel_name"
    const val EXTRA_PROGRAM_TITLE = "extra_program_title"
    private const val LEAD_TIME_MS = 2 * 60 * 1000L // 2 minutes before program start
    private const val WINDOW_LENGTH_MS = 60 * 1000L

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Schedules an inexact window alarm (no SCHEDULE_EXACT_ALARM permission required).
     */
    fun scheduleReminder(
        context: Context,
        reminderId: Long,
        streamId: String,
        channelName: String,
        programTitle: String,
        startEpochSec: Long,
    ): Boolean {
        ensureNotificationChannel(context)
        val triggerAtMs = (startEpochSec * 1000L - LEAD_TIME_MS)
            .coerceAtLeast(System.currentTimeMillis() + 5_000L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val pendingIntent = buildPendingIntent(
            context = context,
            reminderId = reminderId,
            streamId = streamId,
            channelName = channelName,
            programTitle = programTitle,
        )
        return try {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                WINDOW_LENGTH_MS,
                pendingIntent,
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val requestCode = reminderId.toInt()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(
        context: Context,
        reminderId: Long,
        streamId: String,
        channelName: String,
        programTitle: String,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_STREAM_ID, streamId)
            putExtra(EXTRA_CHANNEL_NAME, channelName)
            putExtra(EXTRA_PROGRAM_TITLE, programTitle)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val reminderId = intent.getLongExtra(ProgramReminderScheduler.EXTRA_REMINDER_ID, 0L)
        val channelName = intent.getStringExtra(ProgramReminderScheduler.EXTRA_CHANNEL_NAME).orEmpty()
        val programTitle = intent.getStringExtra(ProgramReminderScheduler.EXTRA_PROGRAM_TITLE).orEmpty()
        if (programTitle.isBlank()) return

        ProgramReminderScheduler.ensureNotificationChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, ProgramReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cat_tv)
            .setContentTitle(
                context.getString(R.string.reminder_notif_title, programTitle),
            )
            .setContentText(
                context.getString(R.string.reminder_notif_body, channelName),
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(
            (reminderId and 0x7FFFFFFF).toInt().coerceAtLeast(1),
            notification,
        )
    }
}
