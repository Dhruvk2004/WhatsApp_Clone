package com.example.whatsapp_sdk_clone.ui.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.RingtonePlayer
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.squareup.picasso.Picasso
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException

class WebIncomingCallActivity : AppCompatActivity() {

    companion object {
        var instance: WebIncomingCallActivity? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        instance = this
        setContentView(R.layout.activity_incoming_call)

        // Edge-to-edge padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Cancel notification if present
        val notificationId = intent.getIntExtra("NOTIFICATION_ID", -1)
        if (notificationId != -1) {
            NotificationManagerCompat.from(this).cancel(notificationId)
        }

        // Get call info
        val callerName = intent.getStringExtra(AppConstants.CALLER_NAME)
        val callerUid = intent.getStringExtra(AppConstants.CALLER_UID)
        val sessionId = intent.getStringExtra(AppConstants.SESSION_ID)
        val avatarUrl = intent.getStringExtra(AppConstants.CALLER_AVATAR)

        // Display caller info
        findViewById<TextView>(R.id.username_txt).text = callerName ?: "Unknown User"
        val avatarImageView = findViewById<ImageView>(R.id.profile_image)
        if (!avatarUrl.isNullOrEmpty()) {
            Picasso.get().load(avatarUrl).placeholder(R.drawable.profile).error(R.drawable.profile)
                .into(avatarImageView)
        } else avatarImageView.setImageResource(R.drawable.profile)

        // Accept button
        findViewById<ImageView>(R.id.accept_call_btn).setOnClickListener {
            RingtonePlayer.stop()
            sessionId?.let { sid ->
                val intent = Intent(this, WebViewCallActivity::class.java).apply {
                    putExtra(AppConstants.SESSION_ID, sid)
                    putExtra(AppConstants.CALLER_UID, callerUid)
                    putExtra(AppConstants.CALLER_NAME, callerName)
                    putExtra(AppConstants.CALLER_AVATAR, avatarUrl)
                }
                startActivity(intent)
                finish() // close this activity
            }
        }

        // Reject / End button
        findViewById<ImageView>(R.id.end_call_btn).setOnClickListener {
            RingtonePlayer.stop()
            sessionId?.let { sid -> rejectCall(sid) }
            finish() // close this activity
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
                Log.e("IncomingCallActivity", "Failed to reject call: ${e.message}")
            }

            override fun onResponse(call: Call, response: Response) {
                Log.d("IncomingCallActivity", "Call rejected. Response code: ${response.code}")
                response.close()
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }
}