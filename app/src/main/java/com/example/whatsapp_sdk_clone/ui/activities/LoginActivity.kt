package com.example.whatsapp_sdk_clone.ui.activities

import android.Manifest
import android.content.ContentValues.TAG
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.*
import com.cometchat.chat.core.*
import com.cometchat.chat.enums.PushPlatforms
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.google.android.material.textfield.TextInputEditText

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        if(CometChat.getLoggedInUser() != null){
            val Intent = Intent(this,HomeActivity::class.java)
            startActivity(Intent)
            finish()
        }

        findViewById<AppCompatButton>(R.id.login_btn).setOnClickListener {
            val UID: String = findViewById<TextInputEditText>(R.id.usernametext).text.toString().trim() // Replace with the UID of the user to login
            if (CometChat.getLoggedInUser() == null) {
                CometChat.login(
                    UID,
                    AppConstants.AUTH_KEY,
                    object : CometChat.CallbackListener<User>() {
                        override fun onSuccess(p0: User?) {

                        if (ContextCompat.checkSelfPermission(this@LoginActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            ActivityCompat.requestPermissions(this@LoginActivity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
                        }

                            val prefs = getSharedPreferences("cometchat_push", MODE_PRIVATE)
                            val token = prefs.getString("pending_token", null)

                            Log.d("FCM_Manual", "FCM Token: $token")

                            if (!token.isNullOrEmpty()) {
                                CometChatNotifications.registerPushToken(
                                    token,
                                    PushPlatforms.FCM_ANDROID,
                                    AppConstants.fcm_provider,
                                    object : CometChat.CallbackListener<String>() {
                                        override fun onSuccess(s: String?) {
                                            Log.d("Push_service", "Token registered: $s")
                                            prefs.edit().remove("pending_token").apply()
                                        }

                                        override fun onError(e: CometChatException?) {
                                            Log.e("Push", "Error: ${e?.message}")
                                        }
                                    }
                                )
                            }

                            Log.d(TAG, "Login Successful : " + p0?.toString())
                            Toast.makeText(this@LoginActivity,"Logged In Successful",Toast.LENGTH_SHORT).show()
                            val Intent = Intent(this@LoginActivity,HomeActivity::class.java)
                            startActivity(Intent)
                            finish()
                        }

                        override fun onError(p0: CometChatException?) {
                            Log.d(TAG, "Login failed with exception: " + p0?.message)
                            Toast.makeText(this@LoginActivity,"Invalid User id",Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Log.d("PushPermission", "Notification permission granted")
        } else {
            Log.w("PushPermission", "Notification permission denied")
        }
    }
}