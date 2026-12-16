package com.example.util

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

object GlassCalcNotificationManager {

  const val CHANNEL_ID = "glasscalc_default"
  private const val NOTIFICATION_ID_CONFIRM = 1001
  private const val NOTIFICATION_ID_EXPORT = 1002

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
          ).apply {
            description = context.getString(R.string.notification_channel_desc)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun showConfirmationNotification(context: Context): Boolean {
    return postLocalNotification(
      context = context,
      notificationId = NOTIFICATION_ID_CONFIRM,
      title = context.getString(R.string.notification_enabled_title),
      body = context.getString(R.string.notification_enabled_body),
    )
  }

  fun showExportNotification(context: Context): Boolean {
    return postLocalNotification(
      context = context,
      notificationId = NOTIFICATION_ID_EXPORT,
      title = context.getString(R.string.notification_export_title),
      body = context.getString(R.string.notification_export_body),
    )
  }

  fun cancelNotification(context: Context, notificationId: Int) {
    try {
      NotificationManagerCompat.from(context.applicationContext).cancel(notificationId)
    } catch (_: Exception) {
    }
  }

  fun clearAllNotifications(context: Context) {
    try {
      NotificationManagerCompat.from(context.applicationContext).cancelAll()
    } catch (_: Exception) {
    }
  }

  private fun postLocalNotification(
    context: Context,
    notificationId: Int,
    title: String,
    body: String,
  ): Boolean {
    val appCtx = context.applicationContext
    if (!hasNotificationPermission(appCtx)) return false
    val nmCompat = NotificationManagerCompat.from(appCtx)
    if (!nmCompat.areNotificationsEnabled()) return false

    return try {
      ensureChannel(appCtx)
      val launchIntent =
        Intent(appCtx, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val pendingFlags =
        PendingIntent.FLAG_UPDATE_CURRENT or
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
      val contentIntent = PendingIntent.getActivity(appCtx, notificationId, launchIntent, pendingFlags)

      val notification =
        NotificationCompat.Builder(appCtx, CHANNEL_ID)
          .setSmallIcon(R.drawable.ic_stat_glasscalc)
          .setContentTitle(title)
          .setContentText(body)
          .setPriority(NotificationCompat.PRIORITY_DEFAULT)
          .setAutoCancel(true)
          .setContentIntent(contentIntent)
          .build()

      nmCompat.notify(notificationId, notification)
      true
    } catch (_: SecurityException) {
      false
    } catch (_: Exception) {
      false
    }
  }
}
