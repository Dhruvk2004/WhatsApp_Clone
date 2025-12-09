package com.example.whatsapp_sdk_clone.ui.fragments

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.core.CometChatNotifications
import com.cometchat.chat.core.ConversationsRequest
import com.cometchat.chat.enums.MutedConversationType
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.BaseMessage
import com.cometchat.chat.models.Conversation
import com.cometchat.chat.models.MediaMessage
import com.cometchat.chat.models.MutedConversation
import com.cometchat.chat.models.TextMessage
import com.cometchat.chat.models.UnmutedConversation
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.ui.activities.AddActivity
import com.example.whatsapp_sdk_clone.ui.activities.ChatActivity
import com.example.whatsapp_sdk_clone.ui.activities.CreateUserActivity
import com.example.whatsapp_sdk_clone.adapters.UsersAdapter
import com.example.whatsapp_sdk_clone.data.model.UserItem
import com.example.whatsapp_sdk_clone.data.repository.UserRepository
import com.example.whatsapp_sdk_clone.databinding.FragmentUserBinding
import com.example.whatsapp_sdk_clone.utils.AppConstants

class UserFragment : Fragment() {

    private var _binding: FragmentUserBinding? = null
    private val binding get() = _binding!!
    var userId: String? = null

    private lateinit var chatLauncher: ActivityResultLauncher<Intent>
    private lateinit var usersAdapter: UsersAdapter
    private val userList = mutableListOf<UserItem>()

    private val userStatusMap = mutableMapOf<String, String>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentUserBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        _binding?.recyclerChatList?.visibility = View.VISIBLE
        setupRecyclerView()
        fetchConversations()
        binding.AddChatIcon.setOnClickListener {
            val intent = Intent(requireContext(), AddActivity::class.java)
            startActivity(intent)
        }

        binding.CreateUserIcon.setOnClickListener {

            connectMultipleAttempts(10)
            /*val intent = Intent(requireContext(), CreateUserActivity::class.java)
            startActivity(intent)*/
        }

        chatLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val userId = result.data?.getStringExtra(AppConstants.CHAT_WITH_USER)
                Log.d("UserFragment", "Returned from chat with: $userId")

                fetchConversations()
            }
        }
    }

    private fun connectMultipleAttempts(attempts: Int = 10) {
        for (i in 1..attempts) {
            Log.d("ConnectTest", "Connect attempt ---> $i")

            CometChat.connect(object : CometChat.CallbackListener<String?>(){
            override fun onSuccess(p0: String?) {
                Log.d("CometChat_Connection", "Connection successful: $p0")
            }

            override fun onError(p0: CometChatException?) {
                Log.d("CometChat_Connection", "Connection failed: ${p0?.message}")
            }
           })
        }
    }


    private fun setupRecyclerView() {
        usersAdapter = UsersAdapter(userList, object : UsersAdapter.OnUserClickListener {
            override fun onUserClicked(user: UserItem) {
                val intent = Intent(requireContext(), ChatActivity::class.java).apply {
                    putExtra(AppConstants.SENDER_UID, user.uid)
                    putExtra(AppConstants.SENDER_NAME, user.name)
                    putExtra(AppConstants.SENDER_AVATAR, user.avatar)
                }
                chatLauncher.launch(intent)
            }

            override fun onUserLongClicked(
                view: View,
                user: UserItem
            ) {
                showUserOptions(view, user)
            }

        })
        binding.recyclerChatList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = usersAdapter
        }
    }

    private fun showUserOptions(anchor: View, user: UserItem) {
        // First check if the user is muted
        CometChatNotifications.getMutedConversations(object : CometChat.CallbackListener<List<MutedConversation>>() {
            override fun onSuccess(mutedList: List<MutedConversation>) {
                val isMuted = mutedList.any { it.id == user.uid }

                val popup = PopupMenu(requireContext(), anchor)
                popup.menuInflater.inflate(R.menu.user_options_menu, popup.menu)

                // Toggle mute/unmute visibility based on mute state
                popup.menu.findItem(R.id.action_mute).isVisible = !isMuted
                popup.menu.findItem(R.id.action_unmute).isVisible = isMuted

                popup.setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        R.id.action_mute -> {
                            muteUser(user.uid.toString())
                            true
                        }
                        R.id.action_unmute -> {
                            unmuteUser(user.uid.toString())
                            true
                        }
                        R.id.action_pin -> {
                            true
                        }
                        R.id.action_delete -> {
                            deleteConversation()
                            true
                        }
                        else -> false
                    }
                }

                popup.show()
            }

            override fun onError(e: CometChatException) {
                Toast.makeText(requireContext(), "Error fetching mute status", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun muteUser(uid: String) {
        val mute = MutedConversation().apply {
            id = uid
            type = MutedConversationType.ONE_ON_ONE
            until = System.currentTimeMillis() + 86400000
        }

        CometChatNotifications.muteConversations(listOf(mute), object : CometChat.CallbackListener<String>() {
            override fun onSuccess(s: String?) {
                Toast.makeText(requireContext(), "User muted", Toast.LENGTH_SHORT).show()
            }

            override fun onError(e: CometChatException) {
                Toast.makeText(requireContext(), "Mute failed", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun unmuteUser(uid: String) {
        val unmute = UnmutedConversation().apply {
            id = uid
            type = MutedConversationType.ONE_ON_ONE
        }

        CometChatNotifications.unmuteConversations(listOf(unmute), object : CometChat.CallbackListener<String>() {
            override fun onSuccess(s: String?) {
                Toast.makeText(requireContext(), "User unmuted", Toast.LENGTH_SHORT).show()
            }

            override fun onError(e: CometChatException) {
                Toast.makeText(requireContext(), "Unmute failed", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun deleteConversation(){

    }

    override fun onResume() {
        super.onResume()

        CometChat.addUserListener(AppConstants.USER_LISTENER, object : CometChat.UserListener() {
            override fun onUserOnline(user: User) {
                userStatusMap[user.uid] = CometChatConstants.USER_STATUS_ONLINE
                updateUserStatusInList(user.uid, CometChatConstants.USER_STATUS_ONLINE)
            }

            override fun onUserOffline(user: User) {
                userStatusMap[user.uid] = CometChatConstants.USER_STATUS_OFFLINE
                updateUserStatusInList(user.uid, CometChatConstants.USER_STATUS_OFFLINE)
            }
        })

        CometChat.addMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER, object : CometChat.MessageListener() {
            override fun onTextMessageReceived(message: TextMessage) {
                CometChat.markAsDelivered(message)
                handleIncomingMessage(message)
                updateConversationListWithMessage(message)
            }

            override fun onMediaMessageReceived(message: MediaMessage?) {
                handleIncomingMessage(message)
                updateConversationListWithMessage(message)
            }
        })

        fetchConversations()
        markAllConversationsAsDelivered()
    }

    private fun handleIncomingMessage(message: BaseMessage?) {
        if (message == null) return

        val currentUser = CometChat.getLoggedInUser() ?: return
        if (message.receiverUid != currentUser.uid) return

        // Find the sender in your userList
        val index = userList.indexOfFirst { it.uid == message.sender.uid }

        if (index != -1) {
            Log.d("UserFragment", "Returned from chat with: $userId")
            userList[index].unreadMessageCount += 1
            usersAdapter.notifyItemChanged(index)
        } else {
            // Optionally fetch conversation again if new user not in list
        }
    }

    private fun updateConversationListWithMessage(message: BaseMessage?) {
        val senderId = message?.sender?.uid
        val messageText = when (message) {
            is TextMessage -> message.text
            is MediaMessage -> when (message.type) {
                CometChatConstants.MESSAGE_TYPE_IMAGE -> "📷 Image"
                CometChatConstants.MESSAGE_TYPE_VIDEO -> "🎥 Video"
                CometChatConstants.MESSAGE_TYPE_AUDIO -> "🎧 Audio"
                CometChatConstants.MESSAGE_TYPE_FILE -> "📎 File"
                else -> "Deleted File"
            }
            else -> "Unsupported"
        }

        val index = userList.indexOfFirst { it.uid == senderId }
        if (index != -1) {
            userList[index].lastMessage = messageText
           // userList[index].unreadMessageCount += 1 // or fetch again from conversation if needed
            usersAdapter.notifyItemChanged(index)
        }
    }

    override fun onPause() {
        super.onPause()
        CometChat.removeUserListener(AppConstants.USER_LISTENER)
        CometChat.removeMessageListener("UserFragmentMessageListener")
    }

    private fun updateUserStatusInList(uid: String, newStatus: String) {
        val index = userList.indexOfFirst { it.uid == uid }
        if (index != -1) {
            userList[index] = userList[index].copy(status = newStatus)
            _binding?.recyclerChatList?.adapter?.notifyItemChanged(index)
        }
    }

    private fun markAllConversationsAsDelivered() {
        val conversationsRequest = ConversationsRequest.ConversationsRequestBuilder()
            .setLimit(50)
            .build()

        conversationsRequest.fetchNext(object : CometChat.CallbackListener<List<Conversation>>() {
            override fun onSuccess(conversations: List<Conversation>) {
                val currentUser = CometChat.getLoggedInUser()?.uid

                conversations.forEach { conversation ->
                    val message = conversation.lastMessage

                    // Skip if message is null or sent by self
                    if (message == null || message.sender?.uid == currentUser) return@forEach

                    // Skip if already marked as delivered
                    if (message.deliveredAt != 0L) return@forEach

                    // Mark as delivered
                    CometChat.markAsDelivered(message)
                    Log.d("UserFragment", "Marked message from ${message.sender?.uid} in ${conversation.conversationType} as delivered")
                }
            }

            override fun onError(e: CometChatException) {
                Log.e("UserFragment", "Error fetching conversations: ${e.message}")
            }
        })
    }

    private fun fetchConversations() {
        val conversationList = mutableListOf<UserItem>()
        val conversationsRequest = ConversationsRequest.ConversationsRequestBuilder()
            .setLimit(50)
            .build()
        conversationsRequest.fetchNext(object : CometChat.CallbackListener<List<Conversation>>() {
            override fun onSuccess(list: List<Conversation>) {
                Log.d("Conversations fetch", "Conversations received: ${list}")
                for (conversation in list) {
                    val user = conversation.conversationWith as? User
                    val lastMessageObj = conversation.lastMessage
                    val lastMessage = when (lastMessageObj) {
                        is TextMessage -> lastMessageObj.text
                        null -> "Deleted Message"
                        else -> lastMessageObj.type?.let {
                            when (it) {
                                CometChatConstants.MESSAGE_TYPE_IMAGE -> "📷 Image"
                                CometChatConstants.MESSAGE_TYPE_VIDEO -> "🎥 Video"
                                CometChatConstants.MESSAGE_TYPE_AUDIO -> "🎧 Audio"
                                CometChatConstants.MESSAGE_TYPE_FILE -> "📎 File"
                                else -> "Unsupported message"
                            }
                        } ?: "Unsupported message"
                    }
                    if (user != null) {
                        conversationList.add(
                            UserItem(
                                user.uid,
                                user.name,
                                user.avatar ?: "",
                                lastMessage,
                                user.status,
                                conversation.unreadMessageCount
                            )
                        )
                    }
                }
                userList.clear()
                userList.addAll(conversationList)
                usersAdapter.updateUserList(userList)
                _binding?.recyclerChatList?.adapter?.notifyDataSetChanged()
                _binding?.apply {
                    emptyStateText.visibility = if (userList.isEmpty()) View.VISIBLE else View.GONE
                    progressLoader.visibility = View.GONE
                }
            }

            override fun onError(e: CometChatException) {
                Log.d("Conversations fetch", "Fetching failed: ${e.message}")
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}