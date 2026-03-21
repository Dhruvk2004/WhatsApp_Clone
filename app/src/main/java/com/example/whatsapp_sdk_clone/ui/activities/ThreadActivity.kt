package com.example.whatsapp_sdk_clone.ui.activities

import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.*
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.*
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.core.CometChat.MessageListener
import com.cometchat.chat.models.*
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.adapters.ThreadMessageAdapter
import com.example.whatsapp_sdk_clone.data.repository.ChatRepository
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.example.whatsapp_sdk_clone.viewmodels.ThreadViewModel
import com.example.whatsapp_sdk_clone.viewmodels.ThreadViewModelFactory

class ThreadActivity : AppCompatActivity() {
    private lateinit var adapter: ThreadMessageAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var editMessage: EditText
    private lateinit var sendButton: ImageView
    private lateinit var originalMessageContainer: View
    private lateinit var threadViewModel: ThreadViewModel
    private lateinit var placeholderText: TextView

    private var parentMessageId: Long = -1
    private var isSentByUser: Boolean = false
    private var messageText: String = ""
    private var senderUid: String = ""
    private var currentUserId: String = ""
    private var otherUserId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_thread)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        parentMessageId = intent.getLongExtra(AppConstants.MESSAGE_ID, -1)
        isSentByUser = intent.getBooleanExtra(AppConstants.IS_SENT_BY_USER, false)
        messageText = intent.getStringExtra(AppConstants.MESSAGE_TEXT) ?: ""
        senderUid = intent.getStringExtra(AppConstants.SENDER_UID) ?: ""
        currentUserId = intent.getStringExtra(AppConstants.CURRENT_USER_ID) ?: ""
        otherUserId = intent.getStringExtra(AppConstants.RECEIVER_UID) ?: ""

        setupViewModel()

        val backIcon = findViewById<ImageView>(R.id.back_icon)
        recyclerView = findViewById(R.id.recyclerThreadMessages)
        editMessage = findViewById(R.id.editMessage)
        sendButton = findViewById(R.id.buttonSend)
        originalMessageContainer = findViewById(R.id.originalMessageContainer)
        placeholderText = findViewById(R.id.placeholderText)

        backIcon.setOnClickListener { finish() }
        inflateOriginalMessage(intent.getStringExtra(AppConstants.MESSAGE_TYPE) ?: CometChatConstants.MESSAGE_TYPE_TEXT)

        adapter = ThreadMessageAdapter(currentUserId)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Observe messages
        threadViewModel.threadMessages.observe(this) { messages ->
            val previousSize = adapter.itemCount
            adapter.setMessages(messages)
            
            // Scroll to bottom on first load or when new message is added
            if (messages.isNotEmpty()) {
                recyclerView.post {
                    recyclerView.scrollToPosition(messages.size - 1)
                }
            }
        }

        sendButton.setOnClickListener { sendThreadReply() }
    }

    private fun sendThreadReply() {
        val text = editMessage.text.toString().trim()
        if (text.isNotEmpty() && parentMessageId.toInt() != -1) {
            Log.d("ThreadMessageFlow", "Sending Thread Message message: $text")
            threadViewModel.sendThreadMessage(parentMessageId, otherUserId, text)
            editMessage.setText("")
        }
    }

    private fun setupViewModel() {
        threadViewModel = ViewModelProvider(
            this,
            ThreadViewModelFactory(ChatRepository())
        )[ThreadViewModel::class.java]

        threadViewModel.fetchThreadMessages(parentMessageId)
    }

    override fun onStart() {
        super.onStart()
        CometChat.addMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER, object : MessageListener() {
            override fun onTextMessageReceived(message: TextMessage) {
                if (message.parentMessageId == parentMessageId) {
                    threadViewModel.addThreadMessage(message)
                }
            }

            override fun onMessageEdited(message: BaseMessage) {
                if (message.parentMessageId == parentMessageId) {
                    threadViewModel.editThreadMessage(message)
                }
            }

            override fun onMessageDeleted(message: BaseMessage) {
                if (message.parentMessageId == parentMessageId) {
                    threadViewModel.removeThreadMessage(message.id)
                }
            }
        })
    }

    override fun onStop() {
        super.onStop()
        CometChat.removeMessageListener("THREAD_LISTENER")
    }

    private fun inflateOriginalMessage(messageType: String) {
        placeholderText.visibility = View.GONE
        val layoutRes = when (messageType) {
            CometChatConstants.MESSAGE_TYPE_IMAGE,
            CometChatConstants.MESSAGE_TYPE_VIDEO -> R.layout.message_sent // can be customized
            else -> if (isSentByUser) R.layout.message_sent else R.layout.message_received
        }

        val messageView = LayoutInflater.from(this)
            .inflate(layoutRes, originalMessageContainer as ViewGroup, false)
        val textView = messageView.findViewById<TextView?>(R.id.textMessage)
        textView?.text = messageText
        (originalMessageContainer as ViewGroup).apply {
            removeAllViews()
            addView(messageView)
        }
    }
}
