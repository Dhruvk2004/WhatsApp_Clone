package com.example.whatsapp_sdk_clone.ui.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.*
import com.cometchat.calls.core.*
import com.cometchat.calls.exceptions.CometChatException
import com.cometchat.chat.core.AppSettings
import com.cometchat.chat.core.CometChat
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.notification.CometChatNotification
import com.example.whatsapp_sdk_clone.utils.AppConstants

class StartActivity : AppCompatActivity() {

    lateinit var start_btn: AppCompatButton

    companion object {
        private const val NOTIFICATION_PERMISSION_CODE = 101
        private const val PHONE_PERMISSION_CODE = 1001
        private const val SYSTEM_ALERT_WINDOW_REQUEST_CODE = 102
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_start)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

       checkAndRequestAllPermissions()

        val appSettings = AppSettings.AppSettingsBuilder()
            .subscribePresenceForAllUsers()
            .setRegion(AppConstants.REGION)
            .autoEstablishSocketConnection(true)
            .build()

        val callAppSettings = CallAppSettings.CallAppSettingBuilder()
            .setAppId(AppConstants.APP_ID)
            .setRegion(AppConstants.REGION)
            .build()


        CometChat.init(this,
            AppConstants.APP_ID, appSettings, object : CometChat.CallbackListener<String>() {
            override fun onSuccess(p0: String?) {
                Log.d("Initialization", "Initialization completed successfully")
            }

            override fun onError(p0: com.cometchat.chat.exceptions.CometChatException?) {
                Log.d("Initialization", "Initialization failed with exception: " + p0?.message)
            }
        })

        CometChatCalls.init(this, callAppSettings, object : CometChatCalls.CallbackListener<String>() {
            override fun onSuccess(s: String?) {
                Log.d("Call Initialization", "Call initialization completed successfully")
            }

            override fun onError(e: CometChatException) {
                Log.d("Call Initialization", "Call initialization failed with exception: ${e.message}")
            }
        })

        start_btn = findViewById(R.id.start_btn)
        val user = CometChat.getLoggedInUser()

        if (user != null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        } else {
            start_btn.setOnClickListener {
                val intent = Intent(this, LoginActivity::class.java)
                startActivity(intent)
                finish()
            }
        }
    }

    private fun checkAndRequestAllPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_CODE
            )
        } else {
            checkPhonePermissions()
        }
    }

    private fun checkPhonePermissions() {
        val requiredPermissions = arrayOf(
            Manifest.permission.READ_PHONE_NUMBERS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE,
        )

        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missingPermissions.toTypedArray(), PHONE_PERMISSION_CODE)
        } else {
            // The following permission is for display over other apps
           // checkSystemAlertWindowPermission()
            onAllPermissionsGranted()
        }
    }

    //User for display over other apps permission
    private fun checkSystemAlertWindowPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, SYSTEM_ALERT_WINDOW_REQUEST_CODE)
        } else {
            onAllPermissionsGranted()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            NOTIFICATION_PERMISSION_CODE -> {
                // After this, now request phone permissions
                checkPhonePermissions()
            }
            /*PHONE_PERMISSION_CODE -> {
                if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                    checkSystemAlertWindowPermission()
                } else {
                    Toast.makeText(this, "Phone permissions are required", Toast.LENGTH_SHORT).show()
                }
            }*/
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == SYSTEM_ALERT_WINDOW_REQUEST_CODE) {
            if (Settings.canDrawOverlays(this)) {
                onAllPermissionsGranted()
            } else {
                Toast.makeText(this, "Display over apps permission required", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun onAllPermissionsGranted() {
        CometChatNotification.registerPhoneAccount(this)
    }

}