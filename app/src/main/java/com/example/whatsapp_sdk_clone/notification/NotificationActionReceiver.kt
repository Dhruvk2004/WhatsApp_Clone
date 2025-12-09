package com.example.whatsapp_sdk_clone.notification

import android.content.*
import android.util.Log
import android.widget.Toast
import com.cometchat.calls.core.*
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.*
import com.cometchat.chat.exceptions.CometChatException
import com.example.whatsapp_sdk_clone.ui.activities.CallActivity
import com.example.whatsapp_sdk_clone.utils.AppConstants

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val sessionId = intent.getStringExtra("SESSION_ID")
        Log.d("CallReceiver", "Received broadcast with action: $action")

        when (action) {
            "ACCEPT_CALL" -> {
                Toast.makeText(context, "Call Accepted", Toast.LENGTH_SHORT).show()
                Log.d("CallReceiver", "User tapped Accept Call")

                if (!CometChat.isInitialized()) {
                    Log.d("CallReceiver", "CometChat not initialized. Initializing now...")
                    initializeCometChat(context)
                } else {
                    Log.d("CallReceiver", "CometChat already initialized")
                }

                Log.d("CallReceiver", "Attempting to accept call with sessionId: $sessionId")

                CometChat.acceptCall(sessionId.toString(), object : CometChat.CallbackListener<Call>() {
                    override fun onSuccess(call: Call?) {
                        Log.d("CallReceiver", "Call accepted successfully. Starting CallActivity")

                        val intent = Intent(context, CallActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            putExtra(AppConstants.SESSION_ID, call?.sessionId)
                            putExtra(AppConstants.CALL_TYPE, "user")
                            putExtra(AppConstants.CALLER_UID, call?.sender?.uid)
                            putExtra(AppConstants.CALLER_NAME, call?.sender?.name)
                            putExtra(AppConstants.IS_CALLER, false)
                            putExtra(AppConstants.CALLER_AVATAR, call?.sender?.avatar)
                            putExtra(AppConstants.IS_VIDEO_CALL, call?.type == CometChatConstants.CALL_TYPE_VIDEO)
                        }

                        Log.d("CallReceiver", "Starting CallActivity with session ID: ${call?.sessionId}")
                        context.startActivity(intent)
                    }

                    override fun onError(e: CometChatException?) {
                        Log.e("CallReceiver", "Error accepting call: ${e?.message}")
                    }
                })
            }

            "DECLINE_CALL" -> {
                Toast.makeText(context, "Call Declined", Toast.LENGTH_SHORT).show()
                Log.d("CallReceiver", "User tapped Decline Call")

                Log.d("CallReceiver", "Attempting to reject call with sessionId: $sessionId")

                CometChat.rejectCall(
                    sessionId.toString(),
                    CometChatConstants.CALL_STATUS_REJECTED,
                    object : CometChat.CallbackListener<Call>() {
                        override fun onSuccess(call: Call?) {
                            Log.d("CallReceiver", "Call rejected successfully")
                        }

                        override fun onError(e: CometChatException?) {
                            Log.e("CallReceiver", "Error rejecting call: ${e?.message}")
                        }
                    }
                )
            }

            else -> {
                Log.w("CallReceiver", "Unknown action received: $action")
            }
        }
    }

    private fun initializeCometChat(context: Context) {

        val appSettings = AppSettings.AppSettingsBuilder()
            .subscribePresenceForAllUsers()
            .setRegion(AppConstants.REGION)
            .autoEstablishSocketConnection(true)
            .build()

        val callAppSettings = CallAppSettings.CallAppSettingBuilder()
            .setAppId(AppConstants.APP_ID)
            .setRegion(AppConstants.REGION)
            .build()

        CometChat.init(context, AppConstants.APP_ID, appSettings, object : CometChat.CallbackListener<String>() {
            override fun onSuccess(p0: String?) {
                Log.d("Initialization", "Initialization completed successfully")
            }

            override fun onError(p0: CometChatException?) {
                Log.d("Initialization", "Initialization failed with exception: " + p0?.message)
            }
        })

        CometChatCalls.init(context, callAppSettings, object : CometChatCalls.CallbackListener<String>() {
            override fun onSuccess(s: String?) {
                Log.d("Call Initialization", "Call initialization completed successfully")
            }

            override fun onError(e: com.cometchat.calls.exceptions.CometChatException) {
                Log.d("Call Initialization", "Call initialization failed with exception: ${e.message}")
            }
        })
    }
}