package com.example.whatsapp_sdk_clone.ui.activities

/*  This activity displays a list of users fetched from CometChat. All users rather part of conversation with it or not */

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.chat.core.CometChat
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.adapters.UsersAdapter
import com.example.whatsapp_sdk_clone.data.model.UserItem
import com.cometchat.chat.core.UsersRequest.UsersRequestBuilder
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.utils.AppConstants

class AddActivity : AppCompatActivity() {
    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val recyclerChatMessages = findViewById<RecyclerView>(R.id.recyclerChatMessages)
        val back_btn = findViewById<ImageView>(R.id.back_icon)

        back_btn.setOnClickListener {
            onBackPressed()
        }

        val usersAdapter = UsersAdapter(
            userList = listOf(),
            listener = object : UsersAdapter.OnUserClickListener {
                override fun onUserClicked(user: UserItem) {
                    val intent = Intent(this@AddActivity, ChatActivity::class.java)
                    intent.putExtra(AppConstants.SENDER_UID, user.uid)
                    intent.putExtra(AppConstants.SENDER_NAME, user.name)
                    intent.putExtra(AppConstants.SENDER_AVATAR, user.avatar)
                    startActivity(intent)
                }

                override fun onUserLongClicked(
                    view: View,
                    user: UserItem
                ) {

                }
            },
            showLastMessage = false
        )


        recyclerChatMessages.layoutManager = LinearLayoutManager(this)
        recyclerChatMessages.adapter = usersAdapter

        val usersRequest = UsersRequestBuilder()
            .setLimit(30)
            .build()

        /*CometChat.connect(object : CometChat.CallbackListener<String?>(){
            override fun onSuccess(p0: String?) {
                Log.d("CometChat_Connection", "Connection successful: $p0")
            }

            override fun onError(p0: CometChatException?) {
                Log.d("CometChat_Connection", "Connection failed: ${p0?.message}")
            }

        })*/


        usersRequest.fetchNext(object : CometChat.CallbackListener<List<User>>() {
            override fun onSuccess(users: List<User>) {

                val sorted_list = users.sortedBy { it.name?.lowercase() }
                val userItems = sorted_list.map { user ->
                    UserItem(
                        uid = user.uid,
                        name = user.name ?: "",
                        avatar = user.avatar ?: "",
                        lastMessage = "",
                        status = user.status,
                        lastMessageTime = 0L,
                        unreadMessageCount = 0
                    )
                }
                this@AddActivity.runOnUiThread {
                    usersAdapter.updateUserList(userItems)
                }
            }

            override fun onError(e: CometChatException) {
                Log.e("CometChat", "Failed to fetch users: ${e.message}")
            }
        })

    }
}
