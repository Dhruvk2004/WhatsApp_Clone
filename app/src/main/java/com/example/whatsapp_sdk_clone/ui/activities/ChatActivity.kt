package com.example.whatsapp_sdk_clone.ui.activities

/*  This activity is used for one-on-one chat between two users. */

import android.content.*
import android.content.ClipboardManager
import android.net.Uri
import android.os.*
import android.text.*
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.calls.core.CallSettings
import com.cometchat.calls.core.CometChatCalls
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.BlockedUsersRequest.BlockedUsersRequestBuilder
import com.cometchat.chat.core.*
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.*
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.adapters.ChatAdapter
import com.example.whatsapp_sdk_clone.data.interfaces.MessageActionListener
import com.example.whatsapp_sdk_clone.data.model.ChatItem
import com.example.whatsapp_sdk_clone.data.repository.ChatRepository
import com.example.whatsapp_sdk_clone.databinding.ActivityChatBinding
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.example.whatsapp_sdk_clone.viewmodels.ChatViewModel
import com.example.whatsapp_sdk_clone.viewmodels.ChatViewModelFactory
import com.squareup.picasso.Picasso
import java.text.SimpleDateFormat
import java.util.*

class ChatActivity : AppCompatActivity(), MessageActionListener {
    private lateinit var binding: ActivityChatBinding
    private lateinit var chatViewModel: ChatViewModel
    private lateinit var chatAdapter: ChatAdapter
    private lateinit var uid: String
    private var messageList: List<ChatItem> = listOf()
    private lateinit var mediaPickerLauncher: ActivityResultLauncher<Intent>
    private var selectedMessageType: String = CometChatConstants.MESSAGE_TYPE_IMAGE
    private var chatUserName: String? = null
    private var chatUserAvatar: String? = null
    private var isUserBlocked: Boolean = false
    private var typingHandler: Handler? = null
    private var typingRunnable: Runnable? = null
    private var isTyping: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyWindowInsets()

        setupIntentData()
        checkIfUserIsBlocked()
        setupRecyclerView()
        setupViewModel()
        setupMediaPicker()
        observeMessages()
        setupClickListeners()
        setupRealtimeReactionListener()
        checkInitialPresence(uid)

        binding.voiceCallButton.setOnClickListener {
            initiateCall(uid,false)
        }

        binding.videoCallButton.setOnClickListener{
            initiateCall(uid,true)
        }

        binding.infoButton.setOnClickListener{
            val intent = Intent(this, UserInfoActivity::class.java).apply {
                putExtra(AppConstants.SENDER_UID, uid)
                putExtra(AppConstants.SENDER_NAME, chatUserName)
                putExtra(AppConstants.SENDER_AVATAR, chatUserAvatar)
                putExtra(AppConstants.IS_BLOCKED, isUserBlocked)
            }
            startActivity(intent)
        }

        binding.editMessage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!isTyping && s?.isNotEmpty() == true) {
                    isTyping = true
                    sendTypingIndicatorStart()
                }

                // Restart the typing timeout
                typingRunnable?.let { typingHandler?.removeCallbacks(it) }
                typingHandler = Handler(Looper.getMainLooper())
                typingRunnable = Runnable {
                    sendTypingIndicatorEnd()
                    isTyping = false
                }
                typingHandler?.postDelayed(typingRunnable!!, 3000)
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun sendTypingIndicatorStart() {
        val typingIndicator = TypingIndicator(uid, CometChatConstants.RECEIVER_TYPE_USER)
        CometChat.startTyping(typingIndicator)
    }

    private fun sendTypingIndicatorEnd() {
        val typingIndicator = TypingIndicator(uid, CometChatConstants.RECEIVER_TYPE_USER)
        CometChat.endTyping(typingIndicator)
    }

    override fun onResume() {
        super.onResume()

        checkIfUserIsBlocked()

        val currentUser = CometChat.getLoggedInUser()

        val messagesRequest = MessagesRequest.MessagesRequestBuilder()
            .setUID(uid)
            .setLimit(30)
            .build()

        messagesRequest.fetchPrevious(object : CometChat.CallbackListener<List<BaseMessage>>() {
            override fun onSuccess(messages: List<BaseMessage>) {
                for (message in messages) {
                    // Only mark messages as read that are received (i.e., not sent by me)
                    if (message.sender.uid != currentUser?.uid) {
                        CometChat.markAsRead(message)
                    }
                }
            }

            override fun onError(e: CometChatException) {
                Log.e("ChatActivity", "Error fetching messages: ${e.message}")
            }
        })

        chatViewModel.fetchMessages(uid)

        CometChat.addUserListener(AppConstants.USER_LISTENER,object: CometChat.UserListener() {
            override fun onUserOnline(user: User) {
                super.onUserOnline(user)
                if (user.uid == uid) {
                    binding.typingIndicator.text = AppConstants.ONLINE
                }
            }

            override fun onUserOffline(user: User) {
                super.onUserOffline(user)
                Log.d("ChatActivity", "User ${user.uid} is offline")
                if (user.uid == uid) {
                    val lastActive = user.lastActiveAt
                    val formatted = convertTimestampToTimeAgo(lastActive)
                    binding.typingIndicator.text = "Last active $formatted"
                }
            }
        })


        CometChat.addMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER, object : CometChat.MessageListener() {

            override fun onTypingStarted(typingIndicator: TypingIndicator) {
                super.onTypingStarted(typingIndicator)
                Log.d("ChatActivity","onTypingStarted: ${typingIndicator.toString()}")
                if (typingIndicator.sender?.uid == uid) {
                    binding.typingIndicator.text = "Typing..."
                }
            }

            override fun onTypingEnded(typingIndicator: TypingIndicator) {
                super.onTypingEnded(typingIndicator)
                Log.d("ChatActivity","onTypingEnded: ${typingIndicator.toString()}")
                if (typingIndicator.sender?.uid == uid) {
                    checkInitialPresence(uid)
                }
            }

            override fun onTextMessageReceived(textMessage: TextMessage) {

                Log.d("ChatActivity","onTextMessageReceived: ${textMessage}")
                if ((textMessage.sender.uid == uid || textMessage.receiverUid == uid)
                    && textMessage.parentMessageId.toInt() == 0
                ) {
                    CometChat.markAsRead(textMessage)
                    chatViewModel.addIncomingMessage(textMessage)
                }
            }

            override fun onMediaMessageReceived(mediaMessage: MediaMessage) {

                Log.d("ChatActivity","onMediaMessageReceived: ${mediaMessage}")
                if ((mediaMessage.sender.uid == uid || mediaMessage.receiverUid == uid)
                    && mediaMessage.parentMessageId.toInt() == 0
                ) {
                    CometChat.markAsRead(mediaMessage)
                    chatViewModel.addIncomingMediaMessage(mediaMessage)
                }
            }

            override fun onCustomMessageReceived(customMessage: CustomMessage) {

                Log.d("ChatActivity","onCustomMessageReceived: ${customMessage}")
                if (customMessage.sender.uid == uid || customMessage.receiverUid == uid) {
                    chatViewModel.addIncomingCustomMessage(customMessage)
                }
            }

            override fun onMessageDeleted(message: BaseMessage?) {
                Log.d("ChatActivity","onMessageDeleted: ${message}")
                message?.let {
                    chatViewModel.handleMessageDeleted(it)
                }
            }

            override fun onMessageEdited(message: BaseMessage) {

                Log.d("ChatActivity","onMessageEdited: ${message}")
                if (message is TextMessage &&
                    (message.sender.uid == uid || message.receiverUid == uid)) {
                    chatViewModel.updateEditedMessage(message)

                }
            }

            override fun onMessageReactionAdded(reactionEvent: ReactionEvent) {
                super.onMessageReactionAdded(reactionEvent)

                Log.d("ReactionDebug", "Reaction added: ${reactionEvent.reaction}")
                val messageId = reactionEvent.reaction.messageId
                val reaction = reactionEvent.reaction.reaction

                chatViewModel.updateMessageReaction(
                    messageId = messageId,
                    reaction = reaction.toString(),
                    isAdded = true
                )
            }

            override fun onMessageReactionRemoved(reactionEvent: ReactionEvent) {
                super.onMessageReactionRemoved(reactionEvent)

                Log.d("ReactionDebug", "Reaction removed: ${reactionEvent.reaction}")
                val messageId = reactionEvent.reaction.messageId
                val reaction = reactionEvent.reaction.reaction

                chatViewModel.updateMessageReaction(
                    messageId = messageId,
                    reaction = reaction.toString(),
                    isAdded = false
                )
            }

            override fun onMessagesDelivered(receipt: MessageReceipt) {
                Log.d("delivered_log","onMessagesDelivered: ${receipt}")
                chatViewModel.updateMessageReceipt(
                    receipt.messageId,
                    "delivered",
                    receipt.deliveredAt
                )
            }

            override fun onMessagesRead(receipt: MessageReceipt) {
                chatViewModel.updateMessageReceipt(
                    receipt.messageId,
                    "read",
                    receipt.readAt
                )
            }
        })

    }

    override fun onPause() {
        super.onPause()
        CometChat.removeUserListener(AppConstants.USER_LISTENER)
        CometChat.removeMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER)
        CometChat.removeMessageListener("reactionListener")
    }

    override fun onDestroy() {
        super.onDestroy()
        removeRealtimeReactionListener()
    }

    override fun onEditMessage(message: ChatItem) {
        showEditDialog(message)
    }

    private fun initiateCall(receiverUid: String, isVideoCall: Boolean) {
        val call = Call(
            receiverUid,
            CometChatConstants.RECEIVER_TYPE_USER,
            if (isVideoCall) CometChatConstants.CALL_TYPE_VIDEO else CometChatConstants.CALL_TYPE_AUDIO
        )



        CometChat.initiateCall(call, object : CometChat.CallbackListener<Call>() {
            override fun onSuccess(initCall: Call) {
                Log.d("Call Initiated", "Call initiated successfully: ${initCall.sessionId}")
                val intent = Intent(this@ChatActivity, OutGoingCallActivity::class.java).apply {
                    putExtra(AppConstants.RECEIVER_UID, receiverUid)
                    putExtra(AppConstants.RECEIVER_NAME, chatUserName)
                    putExtra(AppConstants.RECEIVER_AVATAR, chatUserAvatar)
                    putExtra(AppConstants.SESSION_ID, initCall.sessionId)
                    putExtra(AppConstants.IS_VIDEO_CALL, isVideoCall)
                }
                startActivity(intent)
            }

            override fun onError(e: CometChatException?) {
                Log.e("CallError", "Call initiation failed: ${e?.message}")
            }
        })
    }

    override fun onDeleteMessage(messageId: Long?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_delete_message, null)

        val deleteDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancel)
        val btnDelete = dialogView.findViewById<Button>(R.id.btnDelete)

        btnCancel.setOnClickListener {
            deleteDialog.dismiss()
        }

        btnDelete.setOnClickListener {
            chatViewModel.deleteMessage(messageId ?: -1)
            deleteDialog.dismiss()
        }

        deleteDialog.window?.setBackgroundDrawableResource(R.drawable.dialog_bg)

        deleteDialog.show()
    }

    override fun onReactMessage(messageId: Long, reaction: String) {
        chatViewModel.addReaction(messageId, reaction)
    }

    override fun onRemoveReaction(messageId: Long, reaction: String) {
        chatViewModel.removeReaction(messageId, reaction)
    }

    override fun onReplyMessage(message: ChatItem) {
        val currentUser = CometChat.getLoggedInUser()
        val intent = Intent(this, ThreadActivity::class.java).apply{
            putExtra(AppConstants.MESSAGE_ID, message.messageId ?: -1)
            putExtra(AppConstants.IS_SENT_BY_USER, message.isSentByUser)
            putExtra(AppConstants.MESSAGE_TEXT, message.text)
            putExtra(AppConstants.SENDER_UID, message.senderUid)
            putExtra(AppConstants.MESSAGE_TYPE, message.messageType ?: CometChatConstants.MESSAGE_TYPE_TEXT)
            putExtra(AppConstants.CURRENT_USER_ID, currentUser?.uid ?: "")
            putExtra(AppConstants.RECEIVER_UID, uid)
        }

        startActivity(intent)
    }

    override fun onCopyMessage(text: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Copied Message", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "Message copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun setupIntentData() {
        uid = intent.getStringExtra(AppConstants.SENDER_UID).toString()
        chatUserName = intent.getStringExtra(AppConstants.SENDER_NAME)
        chatUserAvatar = intent.getStringExtra(AppConstants.SENDER_AVATAR)

        binding.textUsername.text = chatUserName
        if (!chatUserAvatar.isNullOrEmpty()) {
            Picasso.get()
                .load(chatUserAvatar)
                .placeholder(R.drawable.profile)
                .error(R.drawable.call_icon)
                .into(binding.userAvatar)
        } else {
            binding.userAvatar.setImageResource(R.drawable.profile)
        }
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(this, uid, this)
        binding.recyclerChatMessages.apply {
            adapter = chatAdapter
            layoutManager = LinearLayoutManager(this@ChatActivity).apply {
                stackFromEnd = true
            }
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (!recyclerView.canScrollVertically(-1)) {
                        val lastMessageId = messageList.firstOrNull()?.messageId
                        chatViewModel.loadOlderMessages(uid, lastMessageId)
                    }
                }
            })
        }
    }

    private fun setupViewModel() {
        chatViewModel = ViewModelProvider(
            this,
            ChatViewModelFactory(ChatRepository())
        )[ChatViewModel::class.java]
        chatViewModel.fetchMessages(uid)
    }

    private fun showEditDialog(message: ChatItem) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_message, null)

        val editDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val inputField = dialogView.findViewById<EditText>(R.id.editMessageInput).apply {
            setText(message.text)
        }

        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancel)
        val btnDone = dialogView.findViewById<Button>(R.id.btnDone)

        btnCancel.setOnClickListener {
            editDialog.dismiss()
        }

        btnDone.setOnClickListener {
            val newText = inputField.text.toString().trim()
            if (newText.isNotEmpty()) {
                message.text = newText
                chatViewModel.editMessage(message)
            }
            editDialog.dismiss()
        }

        editDialog.window?.setBackgroundDrawableResource(R.drawable.dialog_bg)
        editDialog.show()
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

    private fun setupMediaPicker() {
        mediaPickerLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                result.data?.data?.let { uri ->
                    showSendMediaDialog(uid, uri, selectedMessageType)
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
            chatViewModel.sendMessage(uid, messageText)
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

    private fun showSendMediaDialog(uid: String, uri: Uri, messageType: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_send_media, null)

        val sendDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val tvSelectedFile = dialogView.findViewById<TextView>(R.id.tvSelectedFile)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancel)
        val btnSend = dialogView.findViewById<Button>(R.id.btnSend)

        // Show file name
        tvSelectedFile.text = "Selected File: ${uri.lastPathSegment}"

        btnCancel.setOnClickListener {
            sendDialog.dismiss()
        }

        btnSend.setOnClickListener {
            chatViewModel.sendMediaMessage(this, uid, uri, messageType)
            sendDialog.dismiss()
        }

        sendDialog.window?.setBackgroundDrawableResource(R.drawable.dialog_bg)
        sendDialog.show()
    }

    private fun openMediaPicker(mimeType: String, messageType: String) {
        selectedMessageType = messageType
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = mimeType
        }
        mediaPickerLauncher.launch(intent)
    }

    private fun setupRealtimeReactionListener() {
        chatViewModel.addRealtimeReactionListener(AppConstants.REACTION_LISTENER)
    }

    private fun removeRealtimeReactionListener() {
        chatViewModel.removeRealtimeReactionListener(AppConstants.REACTION_LISTENER)
    }

    private fun checkIfUserIsBlocked() {
        val blockedUsersRequest = BlockedUsersRequestBuilder()
            .setLimit(100)
            .build()

        blockedUsersRequest.fetchNext(object : CometChat.CallbackListener<List<User>>() {
            override fun onSuccess(blockedUsers: List<User>) {
                isUserBlocked = blockedUsers.any { it.uid == uid }
                updateBlockedUI()
            }

            override fun onError(e: CometChatException?) {
                Log.e("ChatActivity", "Error fetching blocked users: ${e?.message}")
            }
        })
    }

    private fun updateBlockedUI(){
        if (isUserBlocked) {
            binding.attachButton.visibility = View.GONE
            binding.buttonSend.visibility = View.GONE
            binding.editMessage.visibility = View.GONE
            binding.userBlockedStatus.visibility = View.VISIBLE // ← TextView in layout
        } else {
            binding.attachButton.visibility = View.VISIBLE
            binding.buttonSend.visibility = View.VISIBLE
            binding.editMessage.visibility = View.VISIBLE
            binding.userBlockedStatus.visibility = View.GONE
        }
    }

    private fun convertTimestampToTimeAgo(timestamp: Long): String {
        val date = Date(timestamp * 1000) // seconds to millis
        val format = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return format.format(date)
    }

    private fun checkInitialPresence(uid: String) {
        CometChat.getUser(uid, object : CometChat.CallbackListener<User>() {
            override fun onSuccess(user: User) {
                if (user.status == CometChatConstants.USER_STATUS_ONLINE) {
                    binding.typingIndicator.text = "Online"
                } else {
                    val lastActive = user.lastActiveAt
                    binding.typingIndicator.text = "Last active ${convertTimestampToTimeAgo(lastActive)}"
                }
            }

            override fun onError(e: CometChatException?) {
                Log.e("Presence", "Failed to fetch user presence: ${e?.message}")
            }
        })
    }

    override fun onBackPressed() {
        val resultIntent = Intent()
        resultIntent.putExtra(AppConstants.CHAT_WITH_USER, uid) // receiverUid = the user you're chatting with
        Log.d("ChatActivity", "Returning to previous activity with uid: $uid")
        setResult(RESULT_OK, resultIntent)
        super.onBackPressed()
        finish()
    }

}
