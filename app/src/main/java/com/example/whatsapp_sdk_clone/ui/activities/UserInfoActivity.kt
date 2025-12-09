package com.example.whatsapp_sdk_clone.ui.activities

import android.os.Bundle
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.*
import androidx.core.view.*
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.exceptions.CometChatException
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.squareup.picasso.Picasso

class UserInfoActivity : AppCompatActivity() {

    private lateinit var imageAvatar: ImageView
    private lateinit var textUsername: TextView
    private lateinit var blockContainer: LinearLayout
    private lateinit var blockText : TextView

    private var isUserBlocked = false
    private var targetUid: String? = null
    private var targetName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_user_info)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        imageAvatar = findViewById(R.id.profile_image)
        textUsername = findViewById(R.id.username_txt)
        blockContainer = findViewById(R.id.block_container)
        blockText = findViewById(R.id.block_text)

        targetUid = intent.getStringExtra(AppConstants.SENDER_UID)
        targetName = intent.getStringExtra(AppConstants.SENDER_NAME)
        val avatar = intent.getStringExtra(AppConstants.SENDER_AVATAR)
        isUserBlocked = intent.getBooleanExtra(AppConstants.IS_BLOCKED, false)

        textUsername.text = targetName
        blockText.text = if (isUserBlocked) "Unblock" else "Block"

        if (!avatar.isNullOrBlank()) {
            Picasso.get()
                .load(avatar)
                .placeholder(R.drawable.profile)
                .error(R.drawable.profile)
                .into(imageAvatar)
        } else {
            imageAvatar.setImageResource(R.drawable.profile)
        }

        blockContainer.setOnClickListener {
            showBlockDialog()
        }
    }

    private fun showBlockDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_block_user, null)
        val dialogBuilder = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)

        val alertDialog = dialogBuilder.create()

        val buttonConfirm = dialogView.findViewById<Button>(R.id.button_confirm)
        val buttonCancel = dialogView.findViewById<Button>(R.id.button_cancel)
        val textPrompt = dialogView.findViewById<TextView>(R.id.text_prompt)

        textPrompt.text = if (isUserBlocked)
            "Do you want to unblock $targetName?"
        else
            "Do you want to block $targetName?"

        buttonConfirm.setOnClickListener {
            if (isUserBlocked) {
                unblockUser()
            } else {
                blockUser()
            }
            alertDialog.dismiss()
        }

        buttonCancel.setOnClickListener {
            alertDialog.dismiss()
        }

        alertDialog.show()
    }

    private fun blockUser() {
        targetUid?.let { uid ->
            CometChat.blockUsers(listOf(uid), object : CometChat.CallbackListener<HashMap<String, String>>() {
                override fun onSuccess(p0: HashMap<String, String>?) {
                    isUserBlocked = true
                    blockText.text = "Unblock"
                    Toast.makeText(this@UserInfoActivity, "$targetName blocked", Toast.LENGTH_SHORT).show()
                }

                override fun onError(e: CometChatException) {
                    Toast.makeText(this@UserInfoActivity, "Failed to block user", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun unblockUser() {
        targetUid?.let { uid ->
            CometChat.unblockUsers(listOf(uid), object : CometChat.CallbackListener<HashMap<String, String>>() {
                override fun onSuccess(result: HashMap<String, String>) {
                    isUserBlocked = false
                    blockText.text = "Block"
                    Toast.makeText(this@UserInfoActivity, "$targetName unblocked", Toast.LENGTH_SHORT).show()
                }

                override fun onError(e: CometChatException) {
                    Toast.makeText(this@UserInfoActivity, "Failed to unblock user", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}