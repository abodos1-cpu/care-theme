package com.example.data.support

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
import com.example.MainActivity
import com.example.R

/**
 * Fires real Android system notifications on the owner's device whenever new customer
 * 360° vehicle requests or maintenance/support tickets arrive in Firestore.
 * Gracefully checks Android 13+ POST_NOTIFICATIONS permission before posting.
 */
object OwnerSystemNotifier {

    const val CHANNEL_ID = "owner_customer_alerts"
    private const val NOTIFICATION_ID = 44091

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showOwnerInboxNotification(
        context: Context,
        titleAr: String,
        bodyAr: String,
        pendingTotal: Int
    ) {
        if (!canPostNotifications(context)) return
        val appContext = context.applicationContext
        ensureChannel(appContext)

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleAr)
            .setContentText(bodyAr)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyAr))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setNumber(pendingTotal.coerceAtLeast(1))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "تنبيهات طلبات العملاء للمالك",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "إشعارات فورية عند رفع عميل لطلب سيارة 360° أو بلاغ صيانة"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }
}
