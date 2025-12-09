package com.example.whatsapp_sdk_clone.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.whatsapp_sdk_clone.ui.activities.WebViewCallActivity
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.example.whatsapp_sdk_clone.utils.RingtonePlayer
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException

class NotificationWebActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        var action = intent.action
        val sessionId = intent.getStringExtra(AppConstants.SESSION_ID)
        val notificationId = intent.getIntExtra("NOTIFICATION_ID", -1)

        Log.d("NotificationReceiver", "Received action: $action for session ID: $sessionId")

        // Dismiss notification if present
        if (notificationId != -1) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(notificationId)
            Log.d("NotificationReceiver", "Notification dismissed for ID: $notificationId")
        }

        if (sessionId.isNullOrEmpty()) {
            Log.e("NotificationReceiver", "Session ID is null or empty. Ignoring action.")
            return
        }

        when (action) {
            "ACCEPT_CALL" -> {
                RingtonePlayer.stop()
                // Open WebView activity as before
                val jsAction = "acceptCall('$sessionId')"
                val activityIntent = Intent(context, WebViewCallActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra("JS_ACTION", jsAction)
                    putExtra("SESSION_ID", sessionId)
                }
                context.startActivity(activityIntent)
            }

            /*"ACCEPT_CALL" -> {
                RingtonePlayer.stop()

                Log.d("NotificationReceiver", "Accepting call with session ID: $sessionId")
                // Start foreground service with ongoing call notification
                val serviceIntent = Intent(context, CallService::class.java).apply {
                    action = CallService.ACTION_START_CALL
                    putExtra("SESSION_ID", sessionId)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }*/

            "DECLINE_CALL" -> {
                RingtonePlayer.stop()
                rejectCall(sessionId)
            }

            "DISMISS_CALL" -> {
                RingtonePlayer.stop()
                rejectCall(sessionId)
            }

            else -> {
                Log.w("NotificationReceiver", "Unknown action received: $action")
            }
        }
    }

    private fun rejectCall(sessionId: String) {
        val client = OkHttpClient()

        val url = "https://27605552540a28b4.apiclient-in.cometchat.io/v3.0/calls/$sessionId"

        val jsonMediaType = "application/json; charset=utf-8".toMediaType()
        val body = """{"status":"rejected"}""".toRequestBody(jsonMediaType)

        val request = Request.Builder()
            .url(url)
            .put(body)
            .addHeader("accept", "application/json")
            .addHeader("appid", "27605552540a28b4")
            .addHeader("authtoken", "u1_17591334617a2f662b4d4f5dec166a4cb1a8efc4")
            .addHeader("content-type", "application/json")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("NotificationReceiver", "Failed to reject call: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                Log.d("NotificationReceiver", "Call rejected. Response code: ${response.code}")
                Log.d("NotificationReceiver", "Response body: ${response.body?.string()}")
                response.close()
            }
        })
    }
}
