package com.learnloop.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class ReminderScheduler(private val context: Context) {
    private val preferences = context.getSharedPreferences("learnloop", Context.MODE_PRIVATE)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleAll() {
        schedule("konsisten", preferences.getString("consistent_time", "21:00") ?: "21:00")
        listOf(
            "pagi" to "12:00",
            "siang" to "18:00",
            "malam" to "23:59"
        ).forEach { (session, time) ->
            if (preferences.getBoolean("session_$session", true)) {
                schedule(session, time)
            } else {
                cancel(session)
            }
        }
    }

    fun scheduleNext(id: String) {
        if (id == "konsisten" || preferences.getBoolean("session_$id", true)) {
            val time = when (id) {
                "pagi" -> "12:00"
                "siang" -> "18:00"
                "malam" -> "23:59"
                else -> preferences.getString("consistent_time", "21:00") ?: "21:00"
            }
            schedule(id, time)
        }
    }

    private fun schedule(id: String, time: String) {
        val parsed = LocalTime.parse(time, DateTimeFormatter.ofPattern("HH:mm"))
        var next = ZonedDateTime.now()
            .withHour(parsed.hour)
            .withMinute(parsed.minute)
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(ZonedDateTime.now())) next = next.plusDays(1)

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            next.toInstant().toEpochMilli(),
            alarmIntent(id)
        )
    }

    private fun cancel(id: String) {
        alarmManager.cancel(alarmIntent(id))
    }

    private fun alarmIntent(id: String): PendingIntent {
        val intent = Intent(context, CheckpointReminderReceiver::class.java)
            .setAction("com.learnloop.app.REMINDER.$id")
            .putExtra(CheckpointReminderReceiver.EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            context,
            requestCode(id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCode(id: String): Int = when (id) {
        "konsisten" -> 100
        "pagi" -> 101
        "siang" -> 102
        else -> 103
    }
}

class CheckpointReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_ID) ?: return
        ReminderScheduler(context).scheduleNext(id)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        val channelId = "learnloop_session_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId) == null
        ) {
            manager.createNotificationChannel(
                android.app.NotificationChannel(
                    channelId,
                    "Pengingat sesi LearnLoop",
                    android.app.NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Pengingat refleksi saat sesi pagi, siang, dan malam berakhir."
                }
            )
        }

        val session = id.takeIf { it != "konsisten" }
        val title = when (session) {
            "pagi" -> "Checkpoint pagi"
            "siang" -> "Checkpoint siang"
            "malam" -> "Checkpoint malam"
            else -> "Waktunya refleksi"
        }
        val message = if (session == null) {
            "Apa satu hal kecil yang membuatmu lebih baik hari ini?"
        } else {
            "Apa yang sudah kamu lakukan di sesi $session? Catat pencapaianmu."
        }
        val openApp = PendingIntent.getActivity(
            context,
            id.hashCode(),
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_input_add, "Catat sekarang", openApp)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
        } catch (error: SecurityException) {
            Log.w("LearnLoop", "Notification permission was revoked before the reminder was shown.", error)
        }
    }

    companion object {
        const val EXTRA_ID = "learnloop.reminder_id"
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler(context).scheduleAll()
        }
    }
}
