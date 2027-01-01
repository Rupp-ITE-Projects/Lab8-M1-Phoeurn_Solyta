package com.example.hooligan.notifications

import android.Manifest
import android.annotation.SuppressLint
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
import com.example.hooligan.Expense
import com.example.hooligan.MainActivity
import com.example.hooligan.R

object NotificationHelper {

    const val CHANNEL_BUDGET_WARNING = "budget_warning_channel"
    const val CHANNEL_FCM_PUSH = "fcm_push_channel"
    const val EXTRA_OPEN_DASHBOARD = "com.example.hooligan.EXTRA_OPEN_DASHBOARD"

    private const val BUDGET_WARNING_NOTIFICATION_ID = 1001
    private const val FCM_PUSH_NOTIFICATION_ID_BASE = 2000

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val budgetChannel = NotificationChannel(
            CHANNEL_BUDGET_WARNING,
            context.getString(R.string.notif_channel_budget_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_budget_desc)
        }

        val fcmChannel = NotificationChannel(
            CHANNEL_FCM_PUSH,
            context.getString(R.string.notif_channel_fcm_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_fcm_desc)
        }

        manager.createNotificationChannel(budgetChannel)
        manager.createNotificationChannel(fcmChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun buildBudgetWarningBody(expense: Expense): String {
        val remark = expense.remark?.trim()
        return if (!remark.isNullOrEmpty()) {
            "${expense.category}: $remark"
        } else {
            expense.category
        }
    }

    private fun createDashboardPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DASHBOARD, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    fun showBudgetWarningNotification(context: Context, expense: Expense) {
        if (!hasNotificationPermission(context)) return

        createNotificationChannels(context)
        val openDashboardIntent = createDashboardPendingIntent(context, BUDGET_WARNING_NOTIFICATION_ID)
        val body = buildBudgetWarningBody(expense)

        // D14 choice: notification with action button
        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET_WARNING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_budget_warning_title))
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openDashboardIntent)
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.notif_action_open_dashboard),
                openDashboardIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(BUDGET_WARNING_NOTIFICATION_ID, notification)
    }

    @SuppressLint("MissingPermission")
    fun showPushNotification(context: Context, title: String, body: String) {
        if (!hasNotificationPermission(context)) return

        createNotificationChannels(context)
        val notificationId = FCM_PUSH_NOTIFICATION_ID_BASE + (System.currentTimeMillis() % 1000).toInt()
        val openDashboardIntent = createDashboardPendingIntent(context, notificationId)

        val notification = NotificationCompat.Builder(context, CHANNEL_FCM_PUSH)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openDashboardIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
