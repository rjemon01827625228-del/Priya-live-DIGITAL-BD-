package com.erlive.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.firebase.FirebaseServiceBridge
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class PriyaFirebaseMessagingService : FirebaseMessagingService() {

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    Log.i(TAG, "Refreshed FCM token")
    FirebaseServiceBridge.saveFcmToken(applicationContext, token)
  }

  override fun onMessageReceived(message: RemoteMessage) {
    super.onMessageReceived(message)
    val title = message.notification?.title
      ?: message.data["title"]
      ?: getString(R.string.app_name)
    val body = message.notification?.body
      ?: message.data["body"]
      ?: message.data["message"]
      ?: return

    showLocalNotification(title, body)
  }

  private fun showLocalNotification(title: String, body: String) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
          this,
          Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
      }

      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Priya Live Notifications",
          NotificationManager.IMPORTANCE_DEFAULT
        )
        nm.createNotificationChannel(channel)
      }

      val openIntent = Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      val pendingIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags)

      val notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

      NotificationManagerCompat.from(this)
        .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    } catch (t: Throwable) {
      Log.w(TAG, "Unable to show FCM notification: ${t.message}")
    }
  }

  companion object {
    private const val TAG = "PriyaFcmService"
    private const val CHANNEL_ID = "priya_live_push"
  }
}
