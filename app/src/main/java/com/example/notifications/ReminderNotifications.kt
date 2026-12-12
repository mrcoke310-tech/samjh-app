package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R

private const val CHANNEL_ID = "samajh_smart_reminders"
private const val CHANNEL_BONUS_72H = "nexora_72h_diamond_bonus"
private const val BONUS_72H_NOTIF_ID = 72001
private const val EXTRA_TITLE = "reminder_title"
private const val EXTRA_NOTES = "reminder_notes"
private const val EXTRA_CATEGORY = "reminder_category"
private const val EXTRA_NOTIFICATION_ID = "reminder_notif_id"
private const val EXTRA_BONUS_AMOUNT = "bonus_diamond_amount"

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Nexora AI Reminder"
        val notes = intent.getStringExtra(EXTRA_NOTES).orEmpty()
        val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "Reminder"
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, System.currentTimeMillis().toInt())

        ReminderScheduler.ensureChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (notes.isNotBlank()) "$category • $notes" else category
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (se: SecurityException) {
            Log.w("ReminderReceiver", "Notification permission missing: ${se.message}")
        }
    }
}

class Bonus72hReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val bonusAmount = intent.getLongExtra(EXTRA_BONUS_AMOUNT, 25L).coerceAtLeast(1L)
        ReminderScheduler.ensureChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            BONUS_72H_NOTIF_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = "Your 72-hour free Diamond chest (+$bonusAmount ◆) is unlocked! Open Nexora AI to claim."
        val notification = NotificationCompat.Builder(context, CHANNEL_BONUS_72H)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Free Diamonds Unlocked ◆")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(BONUS_72H_NOTIF_ID, notification)
        } catch (se: SecurityException) {
            Log.w("Bonus72hReceiver", "Notification permission missing: ${se.message}")
        }
    }
}

object ReminderScheduler {
    private const val BONUS_72H_INTERVAL_MS = 72L * 3600L * 1000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nexora AI Smart Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled bills, study sessions, and personal reminders"
            }
            val bonusChannel = NotificationChannel(
                CHANNEL_BONUS_72H,
                "72-Hour Free Diamond Chest",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts every 72 hours when your free Diamonds chest unlocks"
            }
            manager?.createNotificationChannel(channel)
            manager?.createNotificationChannel(bonusChannel)
        }
    }

    fun scheduleReminder(
        context: Context,
        notificationId: Int,
        title: String,
        notes: String,
        category: String,
        triggerAtMillis: Long
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTES, notes)
            putExtra(EXTRA_CATEGORY, category)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
    }

    fun schedule72hDiamondReminder(
        context: Context,
        lastClaimMillis: Long,
        bonusAmount: Long
    ) {
        if (lastClaimMillis <= 0L) return
        val triggerAt = lastClaimMillis + BONUS_72H_INTERVAL_MS
        if (triggerAt <= System.currentTimeMillis() + 5_000L) return
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, Bonus72hReceiver::class.java).apply {
            putExtra(EXTRA_BONUS_AMOUNT, bonusAmount)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            BONUS_72H_NOTIF_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancelReminder(context: Context, notificationId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
