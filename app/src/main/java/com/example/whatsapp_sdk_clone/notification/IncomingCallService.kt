package com.example.whatsapp_sdk_clone.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.ui.activities.WebIncomingCallActivity
import com.example.whatsapp_sdk_clone.ui.activities.WebViewCallActivity
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.example.whatsapp_sdk_clone.utils.RingtonePlayer
import kotlin.random.Random

/*
class IncomingCallService : Service() {

    private val channelId = "incoming_calls_webview"
    private var notificationId = Random.nextInt(0, Int.MAX_VALUE)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val senderName = intent?.getStringExtra(AppConstants.CALLER_NAME)
        val senderUid = intent?.getStringExtra(AppConstants.CALLER_UID)
        val sessionId = intent?.getStringExtra(AppConstants.SESSION_ID)
        val callType = intent?.getStringExtra("CALL_TYPE") ?: "Voice"

        createNotificationChannel()

        // Full screen intent
        val fullScreenIntent = Intent(this, WebIncomingCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(AppConstants.CALLER_NAME, senderName)
            putExtra(AppConstants.CALLER_UID, senderUid)
            putExtra(AppConstants.SESSION_ID, sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Accept button
        val acceptIntent = Intent(this, WebViewCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("SESSION_ID", sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }

        val acceptPendingIntent = PendingIntent.getActivity(
            this,
            Random.nextInt(),
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Decline button
        val declineIntent = Intent(this, NotificationWebActionReceiver::class.java).apply {
            action = "DECLINE_CALL"
            putExtra(AppConstants.SESSION_ID, sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            this, 1, declineIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build notification
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.logo)
            .setContentTitle(senderName ?: "Unknown")
            .setContentText("Incoming $callType Call")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(R.drawable.accept_call, "Accept", acceptPendingIntent)
            .addAction(R.drawable.call_disconnect, "Decline", declinePendingIntent)
            .build()

        notification.flags = notification.flags or Notification.FLAG_NO_CLEAR


        // Wake screen
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) {
            val wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "App:IncomingCallWakeLock"
            )
            wakeLock.acquire(3000)
            wakeLock.release()
        }

        // Play ringtone
        RingtonePlayer.play(this)

        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Incoming Calls WebView",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(true)
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    // Stop service and ringtone on accept/decline
    fun stopCall() {
        RingtonePlayer.stop()
        stopForeground(true)
        stopSelf()
    }
}*/

class IncomingCallService : Service() {

    private val channelId = "incoming_calls_webview"
    private var notificationId = Random.nextInt(0, Int.MAX_VALUE)
    private lateinit var notification: Notification

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        // Build a placeholder notification immediately
        notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.logo)
            .setContentTitle("Incoming Call")
            .setContentText("Connecting...")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()

        // Start service in foreground immediately
        startForeground(notificationId, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val senderName = intent?.getStringExtra(AppConstants.CALLER_NAME)
        val senderUid = intent?.getStringExtra(AppConstants.CALLER_UID)
        val sessionId = intent?.getStringExtra(AppConstants.SESSION_ID)
        val callType = intent?.getStringExtra("CALL_TYPE") ?: "Voice"

        // Now update notification with full details
        val fullScreenIntent = Intent(this, WebIncomingCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(AppConstants.CALLER_NAME, senderName)
            putExtra(AppConstants.CALLER_UID, senderUid)
            putExtra(AppConstants.SESSION_ID, sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptIntent = Intent(this, WebViewCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("SESSION_ID", sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }
        val acceptPendingIntent = PendingIntent.getActivity(
            this,
            Random.nextInt(),
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(this, NotificationWebActionReceiver::class.java).apply {
            action = "DECLINE_CALL"
            putExtra(AppConstants.SESSION_ID, sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            this, 1, declineIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build updated notification
        notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.logo)
            .setContentTitle(senderName ?: "Unknown")
            .setContentText("Incoming $callType Call")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(R.drawable.accept_call, "Accept", acceptPendingIntent)
            .addAction(R.drawable.call_disconnect, "Decline", declinePendingIntent)
            .build()

        notification.flags = notification.flags or Notification.FLAG_NO_CLEAR

        // Update the foreground notification
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(notificationId, notification)

        // Wake screen and play ringtone
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) {
            val wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "App:IncomingCallWakeLock"
            )
            wakeLock.acquire(3000)
            wakeLock.release()
        }

        RingtonePlayer.play(this)

        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Incoming Calls WebView",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(true)
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun stopCall() {
        RingtonePlayer.stop()
        stopForeground(true)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
