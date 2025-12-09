package com.example.whatsapp_sdk_clone.ui.activities

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.*
import androidx.core.view.*
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.squareup.picasso.Picasso

class ProfileInfoActivity : AppCompatActivity() {
    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile_info)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val imageView: ImageView = findViewById(R.id.profile_image)
        val textView: TextView = findViewById(R.id.username_txt)
        val editButton: ImageView = findViewById(R.id.edit_btn)

        // Get logged-in user
        val currentUser = CometChat.getLoggedInUser()

        if (currentUser != null) {
            textView.text = currentUser.name

            // Load avatar if available
            if (!currentUser.avatar.isNullOrEmpty()) {
                Picasso.get()
                    .load(currentUser.avatar)
                    .placeholder(R.drawable.profile)
                    .error(R.drawable.profile)
                    .into(imageView)
            } else {
                imageView.setImageResource(R.drawable.profile)
            }
        } else {
            textView.text = "Unknown User"
            imageView.setImageResource(R.drawable.profile)
        }

        editButton.setOnClickListener {

            val dialogView = layoutInflater.inflate(R.layout.dialog_edit_name, null)
            val editText = dialogView.findViewById<EditText>(R.id.editTextName)
            val cancelButton = dialogView.findViewById<Button>(R.id.buttonCancel)
            val saveButton = dialogView.findViewById<Button>(R.id.buttonSave)

            val dialog = AlertDialog.Builder(this)
                .setView(dialogView)
                .create()

            val currentUser = CometChat.getLoggedInUser()
            editText.setText(currentUser?.name)

            cancelButton.setOnClickListener {
                dialog.dismiss()
            }


            saveButton.setOnClickListener {
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty() && currentUser != null) {
                    val updatedUser = User()
                    updatedUser.uid = currentUser.uid
                    updatedUser.name = newName

                    CometChat.updateCurrentUserDetails(updatedUser, object : CometChat.CallbackListener<User>() {
                        override fun onSuccess(user: User) {
                            Toast.makeText(this@ProfileInfoActivity, "Name updated!", Toast.LENGTH_SHORT).show()
                            textView.text = user.name
                            dialog.dismiss()
                        }

                        override fun onError(e: CometChatException) {
                            Toast.makeText(this@ProfileInfoActivity, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
                }
            }

            dialog.show()
        }
    }
}