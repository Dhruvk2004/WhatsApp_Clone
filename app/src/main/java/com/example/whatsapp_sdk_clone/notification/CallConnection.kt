package com.example.whatsapp_sdk_clone.notification

import android.content.*
import android.os.*
import android.util.Log
import com.cometchat.calls.core.*
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.*
import com.cometchat.chat.exceptions.CometChatException
import com.example.whatsapp_sdk_clone.ui.activities.CallActivity
import com.example.whatsapp_sdk_clone.utils.AppConstants
import android.telecom.Connection
import android.telecom.DisconnectCause

class CallConnection(private val context: Context,
                     private val sessionId: String) : Connection() {

    override fun onAnswer() {
        super.onAnswer()
        Log.d("CallConnection", "Call answered")

        if (!CometChat.isInitialized()) {
            initializeCometChat()
        }
        CometChat.acceptCall(sessionId, object : CometChat.CallbackListener<Call>() {
            override fun onSuccess(call: Call?) {
                Log.d("IncomingCallActivity", "Call accepted successfully")

                val intent = Intent(context, CallActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(AppConstants.SESSION_ID, call?.sessionId)
                    putExtra(AppConstants.CALL_TYPE, "user")
                    putExtra(AppConstants.CALLER_UID, call?.sender?.uid)
                    putExtra(AppConstants.CALLER_NAME, call?.sender?.name)
                    putExtra(AppConstants.IS_CALLER,false)
                    putExtra(AppConstants.CALLER_AVATAR, call?.sender?.avatar)
                    putExtra(AppConstants.IS_VIDEO_CALL, call?.type == CometChatConstants.CALL_TYPE_VIDEO)
                }

                context.startActivity(intent)

                Handler(Looper.getMainLooper()).postDelayed({
                    setDisconnected(DisconnectCause(DisconnectCause.LOCAL))
                    destroy()
                }, 500)

            }

            override fun onError(p0: CometChatException?) {
                Log.d("IncomingCallActivity", "Error accepting call: ${p0?.message}")
            }
        })
    }



    override fun onDisconnect() {
        super.onDisconnect()
        Log.d("CallConnection", "Call disconnected")
        CometChat.rejectCall(
            sessionId,
            CometChatConstants.CALL_STATUS_REJECTED,
            object : CometChat.CallbackListener<Call>() {

                override fun onSuccess(p0: Call?) {
                    Log.d("CallConnection", "Call rejected successfully")
                }

                override fun onError(p0: CometChatException?) {
                    Log.d("CallConnection", "Error rejecting call: ${p0?.message}")
                }
            })
        setDisconnected(DisconnectCause(DisconnectCause.LOCAL))
        destroy()
    }

    override fun onReject() {
        super.onReject()
        Log.d("CallConnection", "Call rejected")
        CometChat.rejectCall(
            sessionId,
            CometChatConstants.CALL_STATUS_REJECTED,
            object : CometChat.CallbackListener<Call>() {

                override fun onSuccess(p0: Call?) {
                    Log.d("CallConnection", "Call rejected successfully")
                }

                override fun onError(p0: CometChatException?) {
                    Log.d("CallConnection", "Error rejecting call: ${p0?.message}")
                }
            })
        setDisconnected(DisconnectCause(DisconnectCause.REJECTED))
        destroy()
    }

    private fun initializeCometChat() {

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

