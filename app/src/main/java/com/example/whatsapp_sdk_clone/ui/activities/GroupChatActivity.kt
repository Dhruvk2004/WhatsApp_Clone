package com.example.whatsapp_sdk_clone.ui.activities


import android.content.*
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.*
import androidx.core.view.*
import androidx.lifecycle.ViewModelProvider
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.models.*
import com.example.whatsapp_sdk_clone.R
import androidx.recyclerview.widget.LinearLayoutManager
import com.cometchat.chat.core.GroupMembersRequest.GroupMembersRequestBuilder
import com.cometchat.chat.exceptions.CometChatException
import com.example.whatsapp_sdk_clone.adapters.GroupChatAdapter
import com.example.whatsapp_sdk_clone.data.interfaces.MessageActionListener
import com.example.whatsapp_sdk_clone.data.model.ChatItem
import com.example.whatsapp_sdk_clone.data.repository.ChatRepository
import com.example.whatsapp_sdk_clone.databinding.ActivityGroupChatBinding
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.example.whatsapp_sdk_clone.viewmodels.ChatViewModel
import com.example.whatsapp_sdk_clone.viewmodels.ChatViewModelFactory
import com.squareup.picasso.Picasso
import java.util.UUID

class GroupChatActivity : AppCompatActivity(), MessageActionListener {

    private lateinit var binding: ActivityGroupChatBinding
    private lateinit var chatViewModel: ChatViewModel
    private lateinit var chatAdapter: GroupChatAdapter
    private lateinit var guid: String
    private var groupAvatar: String? = null
    private var messageList: List<ChatItem> = listOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGroupChatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyWindowInsets()
        guid = intent.getStringExtra(AppConstants.GROUP_UID) ?: ""
        groupAvatar = intent.getStringExtra(AppConstants.GROUP_AVATAR)
        if (!groupAvatar.isNullOrEmpty()) {
            Picasso.get()
                .load(groupAvatar)
                .placeholder(R.drawable.profile)
                .error(R.drawable.call_icon)
                .into(binding.userAvatar)
        } else {
            binding.userAvatar.setImageResource(R.drawable.group_icon)
        }

        setupViewModel()
        setupRecyclerView()
        observeMessages()
        setupClickListeners()
        setupRealtimeListeners()
        fetchOnlineMemberCountAndShowStatus(guid)

        binding.textGroupname.text = intent.getStringExtra(AppConstants.GROUP_NAME) ?: "Group"

        binding.infoButton.setOnClickListener {
            val intent = Intent(this, GroupInfoActivity::class.java)
            intent.putExtra(AppConstants.GROUP_UID, guid)
            intent.putExtra(AppConstants.GROUP_AVATAR, groupAvatar)
            intent.putExtra(AppConstants.GROUP_NAME, binding.textGroupname.text.toString())
            startActivity(intent)
        }

        binding.attachButton.setOnClickListener { showMediaTypeDialog() }
        binding.buttonSend.setOnClickListener { sendTextMessage() }

        binding.voiceCallButton.setOnClickListener {
            val sessionId = UUID.randomUUID().toString()
            val callType = "audio"

            chatViewModel.sendCustomMessage(
                receiverId = guid,
                callType = callType,
                sessionId = sessionId,
                receiverType = CometChatConstants.RECEIVER_TYPE_GROUP
            )

            val intent = Intent(this, CallActivity::class.java).apply {
                putExtra(AppConstants.CALL_TYPE, "group")
                putExtra(AppConstants.SESSION_ID, sessionId)
                putExtra(AppConstants.IS_VIDEO_CALL, false)
            }
            startActivity(intent)
        }

        binding.videoCallButton.setOnClickListener {
            val sessionId = UUID.randomUUID().toString() // or your own session generator
            val callType = "video" // or "video" based on button

            chatViewModel.sendCustomMessage(
                receiverId = guid,
                callType = callType,
                sessionId = sessionId,
                receiverType = CometChatConstants.RECEIVER_TYPE_GROUP
            )

            val intent = Intent(this, CallActivity::class.java).apply {
                putExtra(AppConstants.CALL_TYPE, "group")
                putExtra(AppConstants.SESSION_ID, sessionId)
                putExtra(AppConstants.IS_VIDEO_CALL, true)
            }
            startActivity(intent)
        }

    }

    override fun onResume() {
        super.onResume()
        CometChat.addMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER, object : CometChat.MessageListener() {
            override fun onTextMessageReceived(textMessage: TextMessage) {
                if (textMessage.receiverUid == guid && textMessage.receiverType == CometChatConstants.RECEIVER_TYPE_GROUP) {
                    chatViewModel.addIncomingMessage(textMessage)
                }
            }

            override fun onMediaMessageReceived(mediaMessage: MediaMessage) {
                if (mediaMessage.receiverUid == guid && mediaMessage.receiverType == CometChatConstants.RECEIVER_TYPE_GROUP) {
                    chatViewModel.addIncomingMediaMessage(mediaMessage)
                }
            }

            override fun onCustomMessageReceived(customMessage: CustomMessage) {
                if (customMessage.receiverUid == guid && customMessage.receiverType == CometChatConstants.RECEIVER_TYPE_GROUP) {
                    chatViewModel.addIncomingCustomMessage(customMessage) // 👈 You'll need this
                }
            }
        })
    }

    override fun onPause() {
        super.onPause()
        CometChat.removeMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER)
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun setupViewModel() {
        chatViewModel = ViewModelProvider(
            this,
            ChatViewModelFactory(ChatRepository())
        )[ChatViewModel::class.java]

        chatViewModel.fetchMessages(guid, CometChatConstants.RECEIVER_TYPE_GROUP)
    }

    private fun setupRecyclerView() {
        chatAdapter = GroupChatAdapter(this, guid, this)
        binding.recyclerChatMessages.apply {
            adapter = chatAdapter
            layoutManager = LinearLayoutManager(this@GroupChatActivity).apply {
                stackFromEnd = true
            }
        }
    }

    private fun observeMessages() {
        chatViewModel.messageList.observe(this) { messages ->
            if (messages == null) return@observe

            val layoutManager = binding.recyclerChatMessages.layoutManager as LinearLayoutManager
            val wasAtBottom = !binding.recyclerChatMessages.canScrollVertically(1)
            val firstVisiblePosition = layoutManager.findFirstVisibleItemPosition()
            val firstVisibleView = layoutManager.findViewByPosition(firstVisiblePosition)
            val offset = firstVisibleView?.top ?: 0

            val previousSize = chatAdapter.itemCount
            messageList = messages
            chatAdapter.updateMessages(messages)

            binding.recyclerChatMessages.post {
                when {
                    // First load - scroll to very bottom with offset
                    previousSize == 0 && messages.isNotEmpty() -> {
                        layoutManager.scrollToPositionWithOffset(messages.size - 1, 0)
                    }
                    // User at bottom + new messages - smooth scroll to bottom
                    wasAtBottom && messages.size > previousSize -> {
                        layoutManager.scrollToPositionWithOffset(messages.size - 1, 0)
                    }
                    // Pagination (older messages prepended) - maintain position
                    messages.size > previousSize && firstVisiblePosition >= 0 && !wasAtBottom -> {
                        val newItemsCount = messages.size - previousSize
                        layoutManager.scrollToPositionWithOffset(
                            firstVisiblePosition + newItemsCount,
                            offset
                        )
                    }
                    // Edit/delete/reaction - no scroll change needed
                }
            }
        }
    }

    private fun setupClickListeners() {
        binding.attachButton.setOnClickListener { showMediaTypeDialog() }
        binding.buttonSend.setOnClickListener { sendTextMessage() }
    }

    private fun sendTextMessage() {
        val messageText = binding.editMessage.text.toString().trim()
        if (messageText.isNotEmpty()) {
            chatViewModel.sendMessage(
                receiverId = guid,
                message = messageText,
                receiverType = CometChatConstants.RECEIVER_TYPE_GROUP
            )
            binding.editMessage.setText("")
        }
    }

    private fun showMediaTypeDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_media_type, null)

        val mediaDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val optionPhoto = dialogView.findViewById<View>(R.id.optionPhoto)
        val optionVideo = dialogView.findViewById<View>(R.id.optionVideo)
        val optionAudio = dialogView.findViewById<View>(R.id.optionAudio)
        val optionFile = dialogView.findViewById<View>(R.id.optionFile)

        optionPhoto.setOnClickListener {
            openMediaPicker("image/*", CometChatConstants.MESSAGE_TYPE_IMAGE)
            mediaDialog.dismiss()
        }

        optionVideo.setOnClickListener {
            openMediaPicker("video/*", CometChatConstants.MESSAGE_TYPE_VIDEO)
            mediaDialog.dismiss()
        }

        optionAudio.setOnClickListener {
            openMediaPicker("audio/*", CometChatConstants.MESSAGE_TYPE_AUDIO)
            mediaDialog.dismiss()
        }

        optionFile.setOnClickListener {
            openMediaPicker("*/*", CometChatConstants.MESSAGE_TYPE_FILE)
            mediaDialog.dismiss()
        }

        mediaDialog.window?.setBackgroundDrawableResource(R.drawable.dialog_bg)
        mediaDialog.show()
    }

    private fun openMediaPicker(mimeType: String, messageType: String) {
        // Reuse existing mediaPickerLauncher logic from ChatActivity
    }

    private fun setupRealtimeListeners() {
        chatViewModel.addRealtimeReactionListener("group_reaction_listener")
    }

    private fun fetchOnlineMemberCountAndShowStatus(guid: String) {
        CometChat.getOnlineGroupMemberCount(
            listOf(guid),
            object : CometChat.CallbackListener<HashMap<String?, Int?>>() {
                override fun onSuccess(result: HashMap<String?, Int?>) {
                    val totalOnline = result[guid] ?: 0
                    val currentUserUid = CometChat.getLoggedInUser()?.uid

                    val request = GroupMembersRequestBuilder(guid)
                        .setLimit(100)
                        .build()

                    request.fetchNext(object : CometChat.CallbackListener<MutableList<GroupMember>>() {
                        override fun onSuccess(members: MutableList<GroupMember>?) {
                            if (members == null) return

                            val isSelfOnline = members.any {
                                it.uid == currentUserUid && it.status == CometChatConstants.USER_STATUS_ONLINE
                            }

                            val finalOnlineCount = if (isSelfOnline) totalOnline -1 else totalOnline

                            if (finalOnlineCount > 0) {
                                binding.headerText.text = "$finalOnlineCount online"
                            } else {
                                fetchGroupMemberNamesExcludingSelf(members, currentUserUid)
                            }
                        }

                        override fun onError(e: CometChatException?) {
                            Log.e("GroupChatActivity", "Error checking group members: ${e?.message}")
                        }
                    })
                }

                override fun onError(e: CometChatException) {
                    Log.e("GroupChatActivity", "Failed to fetch online count: ${e.message}")
                }
            }
        )
    }

    private fun fetchGroupMemberNamesExcludingSelf(members: List<GroupMember>, currentUserUid: String?) {
        val names = members
            .filter { it.uid != currentUserUid }
            .map { it.name }

        val displayNames = names.take(2).joinToString(", ") +
                if (names.size > 2) ", ..." else ""

        binding.headerText.text = displayNames
    }

    override fun onEditMessage(message: ChatItem) {
        // Similar to ChatActivity
    }

    override fun onDeleteMessage(messageId: Long?) {
        // Similar to ChatActivity
    }

    override fun onReactMessage(messageId: Long, reaction: String) {
        chatViewModel.addReaction(messageId, reaction)
    }

    override fun onRemoveReaction(messageId: Long, reaction: String) {
        chatViewModel.removeReaction(messageId, reaction)
    }

    override fun onReplyMessage(message: ChatItem) {
        val currentUser = CometChat.getLoggedInUser()
        val intent = Intent(this, ThreadActivity::class.java).apply {
            intent.putExtra(AppConstants.MESSAGE_ID, message.messageId ?: -1)
            intent.putExtra(AppConstants.IS_SENT_BY_USER, message.isSentByUser)
            intent.putExtra(AppConstants.MESSAGE_TEXT, message.text)
            intent.putExtra(AppConstants.SENDER_UID, message.senderUid)
            intent.putExtra(AppConstants.MESSAGE_TYPE, message.messageType ?: CometChatConstants.MESSAGE_TYPE_TEXT)
            intent.putExtra(AppConstants.CURRENT_USER_ID, currentUser?.uid ?: "")
            intent.putExtra(AppConstants.RECEIVER_UID, message.senderUid)
        }
        startActivity(intent)
    }

    override fun onCopyMessage(text: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Copied Message", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "Message copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    override fun onBackPressed() {
        val resultIntent = Intent()
        resultIntent.putExtra(AppConstants.CHAT_WITH_GROUP, guid)
        setResult(RESULT_OK, resultIntent)
        super.onBackPressed()
    }
}