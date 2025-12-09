package com.example.whatsapp_sdk_clone.notification

import android.net.Uri
import android.telecom.*
import android.util.Log

class CallConnectionService : ConnectionService() {

    override fun onCreateIncomingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle,
        request: ConnectionRequest
    ): Connection {
        val callerUri = request.address
        val callerName = callerUri?.schemeSpecificPart ?: "Unknown"
        val call_type = request.extras?.getString("callType")
        val sessionId = request.extras?.getString("sessionId")
        var callType = ""

        if (call_type == "AUDIO CALL"){
            callType = "Audio"
        } else if (call_type == "VIDEO CALL") {
            callType = "Video"
        }

        Log.d("CallConnectionService1", "onCreateIncomingConnection called")

        val connection = CallConnection(this,sessionId.toString())
        connection.setCallerDisplayName(callerName, TelecomManager.PRESENTATION_ALLOWED)
        connection.setAddress(Uri.parse("cometchat:$callType"), TelecomManager.PRESENTATION_ALLOWED)
        connection.setInitializing()
        connection.setRinging()
        connection.setActive()
        return connection
    }
}