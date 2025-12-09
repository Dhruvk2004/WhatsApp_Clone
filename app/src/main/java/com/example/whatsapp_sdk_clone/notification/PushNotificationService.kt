package com.example.whatsapp_sdk_clone.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.graphics.BitmapFactory
import android.os.*
import android.util.Log
import android.widget.RemoteViews
import androidx.annotation.RequiresPermission
import androidx.core.app.*
import com.cometchat.calls.core.*
import com.cometchat.chat.core.*
import com.cometchat.chat.enums.PushPlatforms
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.ui.activities.WebIncomingCallActivity
import com.example.whatsapp_sdk_clone.ui.activities.ChatActivity
import com.example.whatsapp_sdk_clone.ui.activities.WebViewCallActivity
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.example.whatsapp_sdk_clone.utils.RingtonePlayer
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlin.random.Random

class PushNotificationService : FirebaseMessagingService() {

    override fun onCreate() {
        super.onCreate()
        Log.d("PushService1", "onCreate called")
        CometChatNotification.registerPhoneAccount(this)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        Log.d("PushService1", "token received: $token")
        val user = CometChat.getLoggedInUser()
        if (user != null) {
            registerTokenWithCometChat(token)
        } else {
            val prefs = getSharedPreferences("cometchat_push", MODE_PRIVATE)
            prefs.edit().putString("pending_token", token).apply()
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val rawMessage = remoteMessage
        var totalUnreadCount = 0
        
        Log.d("PushService1", "Message Received: ${remoteMessage.data}")
        
        if (remoteMessage.data.isNotEmpty()) {


            try {
                when (remoteMessage.data.get("type")) {
                    "chat" -> {

                        Log.d("PushService1", "Chat message received: ${remoteMessage.data}")
                        if(!isAppInForeground(this)) {
                            if (!CometChat.isInitialized()) {
                                Log.d("PushService1", "CometChat not initialized, initializing now")
                                initializeCometChat()
                            }
                            showMessageNotification(remoteMessage)
                        } else {
                            Log.d("PushService1", "App is in foreground, not showing notification")
                        }
                    }

                    "call" -> {
                        Log.d("PushService1", "Call message received: ${remoteMessage.data}")
                        if (remoteMessage.data.get("callAction") == "initiated") {

                            // This method is used for VOIP Call notification
                            /*val callerName = remoteMessage.data.get("senderName")
                            val callType = remoteMessage.data.get("body")
                            val sessionId = remoteMessage.data.get("sessionId")

                            if (!isAppInForeground(this)){
                                if (!CometChat.isInitialized()) {
                                    initializeCometChat()
                                }
                                CometChatNotification.showIncomingCall(this,
                                    callerName.toString(),
                                    callType.toString(),
                                    sessionId.toString()
                                )
                            } else {
                                Log.d("PushService1", "App is in foreground, not showing call notification")
                            }*/

                            //This method is used for custom call notification
                            if (!isAppInForeground(this)){
                                handleIncomingCallWebViewFullScreen(remoteMessage)
                            } else {
                                Log.d("PushService1", "App is in foreground, not showing custom call notification")
                            }
                        }
                    }
                }

            } catch (e: Exception) {
                Log.e("PushService1", "Error handling push", e)
            }
        }
    }

    private fun initializeCometChat() {
        val appSettings = AppSettings.AppSettingsBuilder()
            .subscribePresenceForAllUsers()
            .setRegion(AppConstants.REGION)
            .autoEstablishSocketConnection(true)
            .build()

        CometChat.init(this, AppConstants.APP_ID, appSettings, object : CometChat.CallbackListener<String>() {
            override fun onSuccess(p0: String?) {
                Log.d("Initialization", "CometChat Initialization successful")

                // ✅ Ensure this is posted to the Main Thread
                Handler(Looper.getMainLooper()).post {
                    val callAppSettings = CallAppSettings.CallAppSettingBuilder()
                        .setAppId(AppConstants.APP_ID)
                        .setRegion(AppConstants.REGION)
                        .build()

                    CometChatCalls.init(this@PushNotificationService, callAppSettings, object : CometChatCalls.CallbackListener<String>() {
                        override fun onSuccess(s: String?) {
                            Log.d("Call Initialization", "Call initialization completed successfully")
                        }

                        override fun onError(e: com.cometchat.calls.exceptions.CometChatException) {
                            Log.d("Call Initialization", "Call initialization failed: ${e.message}")
                        }
                    })
                }
            }

            override fun onError(p0: CometChatException?) {
                Log.d("Initialization", "CometChat Initialization failed: ${p0?.message}")
            }
        })
    }

    private fun showMessageNotification(data: RemoteMessage) {
        val senderName = data.data.get("senderName") ?: "Unknown"
        val message = "You have a new message"
        val senderUid = data.data.get("sender") ?: return

        Log.d("PushService1", "showMessageNotification invoked with senderUid: $senderUid, senderName: $senderName")
        CometChat.getUser(senderUid, object : CometChat.CallbackListener<User>() {
            @SuppressLint("RemoteViewLayout")
            override fun onSuccess(user: User?) {
                val avatarUrl = user?.avatar ?: ""

                Thread {
                    val bitmap = try {
                        val input = java.net.URL(avatarUrl).openStream()
                        BitmapFactory.decodeStream(input)
                    } catch (e: Exception) {
                        BitmapFactory.decodeResource(resources, R.drawable.profile)
                    }

                    val notificationId = Random.nextInt()

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val channel = NotificationChannel(
                            AppConstants.channel_id,
                            AppConstants.channel_name,
                            NotificationManager.IMPORTANCE_HIGH
                        )
                        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
                    }

                    // Inflate custom layout
                    val remoteViews = RemoteViews(packageName, R.layout.custom_chat_notification)
                    remoteViews.setTextViewText(R.id.senderName, senderName)
                    remoteViews.setTextViewText(R.id.messageText, message)
                    remoteViews.setImageViewBitmap(R.id.image_avatar, bitmap)
                    
                    val intent = Intent(this@PushNotificationService, ChatActivity::class.java)
                    intent.putExtra(AppConstants.SENDER_UID, senderUid)
                    intent.putExtra(AppConstants.SENDER_NAME, senderName)
                    intent.putExtra(AppConstants.SENDER_AVATAR, avatarUrl)

                    val pendingIntent = PendingIntent.getActivity(
                        this@PushNotificationService,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    )

                    Log.d("PushService1", "Building notification with senderName: $senderName, message: $message")
                    val notification = NotificationCompat.Builder(this@PushNotificationService, AppConstants.channel_id)
                        .setSmallIcon(R.drawable.logo)
                        .setColor(resources.getColor(R.color.std_green, null))
                        .setColorized(true)
                        .setContent(remoteViews)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .build()

                    getSystemService(NotificationManager::class.java)
                        .notify(notificationId, notification)
                }.start()
            }

            override fun onError(e: CometChatException?) {
                Log.e("PushService1", "Failed to get user for avatar: ${e?.message}")
            }
        })
    }


    //Native custom call notification implementation
    private fun handleIncomingCall(data: RemoteMessage) {
        Log.d("IncomingCall", "handleIncomingCall invoked with data: ${data.data}")

        val senderName = data.data["senderName"]
        val senderUid = data.data["sender"]
        val callType = data.data["callType"]

        Log.d("IncomingCall", "Sender UID: $senderUid, Sender Name: $senderName, Call Type: $callType")

        if (senderUid != null) {
            Log.d("IncomingCall", "Fetching user from CometChat...")

            CometChat.getUser(senderUid, object : CometChat.CallbackListener<User>() {
                @SuppressLint("RemoteViewLayout", "MissingPermission")
                override fun onSuccess(user: User?) {
                    Log.d("IncomingCall", "User fetch success: ${user?.uid}, avatar: ${user?.avatar}")

                    val avatarUrl = user?.avatar ?: ""

                    Thread {
                        val bitmap = try {
                            Log.d("IncomingCall", "Attempting to download avatar image from $avatarUrl")
                            val input = java.net.URL(avatarUrl).openStream()
                            BitmapFactory.decodeStream(input)
                        } catch (e: Exception) {
                            Log.e("IncomingCall", "Avatar download failed, using fallback image. Error: ${e.message}")
                            BitmapFactory.decodeResource(resources, R.drawable.profile)
                        }

                        val channelId = "incoming_calls"
                        val notificationId = Random.nextInt(0, Int.MAX_VALUE)

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            Log.d("IncomingCall", "Creating notification channel for incoming_calls")
                            val channel = NotificationChannel(
                                channelId,
                                "Incoming Calls",
                                NotificationManager.IMPORTANCE_HIGH
                            )
                            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
                        }

                        Log.d("IncomingCall", "Inflating custom call notification layout")
                        val remoteViews = RemoteViews(packageName, R.layout.custom_call_notification)
                        remoteViews.setTextViewText(R.id.callerName, senderName ?: "Unknown")
                        remoteViews.setTextViewText(R.id.callType, "Incoming ${callType ?: "Voice"} Call")
                        remoteViews.setImageViewBitmap(R.id.avatar, bitmap)

                        // Accept action
                        Log.d("IncomingCall", "Setting up Accept button action")
                        val acceptIntent = Intent(this@PushNotificationService, NotificationActionReceiver::class.java).apply {
                            action = "ACCEPT_CALL"
                            putExtra("SESSION_ID", data.data["sessionId"])
                        }
                        val acceptPendingIntent = PendingIntent.getBroadcast(
                            this@PushNotificationService,
                            0,
                            acceptIntent,
                            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                        )
                        remoteViews.setOnClickPendingIntent(R.id.acceptButton, acceptPendingIntent)

                        // Decline action
                        Log.d("IncomingCall", "Setting up Decline button action")
                        val declineIntent = Intent(this@PushNotificationService, NotificationActionReceiver::class.java).apply {
                            action = "DECLINE_CALL"
                            putExtra("SESSION_ID", data.data["sessionId"])
                        }
                        val declinePendingIntent = PendingIntent.getBroadcast(
                            this@PushNotificationService,
                            1,
                            declineIntent,
                            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                        )
                        remoteViews.setOnClickPendingIntent(R.id.declineButton, declinePendingIntent)

                        Log.d("IncomingCall", "Building notification")

                        val notification: Notification = if (data.data.get("callAction") == "initiated") {
                            NotificationCompat.Builder(this@PushNotificationService, channelId)
                                .setSmallIcon(R.drawable.logo)
                                .setCustomContentView(remoteViews)
                                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                                .setPriority(NotificationCompat.PRIORITY_HIGH)
                                .setAutoCancel(true)
                                .build()
                        } else {
                            NotificationCompat.Builder(this@PushNotificationService, channelId)
                                .setSmallIcon(R.drawable.logo)
                                .setContentTitle("Incoming Call")
                                .setContentText("Audio call from $senderName")
                                .setPriority(NotificationCompat.PRIORITY_HIGH)
                                .setAutoCancel(true)
                                .build()
                        }

                        Log.d("IncomingCall", "Dispatching notification with ID: $notificationId")
                        NotificationManagerCompat.from(this@PushNotificationService).notify(notificationId, notification)
                    }.start()
                }

                override fun onError(e: CometChatException?) {
                    Log.e("IncomingCall", "Failed to fetch user info from CometChat: ${e?.message}")
                }
            })
        } else {
            Log.e("IncomingCall", "senderUid is null, skipping notification")
        }
    }

    //WebView based custom call notification implementation with remoteviews pending intent
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun handleIncomingCallWebView(data: RemoteMessage) {
        Log.d("IncomingCallWebView", "handleIncomingCallWebView invoked with data: ${data.data}")

        val senderName = data.data["senderName"]
        val senderUid = data.data["sender"]
        val callType = data.data["callType"]
        val sessionId = data.data["sessionId"]

        Log.d("IncomingCallWebView", "Parsed data - Sender: $senderName, UID: $senderUid, CallType: $callType, SessionID: $sessionId")

        if (senderUid.isNullOrEmpty() || sessionId.isNullOrEmpty()) {
            Log.e("IncomingCallWebView", "Sender UID or Session ID is missing. Aborting notification.")
            return
        }

        val channelId = "incoming_calls_webview"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d("IncomingCallWebView", "Creating notification channel: $channelId")
            val channel = NotificationChannel(
                channelId,
                "Incoming Calls WebView",
                NotificationManager.IMPORTANCE_HIGH
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notificationId = Random.nextInt(0, Int.MAX_VALUE)
        Log.d("IncomingCallWebView", "Generated notification ID: $notificationId")

        // Accept button -> BroadcastReceiver
        Log.d("IncomingCallWebView", "Setting up Accept button intent")
        val acceptIntent = Intent(this, NotificationWebActionReceiver::class.java).apply {
            action = "ACCEPT_CALL"
            putExtra("SESSION_ID", sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }
        val acceptPendingIntent = PendingIntent.getBroadcast(
            this,
            0,
            acceptIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Decline button -> BroadcastReceiver
        Log.d("IncomingCallWebView", "Setting up Decline button intent")
        val declineIntent = Intent(this, NotificationWebActionReceiver::class.java).apply {
            action = "DECLINE_CALL"
            putExtra("NOTIFICATION_ID", notificationId)
            putExtra("SESSION_ID", sessionId)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            this,
            1,
            declineIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        //Delete notification intent
        val deleteIntent = Intent(this, NotificationWebActionReceiver::class.java).apply {
            action = "DISMISS_CALL"
            putExtra("NOTIFICATION_ID", notificationId)
            putExtra("SESSION_ID", sessionId)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            this, 2, deleteIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Build remote views
        Log.d("IncomingCallWebView", "Building custom notification layout")
        val remoteViews = RemoteViews(packageName, R.layout.custom_call_notification)
        remoteViews.setTextViewText(R.id.callerName, senderName ?: "Unknown")
        remoteViews.setTextViewText(R.id.callType, "Incoming ${callType ?: "Voice"} Call")
        remoteViews.setOnClickPendingIntent(R.id.acceptButton, acceptPendingIntent)
        remoteViews.setOnClickPendingIntent(R.id.declineButton, declinePendingIntent)

        // Wake the screen if it is off
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) { // screen is off
            val wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "WhatsAppClone:IncomingCallWakeLock"
            )
            wakeLock.acquire(3000) // wake screen for 3 seconds
            wakeLock.release()
        }

        // Build and show notification
        Log.d("IncomingCallWebView", "Building and dispatching notification")
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.logo)
            .setCustomContentView(remoteViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOngoing(true)
            .setDeleteIntent(deletePendingIntent)
            .build()

        NotificationManagerCompat.from(this).notify(notificationId, notification)
        Log.d("IncomingCallWebView", "WebView notification dispatched with ID: $notificationId")

        RingtonePlayer.play(this)
    }


    // WebView based custom call notification implementation with full screen pending intent
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun handleIncomingCallWebViewFullScreen(data: RemoteMessage) {
        val senderName = data.data["senderName"]
        val senderUid = data.data["sender"]
        val callType = data.data["callType"]
        val sessionId = data.data["sessionId"] ?: return

        val channelId = "incoming_calls_webview"
        val notificationId = Random.nextInt(0, Int.MAX_VALUE)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            //Create a Notification channel
            val channel = NotificationChannel(
                channelId,
                "Incoming Calls WebView",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(true)
            }
           // getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

            val nm = getSystemService(NotificationManager::class.java)
            nm.deleteNotificationChannel(channelId) // force recreation with correct importance
            nm.createNotificationChannel(channel)
        }

        // Full screen intent
        val fullScreenIntent = Intent(this, WebIncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("SESSION_ID", sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }

        val acceptPendingIntent = PendingIntent.getActivity(
            this,
            Random.nextInt(),
            acceptIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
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

        // Delete intent when user dismisses notification
        val deleteIntent = Intent(this, NotificationWebActionReceiver::class.java).apply {
            action = "DISMISS_CALL"
            putExtra(AppConstants.SESSION_ID, sessionId)
            putExtra("NOTIFICATION_ID", notificationId)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            this, 2, deleteIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Wake screen
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) {
            val wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "App:IncomingCallWakeLock"
            )
            wakeLock.acquire(3000)
            wakeLock.release()
        }

        // Build notification
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.logo)
            .setContentTitle(senderName ?: "Unknown")
            .setContentText("Incoming ${callType ?: "Voice"} Call")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            //.setOnlyAlertOnce(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setDeleteIntent(deletePendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // <-- important
            .addAction(R.drawable.accept_call, "Accept", acceptPendingIntent)
            .addAction(R.drawable.call_disconnect, "Decline", declinePendingIntent)
            .build()

        notification.flags = Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
        NotificationManagerCompat.from(this).notify(notificationId, notification)
        RingtonePlayer.play(this)
    }

    // Notification from a foreground service for incoming call (Not Working properly)
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun handleIncomingCallService(data: RemoteMessage) {
        val senderName = data.data["senderName"]
        val senderUid = data.data["sender"]
        val callType = data.data["callType"]
        val sessionId = data.data["sessionId"] ?: return

        // Start IncomingCallService
        val intent = Intent(this, IncomingCallService::class.java).apply {
            putExtra(AppConstants.CALLER_NAME, senderName)
            putExtra(AppConstants.CALLER_UID, senderUid)
            putExtra(AppConstants.SESSION_ID, sessionId)
            putExtra("CALL_TYPE", callType)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    //Notification using the Helper callStyle object
    //Have to be done later
    //Check the Doc link send to Hritika on 30th May 2025

    private fun registerTokenWithCometChat(token: String) {
        CometChatNotifications.registerPushToken(
            token,
            PushPlatforms.FCM_ANDROID,
            AppConstants.fcm_provider,
            object : CometChat.CallbackListener<String>() {
                override fun onSuccess(s: String?) {
                    Log.d("Push_service", "Token registered: $s")
                }

                override fun onError(e: CometChatException?) {
                    Log.e("Push_service", "Registration failed: ${e?.message}")
                }
            }
        )
    }

    fun isAppInForeground(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val appProcesses = activityManager.runningAppProcesses ?: return false

        val packageName = context.packageName
        for (appProcess in appProcesses) {
            if (appProcess.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                appProcess.processName == packageName) {
                return true
            }
        }
        return false
    }
}