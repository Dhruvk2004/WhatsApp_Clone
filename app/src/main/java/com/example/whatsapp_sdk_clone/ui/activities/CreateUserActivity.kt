package com.example.whatsapp_sdk_clone.ui.activities

/*  This activity is used to create a new user using the Auth key from API Call */

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.databinding.ActivityCreateUserBinding

class CreateUserActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateUserBinding
    private var selectedImageUri: Uri? = null

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data?.data != null) {
                selectedImageUri = result.data!!.data
                binding.avatarImageView.setImageURI(selectedImageUri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateUserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        savedInstanceState?.getString(KEY_IMAGE_URI)?.let { uriStr ->
            selectedImageUri = Uri.parse(uriStr)
            binding.avatarImageView.setImageURI(selectedImageUri)
        }

        val openPicker = { openGallery() }
        binding.uploadAvatarFab.setOnClickListener { openPicker() }
        binding.avatarImageView.setOnClickListener { openPicker() }

        binding.cancelButton.setOnClickListener { finish() }

        binding.submitButton.setOnClickListener { handleSubmit() }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK).apply {
            type = "image/*"
        }
        pickImageLauncher.launch(intent)
    }

    private fun handleSubmit() {
        val userId = binding.userIdEditText.text?.toString()?.trim().orEmpty()
        val userName = binding.userNameEditText.text?.toString()?.trim().orEmpty()

        var isValid = true

        if (selectedImageUri == null) {
            Toast.makeText(this, "Please select an avatar", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        if (userId.isEmpty()) {
            binding.userIdInputLayout.error = "User ID is required"
            isValid = false
        } else {
            binding.userIdInputLayout.error = null
        }

        if (userName.isEmpty()) {
            binding.userNameInputLayout.error = "Full Name is required"
            isValid = false
        } else if (!userName.matches(Regex("^[A-Za-z ]+$"))) {
            binding.userNameInputLayout.error = "Only alphabetical letters allowed"
            isValid = false
        } else {
            binding.userNameInputLayout.error = null
        }

        if (isValid) {

            val user = User()
            user.uid = userId
            user.name = userName

            /*CometChat.createUser(user, AppConstants.API_KEY, object : CometChat.CallbackListener<User>() {
                override fun onSuccess(user: User?) {
                    Toast.makeText(this@CreateUserActivity,"User created successfully", Toast.LENGTH_SHORT).show()
                    finish()
                }

                override fun onError(e: CometChatException) {
                    Toast.makeText(this@CreateUserActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            })*/

            finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_IMAGE_URI, selectedImageUri?.toString())
    }

    companion object {
        private const val KEY_IMAGE_URI = "key_image_uri"
    }
}