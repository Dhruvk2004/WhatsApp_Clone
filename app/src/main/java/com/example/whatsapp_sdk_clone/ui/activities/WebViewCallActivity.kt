package com.example.whatsapp_sdk_clone.ui.activities

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.RingtonePlayer

class WebViewCallActivity : AppCompatActivity() {

    private val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.CAMERA
    )
    private val PERMISSION_REQUEST_CODE = 101

    private lateinit var webView: WebView
    private var pendingJsAction: String? = null
    private var pageLoaded = false

    private fun hasPermissions(): Boolean {
        return REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(this, it) ==
                    PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_call_webview)

        RingtonePlayer.stop()

        pendingJsAction = intent.getStringExtra("JS_ACTION")


        val notificationId = intent.getIntExtra("NOTIFICATION_ID", -1)

        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(notificationId)

        webView = findViewById(R.id.webView)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                pageLoaded = true
                pendingJsAction?.let {

                    Log.d("WebViewCallActivity_log", "Executing JS: $it")
                    executeJsWithRetry(it)
                    pendingJsAction = null
                }
            }
        }

        if (hasPermissions()) {
            loadPwaUrl()
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE)
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                // Show native Android alert
                Toast.makeText(this@WebViewCallActivity, message, Toast.LENGTH_LONG).show()
                result?.confirm()
                return true
            }
        }
    }

   /*private fun loadPwaUrl() {
        webView.loadUrl("https://a0bd814b947b.ngrok-free.app/test_call_page.html")
    }*/

    private fun loadPwaUrl() {
        val sessionId = intent.getStringExtra("SESSION_ID") ?: ""
        val baseUrl = "https://a0bd814b947b.ngrok-free.app/test_call_page.html"
        val finalUrl = if (sessionId.isNotEmpty()) "$baseUrl?sessionid=$sessionId" else baseUrl

        Log.d("WebViewCallActivity_log", "Loading URL: $finalUrl")
        webView.loadUrl(finalUrl)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                loadPwaUrl()
            } else {
                Toast.makeText(this, "Permissions denied. Cannot start call.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun executeJsWithRetry(js: String, retries: Int = 3) {
        if (pageLoaded) {
            webView.evaluateJavascript(js, null)
        } else if (retries > 0) {
            webView.postDelayed({ executeJsWithRetry(js, retries - 1) }, 1000)
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.getStringExtra("JS_ACTION")?.let { js ->
            Log.d("WebViewCallActivity_log", "Received new JS action: $js")
            executeJsWithRetry(js)
        }
    }
}