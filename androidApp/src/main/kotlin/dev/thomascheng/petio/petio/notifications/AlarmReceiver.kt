package dev.thomascheng.petio.petio.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import dev.thomascheng.petio.petio.MainActivity
import dev.thomascheng.petio.petio.R

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val petName = intent.getStringExtra("pet_name") ?: "Pet"
        val medName = intent.getStringExtra("med_name") ?: intent.getStringExtra("EXTRA_TITLE") ?: "Medication"
        val dosage = intent.getStringExtra("dosage") ?: ""
        val instructions = intent.getStringExtra("instructions") ?: intent.getStringExtra("EXTRA_MESSAGE")
        val medId = intent.getStringExtra("med_id") ?: intent.getStringExtra("EXTRA_ID")

        val channelId = CHANNEL_ID
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Medication Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled medication reminders for pets"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val notificationId = medId?.hashCode() ?: System.currentTimeMillis().toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (!instructions.isNullOrBlank()) {
            "$medName ($dosage) - $instructions"
        } else {
            "$medName ($dosage)"
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Medication Due for $petName 💊")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            notificationManager.notify(notificationId, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted
        }
    }

    companion object {
        const val CHANNEL_ID = "petio_medications"
    }
}
