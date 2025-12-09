package com.example.whatsapp_sdk_clone.ui.activities

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.*
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.util.Log
import android.view.*
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.*
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.*
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.*
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.data.scale.CircleTransform
import com.example.whatsapp_sdk_clone.ui.fragments.CallFragment
import com.example.whatsapp_sdk_clone.ui.fragments.GroupFragment
import com.example.whatsapp_sdk_clone.ui.fragments.UserFragment
import com.example.whatsapp_sdk_clone.notification.*
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.squareup.picasso.Picasso

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        checkIfPhoneAccountEnabled()

        val toolbar = findViewById<MaterialToolbar>(R.id.topAppBar)
        setSupportActionBar(toolbar)
        toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_logout -> {
                    CometChatNotifications.unregisterPushToken(@SuppressLint("ImplicitSamInstance")
                    object: CometChat.CallbackListener<String>(){
                        override fun onSuccess(p0: String?) {
                            Log.d("Push_service", "Token unregistered: $p0")
                        }

                        override fun onError(p0: CometChatException?) {
                            Log.e("Push_service", "Unregistration failed: ${p0?.message}")
                        }
                    })

                    CometChat.logout(object : CometChat.CallbackListener<String>() {
                        override fun onSuccess(p0: String?) {
                            Toast.makeText(this@HomeActivity, "Logged out", Toast.LENGTH_SHORT).show()
                            intent = Intent(this@HomeActivity, StartActivity::class.java)
                            startActivity(intent)
                            finish()
                        }

                        override fun onError(p0: CometChatException?) {
                            Toast.makeText(this@HomeActivity, "Logout failed: ${p0?.message}", Toast.LENGTH_SHORT).show()
                        }

                    })
                    true
                }

                R.id.profile_menu_item -> {
                    true
                }

                else -> false
            }
        }


        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, UserFragment())
            .commit()

        findViewById<BottomNavigationView>(R.id.bottomNavigation).setOnItemSelectedListener {
            when (it.itemId) {
                R.id.nav_chat -> {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, UserFragment())
                        .commit()
                    true
                }

                R.id.nav_call -> {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, CallFragment())
                        .commit()
                    true
                }

                R.id.nav_group -> {
                    supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, GroupFragment())
                        .commit()
                    true
                }

                else -> false
            }
        }

        val navigateTo = intent.getStringExtra(AppConstants.NAVIGATE_TO)
        if (navigateTo == "groups") {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, GroupFragment()) // Adjust ID if different
                .commit()
        }

        CometChat.addCallListener(AppConstants.CALL_RECEIVER_LISTENER, object : CometChat.CallListener() {
            override fun onIncomingCallReceived(call: Call) {
                call.let {
                    val callerid = it.sender.uid ?: "Unknown Caller ID"
                    val callerName = it.sender.name ?: "Unknown Caller"
                    val avatarUrl = it.sender.avatar ?: ""

                    val intent = Intent(this@HomeActivity, IncomingCallActivity::class.java).apply {
                        putExtra(AppConstants.SESSION_ID, call.sessionId)
                        putExtra(AppConstants.CALLER_UID, callerid)
                        putExtra(AppConstants.CALLER_NAME, callerName)
                        putExtra(AppConstants.CALLER_AVATAR, avatarUrl)
                        addFlags(FLAG_ACTIVITY_NEW_TASK)
                    }
                    this@HomeActivity.startActivity(intent)
                }
            }

            override fun onOutgoingCallAccepted(call: Call) {
                Log.d("Call", "Outgoing call accepted")
                OutGoingCallActivity.instance?.finish()
                val intent = Intent(this@HomeActivity, CallActivity::class.java).apply {
                    putExtra(AppConstants.CALL_TYPE, "user")
                    putExtra(AppConstants.SESSION_ID, call.sessionId)
                    putExtra(AppConstants.IS_CALLER, true)
                    putExtra(AppConstants.IS_VIDEO_CALL, call.type == CometChatConstants.CALL_TYPE_VIDEO)
                }
                startActivity(intent)

            }

            override fun onOutgoingCallRejected(call: Call) {
                Log.d("Call", "Outgoing call rejected")

                OutGoingCallActivity.instance?.finish()

            }

            override fun onIncomingCallCancelled(call: Call) {
                Log.d("Call", "Incoming call cancelled")

                IncomingCallActivity.instance?.finish()

            }

            override fun onCallEndedMessageReceived(p0: Call?) {
                Log.d("Call", "Call ended message received")
            }
        })

   }

    private fun checkIfPhoneAccountEnabled() {
        val telecomManager = getSystemService(TELECOM_SERVICE) as TelecomManager
        val componentName = ComponentName(this, CallConnectionService::class.java)
        val handle = PhoneAccountHandle(componentName, CometChatNotification.ACCOUNT_ID)

        val account = telecomManager.getPhoneAccount(handle)
        if (account != null && !account.isEnabled) {

            val dialogView = layoutInflater.inflate(R.layout.voip_permission_dialog, null)

            val alertDialog = AlertDialog.Builder(this, R.style.CustomAlertDialog)
                .setView(dialogView)
                .create()

            val btnCancel = dialogView.findViewById<Button>(R.id.btn_cancel)
            val btnGoToSettings = dialogView.findViewById<Button>(R.id.btn_go_to_settings)

            btnCancel.setOnClickListener {
                alertDialog.dismiss()
            }

            btnGoToSettings.setOnClickListener {

                val intent = Intent().apply {
                    action = TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS
                    val telecomComponent = ComponentName(
                        getString(R.string.cometchat_android_telecom_package),
                        getString(R.string.cometchat_android_telecom_package_class)
                    )
                    component = telecomComponent
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }

                startActivity(intent)
                alertDialog.dismiss()
            }

            alertDialog.show()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.top_app_bar_menu, menu)

        val menuItem = menu?.findItem(R.id.profile_menu_item)
        val imageView = ImageView(this)
        val size = resources.getDimensionPixelSize(R.dimen.avatar_icon_size)
        imageView.layoutParams = ViewGroup.LayoutParams(size, size)
        imageView.setPadding(8, 8, 8, 8)
        val user = CometChat.getLoggedInUser()
        val avatarUrl = user?.avatar
        if (!avatarUrl.isNullOrEmpty()) {
            Picasso.get()
                .load(avatarUrl)
                .resize(size, size)
                .centerCrop()
                .placeholder(R.drawable.profile)
                .transform(CircleTransform())
                .into(imageView)
        } else {
            imageView.setImageResource(R.drawable.profile)
        }

        imageView.setOnClickListener {
            val intent = Intent(this, ProfileInfoActivity::class.java)
            startActivity(intent)
        }

        menuItem?.actionView = imageView

        return true
    }

    override fun onResume() {
        super.onResume()

        CometChat.addMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER, object : CometChat.MessageListener() {
            override fun onTextMessageReceived(message: TextMessage) {
                CometChat.markAsDelivered(message)
            }

            override fun onMediaMessageReceived(message: MediaMessage?) {
                super.onMediaMessageReceived(message)

                message?.let {
                    CometChat.markAsDelivered(it)
                }
            }
        })
    }
}