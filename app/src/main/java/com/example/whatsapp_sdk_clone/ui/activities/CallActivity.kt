package com.example.whatsapp_sdk_clone.ui.activities

/*  This activity is used to render the call component and used to calling functionality  */

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.RelativeLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.cometchat.calls.constants.CometChatCallsConstants
import com.cometchat.calls.core.CometChatCalls
import com.cometchat.calls.exceptions.CometChatException
import com.cometchat.calls.listeners.CometChatCallsEventsListener
import com.cometchat.calls.model.*
import com.cometchat.chat.core.*
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.AppConstants
import java.util.ArrayList

class CallActivity : AppCompatActivity() {

    private val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.CAMERA
    )

    private fun checkPermissions(): Boolean {
        return REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(this, it) ==
                    PackageManager.PERMISSION_GRANTED
        }


        val user = User()

    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_call)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets

        }

        if (!checkPermissions()) {
            ActivityCompat.requestPermissions(
                this,
                REQUIRED_PERMISSIONS,
                101
            )
        } else {
            val callType = intent.getStringExtra(AppConstants.CALL_TYPE)
            if(callType == AppConstants.USER){
                initializeCallUser()
               // setupCallControls()
            }else if(callType == AppConstants.GROUP){
                initializeCallGroup()
            }

        }

    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                Log.d("CallActivity", "All permissions granted")

                val callType = intent.getStringExtra(AppConstants.CALL_TYPE)
                if(callType == AppConstants.USER){
                    initializeCallUser()
                   // setupCallControls()
                }else if(callType == AppConstants.GROUP){
                    initializeCallGroup()
                }

            } else {
                Log.e("CallActivity", "Permissions denied, closing activity")
                finish()
            }
        }
    }

    private fun initializeCallUser() {
        val sessionId = intent.getStringExtra(AppConstants.SESSION_ID) ?: return
        val isCaller = intent.getBooleanExtra(AppConstants.IS_CALLER, false)
        val isVideoCall = intent.getBooleanExtra(AppConstants.IS_VIDEO_CALL, true)
        val callContainer = findViewById<RelativeLayout>(R.id.call_container)

        val videoSettings = MainVideoContainerSetting()

        videoSettings.setVideoStreamProp(CometChatCallsConstants.ASPECT_RATIO_CONTAIN)
        videoSettings.setMainVideoAspectRatio(CometChatCallsConstants.ASPECT_RATIO_COVER)
        videoSettings.setFullScreenButtonParams(CometChatCallsConstants.POSITION_BOTTOM_LEFT, false)
        videoSettings.setNameLabelParams(CometChatCallsConstants.POSITION_BOTTOM_RIGHT, false, "#333333")
        videoSettings.setZoomButtonParams(CometChatCallsConstants.POSITION_BOTTOM_RIGHT, false)
        //videoSettings.setUserListButtonParams(CometChatCallsConstants.POSITION_BOTTOM_RIGHT, true)

        val callSettings = CometChatCalls.CallSettingsBuilder(this)
            .showSwitchToVideoCallButton(true)
            .setDefaultLayoutEnable(true)
            .setIsAudioOnly(!isVideoCall)
            .showRecordingButton(true)
            .setEventListener(object: CometChatCallsEventsListener{

                override fun onCallEnded() {
                    CometChat.clearActiveCall()
                    CometChatCalls.endSession()
                    Log.d("CallActivity", "Call ended by other user")
                    finish()
                }

                override fun onCallEndButtonPressed() {
                    CometChat.endCall(sessionId, object : CometChat.CallbackListener<Call?>() {
                        override fun onSuccess(call: Call?) {
                            Log.d("CallActivity", "Call ended successfully by user")
                            finish() // Close the CallActivity
                        }

                        override fun onError(p0: com.cometchat.chat.exceptions.CometChatException?) {
                            Log.e("CallActivity", "Error ending call: ${p0?.message}")
                        }
                    })
                }

                override fun onUserJoined(p0: RTCUser?) {
                    Log.d("CallActivity", "User joined: ${p0?.uid}")
                }

                override fun onUserLeft(p0: RTCUser?) {
                    Log.d("CallActivity", "User left: ${p0?.uid}")
                }

                override fun onUserListChanged(p0: ArrayList<RTCUser>?) {
                    Log.d("CallActivity", "User list changed, count: ${p0?.size}")
                }

                override fun onAudioModeChanged(devices: ArrayList<AudioMode>?) {
                    Log.d("CallActivity", "Audio mode changed")
                }

                override fun onCallSwitchedToVideo(p0: CallSwitchRequestInfo?) {
                    Log.d("CallActivity", "Call switched to video")
                }

                override fun onUserMuted(mutedUser: RTCMutedUser?) {
                    //Log.d("CallActivity", "User muted: ${mutedUser.i}, audio: ${mutedUser?.audio}, video: ${mutedUser?.video}")
                }

                override fun onRecordingToggled(p0: RTCRecordingInfo?) {
                    Log.d("CallActivity", "Recording toggled")

                    val recordingStatus = if (p0?.recordingStarted == true) "Started" else "Stopped"
                    Log.d("CallActivity", "Recording $recordingStatus" )

                }

                override fun onError(p0: CometChatException?) {
                    Log.e("CallActivity", "CometChat Calls error: ${p0?.message}")
                }

            })
            .build()

        val authToken = CometChat.getUserAuthToken()

        if (!authToken.isNullOrEmpty()) {
            CometChatCalls.generateToken(
                sessionId,
                authToken,
                object : CometChatCalls.CallbackListener<GenerateToken>() {
                    override fun onSuccess(generateToken: GenerateToken) {
                        val token = generateToken.token
                        Log.d("CallActivity", "Token generated successfully")

                        CometChatCalls.startSession(
                            token,
                            callSettings,
                            callContainer,
                            object : CometChatCalls.CallbackListener<String>() {
                                override fun onSuccess(p0: String?) {
                                    Log.d("CallActivity", "Call session started successfully")
                                }

                                override fun onError(e: CometChatException?) {
                                    Log.e("CallActivity", "Call session error: ${e?.message}")
                                }
                            }
                        )
                    }

                    override fun onError(e: CometChatException) {
                        Log.e("CallActivity", "Failed to generate token: ${e.message}")
                    }
                }
            )
        } else {
            Log.e("CallActivity", "Auth token is null or empty. Cannot generate call token.")
        }
    }

    /*private fun setupCallControls() {
        val btnSpeaker = findViewById<ImageButton>(R.id.btn_speaker)
        val btnMic = findViewById<ImageButton>(R.id.btn_mic)
        val btnEnd = findViewById<ImageButton>(R.id.btn_end)

        var isMicMuted = false
        var isSpeakerOn = false

        btnMic.setOnClickListener {
            isMicMuted = !isMicMuted
            CometChatCalls.muteAudio(isMicMuted)
            btnMic.setImageResource(
                if (isMicMuted) R.drawable.ic_mic_off else R.drawable.ic_audiotrack
            )
        }

        btnSpeaker.setOnClickListener {
            isSpeakerOn = !isSpeakerOn
            val mode = if (isSpeakerOn) CometChatCallsConstants.AUDIO_MODE_SPEAKER else CometChatCallsConstants.AUDIO_MODE_EARPIECE
            CometChatCalls.setAudioMode(mode)
            btnSpeaker.setImageResource(
                if (isSpeakerOn) R.drawable.ic_speaker_on else R.drawable.ic_speaker
            )
        }

        btnEnd.setOnClickListener {
            CometChatCalls.endSession()
            CometChat.clearActiveCall()
            finish()
        }
    }*/


    private fun initializeCallGroup() {
        val sessionId = intent.getStringExtra(AppConstants.SESSION_ID) ?: return
        val isCaller = intent.getBooleanExtra(AppConstants.IS_CALLER, false)
        val isVideoCall = intent.getBooleanExtra(AppConstants.IS_VIDEO_CALL, true)
        val callContainer = findViewById<RelativeLayout>(R.id.call_container)

        val callSettings = CometChatCalls.CallSettingsBuilder(this)
            .setDefaultLayoutEnable(true)
            .setIsAudioOnly(!isVideoCall)
            .showRecordingButton(true)
            .setEventListener(object: CometChatCallsEventsListener{

                override fun onCallEnded() {
                }

                override fun onCallEndButtonPressed() {
                    CometChatCalls.endSession()
                    finish()
                }

                override fun onUserJoined(p0: RTCUser?) {
                    Log.d("CallActivity", "User joined: ${p0?.uid}")
                }

                override fun onUserLeft(p0: RTCUser?) {
                    Log.d("CallActivity", "User left: ${p0?.uid}")
                }

                override fun onUserListChanged(p0: ArrayList<RTCUser>?) {
                    Log.d("CallActivity", "User list changed, count: ${p0?.size}")
                }

                override fun onAudioModeChanged(devices: ArrayList<AudioMode>?) {
                    Log.d("CallActivity", "Audio mode changed")
                }

                override fun onCallSwitchedToVideo(p0: CallSwitchRequestInfo?) {
                    Log.d("CallActivity", "Call switched to video")
                }

                override fun onUserMuted(mutedUser: RTCMutedUser?) {

                }

                override fun onRecordingToggled(p0: RTCRecordingInfo?) {
                    Log.d("CallActivity", "Recording toggled")

                    val recordingStatus = if (p0?.recordingStarted == true) "Started" else "Stopped"
                    Log.d("CallActivity", "Recording $recordingStatus" )

                }


                override fun onError(p0: CometChatException?) {
                    Log.e("CallActivity", "CometChat Calls error: ${p0?.message}")
                }

            })
            .build()

        val authToken = CometChat.getUserAuthToken()

        if (!authToken.isNullOrEmpty()) {
            CometChatCalls.generateToken(
                sessionId,
                authToken,
                object : CometChatCalls.CallbackListener<GenerateToken>() {
                    override fun onSuccess(generateToken: GenerateToken) {
                        val token = generateToken.token
                        Log.d("CallActivity", "Token generated successfully")

                        CometChatCalls.startSession(
                            token,
                            callSettings,
                            callContainer,
                            object : CometChatCalls.CallbackListener<String>() {
                                override fun onSuccess(p0: String?) {
                                    Log.d("CallActivity", "Call session started successfully")
                                }

                                override fun onError(e: CometChatException?) {
                                    Log.e("CallActivity", "Call session error: ${e?.message}")
                                }
                            }
                        )
                    }

                    override fun onError(e: CometChatException) {
                        Log.e("CallActivity", "Failed to generate token: ${e.message}")
                    }
                }
            )
        } else {
            Log.e("CallActivity", "Auth token is null or empty. Cannot generate call token.")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            CometChatCalls.endSession()
        } catch (e: Exception) {
            Log.e("CallActivity", "Error ending session in onDestroy: ${e.message}")
        }
    }

    override fun onPause() {
        super.onPause()
        Log.d("CallActivity", "Activity paused")
    }

    override fun onResume() {
        super.onResume()
        Log.d("CallActivity", "Activity resumed")
    }
}