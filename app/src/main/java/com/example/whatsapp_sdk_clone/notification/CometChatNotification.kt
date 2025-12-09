package com.example.whatsapp_sdk_clone.notification

import android.content.*
import android.net.Uri
import android.os.Bundle
import android.telecom.*
import android.util.Log

object CometChatNotification {

    const val ACCOUNT_ID = "comet_account_id"

    fun registerPhoneAccount(context: Context) {
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        val componentName = ComponentName(context, CallConnectionService::class.java)
        val handle = PhoneAccountHandle(componentName, ACCOUNT_ID)

        val phoneAccount = PhoneAccount.builder(handle, "Whatsapp SDK Clone Call Provider")
            .setCapabilities(PhoneAccount.CAPABILITY_CALL_PROVIDER)
            .setHighlightColor(android.graphics.Color.BLUE)
            .setAddress(Uri.fromParts(PhoneAccount.SCHEME_TEL, "cometchat", null))
            .build()

        telecomManager.registerPhoneAccount(phoneAccount)
        Log.d("CometChatNotification", "PhoneAccount registered")
    }

    fun showIncomingCall(context: Context, callerName: String, callType: String, sessionId: String) {
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        val handle = PhoneAccountHandle(ComponentName(context, CallConnectionService::class.java), ACCOUNT_ID)

        val extras = Bundle().apply {
            putParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS, Uri.fromParts("tel", callerName, null))
            putString("callerName", callerName)
            putString("callType", callType)
            putString("sessionId", sessionId)
        }

        Log.d("CometChatNotification", "Triggering incoming call for $callerName with type $callType")

        telecomManager.addNewIncomingCall(handle, extras)
        Log.d("CometChatNotification", "Incoming call triggered")
    }
}