package com.example.whatsapp_sdk_clone.adapters

import android.app.AlertDialog
import android.content.*
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.util.Log
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.data.model.ChatItem
import com.example.whatsapp_sdk_clone.ui.activities.CallActivity
import com.example.whatsapp_sdk_clone.data.interfaces.MessageActionListener
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.squareup.picasso.Picasso
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class GroupChatAdapter(
    private val context: Context,
    private val otheruserid: String,
    private val listener: MessageActionListener
) : ListAdapter<ChatItem, RecyclerView.ViewHolder>(ChatItemDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_SENT, VIEW_TYPE_SENT_CALL -> SentMessageViewHolder(inflater.inflate(R.layout.message_sent, parent, false))
            VIEW_TYPE_RECEIVED, VIEW_TYPE_RECEIVED_CALL -> ReceivedMessageViewHolder(inflater.inflate(R.layout.message_received, parent, false))
            VIEW_TYPE_ACTION -> ActionViewHolder(inflater.inflate(R.layout.action_message, parent, false))
            else -> throw IllegalArgumentException("Unknown viewType: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = getItem(position)

        if (holder is SentMessageViewHolder) {
            holder.bind(message)
        }

        else if (holder is ReceivedMessageViewHolder) {
            holder.bind(message)
        }

        else if(holder is ActionViewHolder){
            holder.bind(message)
        }

        // Add modest margins if you want spacing from edges
        val layoutParams = holder.itemView.layoutParams as ViewGroup.MarginLayoutParams
        layoutParams.marginStart = 40
        layoutParams.marginEnd = 40
        holder.itemView.layoutParams = layoutParams

        holder.itemView.setOnLongClickListener {
            if (
                message.isDeleted ||
                (message.text in listOf(AppConstants.MESSAGE_DELETED, AppConstants.MEDIA_DELETED))
            ) {
                return@setOnLongClickListener false
            }
            showMessageOptionsBottomSheet(message)
            true
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isEmpty()) {
            onBindViewHolder(holder, position)
            return
        }

        val changes = payloads.filterIsInstance<Set<*>>()
            .flatMap { it.filterIsInstance<String>() }
            .toSet()
        val message = getItem(position)

        when (holder) {
            is SentMessageViewHolder -> holder.bindPartial(message, changes)
            is ReceivedMessageViewHolder -> holder.bindPartial(message, changes)
        }
    }

    private fun showMessageOptionsBottomSheet(message: ChatItem) {
        val isSentByUser = message.isSentByUser
        val bottomSheet = BottomSheetDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.message_options_bottom_sheet, null)
        bottomSheet.setContentView(view)

        // Reactions
        view.findViewById<TextView>(R.id.reactionHeart).setOnClickListener {
            listener.onReactMessage(message.messageId, AppConstants.LOVE)
            bottomSheet.dismiss()
        }
        view.findViewById<TextView>(R.id.reactionLaugh).setOnClickListener {
            listener.onReactMessage(message.messageId, AppConstants.LAUGH)
            bottomSheet.dismiss()
        }
        view.findViewById<TextView>(R.id.reactionThumbsUp).setOnClickListener {
            listener.onReactMessage(message.messageId, AppConstants.THUMBS_UP)
            bottomSheet.dismiss()
        }
        view.findViewById<TextView>(R.id.reactionSurprised).setOnClickListener {
            listener.onReactMessage(message.messageId, AppConstants.SHOCK)
            bottomSheet.dismiss()
        }
        view.findViewById<TextView>(R.id.reactionSad).setOnClickListener {
            listener.onReactMessage(message.messageId, AppConstants.CRY)
            bottomSheet.dismiss()
        }
        view.findViewById<TextView>(R.id.reactionThumbsDown).setOnClickListener {
            listener.onReactMessage(message.messageId, AppConstants.THUMBS_DOWN)
            bottomSheet.dismiss()
        }

        // Menu Items
        view.findViewById<View>(R.id.actionReply).setOnClickListener {
            listener.onReplyMessage(message)
            bottomSheet.dismiss()
        }

        view.findViewById<View>(R.id.actionCopy)?.setOnClickListener {
            listener.onCopyMessage(message.text)
            bottomSheet.dismiss()
        }

        if (!isSentByUser) {
            view.findViewById<View>(R.id.actionReport)?.apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    val dialogView = LayoutInflater.from(it.context).inflate(R.layout.report_reason_dialog, null)

                    val textInputLayout = dialogView.findViewById<TextInputLayout>(R.id.text_input_layout)
                    val etReason = dialogView.findViewById<TextInputEditText>(R.id.et_report_reason)
                    val btnCancel = dialogView.findViewById<Button>(R.id.btn_cancel)
                    val btnSubmit = dialogView.findViewById<Button>(R.id.btn_submit)

                    val dialog = AlertDialog.Builder(it.context, com.cometchat.chat.R.style.ThemeOverlay_MaterialComponents_MaterialAlertDialog)
                        .setView(dialogView)
                        .setCancelable(false) // prevent outside touch dismiss, optional
                        .create()

                    btnCancel.setOnClickListener {
                        dialog.dismiss()
                    }

                    btnSubmit.setOnClickListener {
                        val reason = etReason.text?.toString()?.trim()

                        if (reason.isNullOrEmpty()) {
                            textInputLayout.error = AppConstants.REASON
                            etReason.requestFocus()
                        } else {
                            textInputLayout.error = null

                            val body = JSONObject()

                            body.put(AppConstants.MSG_ID, message.messageId)
                            body.put(AppConstants.REASON_VALUE, etReason.text.toString())

                            CometChat.callExtension(
                                "report-message", "POST", "/v1/report", body,
                                object : CometChat.CallbackListener<JSONObject?>() {
                                    override fun onSuccess(jsonObject: JSONObject?) {
                                        Toast.makeText(context, "Message Reported  successfully", Toast.LENGTH_SHORT).show()
                                        dialog.dismiss()
                                    }

                                    override fun onError(e: CometChatException?) {
                                        Log.d("ReportMessage", "Error: ${e?.code}, ${e?.message}")
                                        dialog.dismiss()
                                    }
                                })
                        }
                    }

                    dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

                    dialog.show()
                }
            }
        }
        else{
            view.findViewById<View>(R.id.actionReport)?.visibility = View.GONE
        }

        if (isSentByUser) {
            view.findViewById<View>(R.id.actionEdit).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    listener.onEditMessage(message)
                    bottomSheet.dismiss()
                }
            }

            view.findViewById<View>(R.id.actionDelete).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    listener.onDeleteMessage(message.messageId)
                    bottomSheet.dismiss()
                }
            }

            view.findViewById<View>(R.id.actionInfo).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    bottomSheet.dismiss()
                    showMessageInfoBottomSheet(message)
                }
            }
        } else {
            view.findViewById<View>(R.id.actionEdit).visibility = View.GONE
            view.findViewById<View>(R.id.actionDelete).visibility = View.GONE
            view.findViewById<View>(R.id.actionInfo).visibility = View.GONE
        }

        bottomSheet.show()
    }

    private fun showMessageInfoBottomSheet(message: ChatItem) {
        val bottomSheet = BottomSheetDialog(context)
        val view = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_info, null)
        bottomSheet.setContentView(view)

        val deliveredTextView = view.findViewById<TextView>(R.id.deliveredAtValue)
        val readTextView = view.findViewById<TextView>(R.id.readAtValue)

        deliveredTextView.text = message.deliveredAt?.let { formatTimestamp(it) } ?: AppConstants.NOT_DELIVERED
        readTextView.text = message.readAt?.let { formatTimestamp(it) } ?: AppConstants.NOT_READ

        bottomSheet.show()
    }

    fun formatTimestamp(timestamp: Long): String {
        val date = Date(timestamp * 1000) // convert seconds to milliseconds
        val sdf = SimpleDateFormat(AppConstants.DEFAULT_DATE_TIME, Locale.getDefault())
        return sdf.format(date)
    }

    override fun getItemViewType(position: Int): Int {
        val item = getItem(position)
        return when {
            item.messageType == AppConstants.GROUP_CALL || item.messageType == AppConstants.GROUP_VIDEO_CALL -> {
                if (item.isSentByUser) VIEW_TYPE_SENT_CALL else VIEW_TYPE_RECEIVED_CALL
            }
            item.messageType == AppConstants.ACTION -> VIEW_TYPE_ACTION
            item.isSentByUser -> VIEW_TYPE_SENT
            else -> VIEW_TYPE_RECEIVED
        }
    }

    fun updateMessages(newMessages: List<ChatItem>) {
        Log.d("AdapterUpdate", "Adapter notified with ${newMessages.size} messages")
        newMessages.forEach {
            Log.d("AdapterUpdate", "Msg ID: ${it.messageId}, Reactions: ${it.reactions}")
        }
        submitList(newMessages.toList())
    }

    inner class SentMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val textMessage: TextView = itemView.findViewById(R.id.textMessage)
        val imageViewMessage: ImageView = itemView.findViewById(R.id.imageViewMessage)
        val videoViewMessage: ImageView = itemView.findViewById(R.id.videoViewMessage)
        val reactionContainer: LinearLayout = itemView.findViewById(R.id.reactionContainer)
        val reactionText: TextView = itemView.findViewById(R.id.reactionText)
        val statusIcon: ImageView = itemView.findViewById(R.id.messageStatusIcon)
        val msgTime: TextView = itemView.findViewById(R.id.timeTextView)
        val file_icon: ImageView = itemView.findViewById(R.id.file_icon)
        val edited_tag: TextView = itemView.findViewById(R.id.edited_tag)
        val joinButton: Button = itemView.findViewById(R.id.call_join_button)

        fun bind(message: ChatItem) {

            val isDeleted = message.messageType?.startsWith(AppConstants.DELETED) == true
            if (isDeleted) {
                // Reset views
                textMessage.visibility = View.VISIBLE
                textMessage.text = message.text

                imageViewMessage.visibility = View.GONE
                videoViewMessage.visibility = View.GONE
                file_icon.visibility = View.GONE
                reactionContainer.visibility = View.GONE
                edited_tag.visibility = View.GONE
                statusIcon.visibility = View.GONE

                return
            }

            if (message.reactions.isNotEmpty()) {
                reactionContainer.visibility = View.VISIBLE
                reactionText.text = message.reactions.joinToString(" ")

                reactionText.setOnClickListener {
                    val userReaction = message.reactions.firstOrNull()
                    if (userReaction != null) {
                        listener.onRemoveReaction(message.messageId, userReaction)
                    }
                }
            } else {
                reactionContainer.visibility = View.GONE
                reactionText.setOnClickListener(null)
            }

            joinButton.visibility = View.GONE
            textMessage.visibility = View.GONE
            imageViewMessage.visibility = View.GONE
            videoViewMessage.visibility = View.GONE
            statusIcon.visibility = View.GONE

            msgTime.text = message.sentAt?.let { formatTimestamp(it) } ?: AppConstants.UNKNOWN

            when (message.messageType) {
                "audio" -> {
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE

                    textMessage.visibility = View.VISIBLE
                    joinButton.visibility = View.VISIBLE
                    textMessage.text = "Audio Call"

                    joinButton.setOnClickListener {
                        val intent = Intent(context, CallActivity::class.java).apply {
                            putExtra(AppConstants.CALL_TYPE, "group")
                            putExtra(AppConstants.SESSION_ID, message.sessionId)
                            putExtra(AppConstants.IS_VIDEO_CALL, false)
                        }
                        context.startActivity(intent)
                    }
                }
                "video" -> {
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE

                    textMessage.visibility = View.VISIBLE
                    joinButton.visibility = View.VISIBLE
                    textMessage.text = "Video Call"

                    joinButton.setOnClickListener {
                        val intent = Intent(context, CallActivity::class.java).apply {
                            putExtra(AppConstants.CALL_TYPE, "group")
                            putExtra(AppConstants.SESSION_ID, message.sessionId)
                            putExtra(AppConstants.IS_VIDEO_CALL, true)
                        }
                        context.startActivity(intent)
                    }
                }
                CometChatConstants.MESSAGE_TYPE_IMAGE -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE
                    imageViewMessage.visibility = View.VISIBLE
                    Picasso.get()
                        .load(message.mediaUrl)
                        .error(R.drawable.call_icon)
                        .into(imageViewMessage)
                }
                CometChatConstants.MESSAGE_TYPE_VIDEO -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    videoViewMessage.visibility = View.VISIBLE
                    textMessage.visibility = View.GONE
                    imageViewMessage.visibility = View.GONE

                    Glide.with(itemView.context)
                        .asBitmap()
                        .load(message.mediaUrl) // The video URL
                        .apply(RequestOptions().frame(1000000)) // Frame at 1 sec
                        .placeholder(R.drawable.video)
                        .error(R.drawable.video)
                        .into(videoViewMessage)
                }
                CometChatConstants.MESSAGE_TYPE_FILE -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.VISIBLE
                    textMessage.visibility = View.VISIBLE
                    textMessage.text = "${message.text}"
                }
                CometChatConstants.MESSAGE_TYPE_AUDIO -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.VISIBLE
                    textMessage.visibility = View.VISIBLE
                    textMessage.text = "${message.text}"
                }
                else -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE
                    textMessage.visibility = View.VISIBLE
                    textMessage.text = message.text

                }
            }

            if (message.edited_at != null && message.edited_at != 0L) {
                edited_tag.visibility = View.VISIBLE
            } else {
                edited_tag.visibility = View.GONE
            }

            videoViewMessage.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(message.mediaUrl), "video/*")
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(intent)
            }

            if (message.isSentByUser) {
                Log.d("Delivery_Status_Debug", "MessageId: ${message.messageId} | Status: ${message.deliveryStatus}")
                statusIcon.visibility = View.VISIBLE
                when (message.deliveryStatus) {
                    "read" -> statusIcon.setImageResource(R.drawable.read_icon)
                    "delivered" -> statusIcon.setImageResource(R.drawable.delivered_icon)
                    else -> statusIcon.setImageResource(R.drawable.sent_icon)
                }
            } else {
                statusIcon.visibility = View.GONE
            }
        }

        fun bindPartial(message: ChatItem, changes: Set<String>) {
            if ("reactions" in changes) {
                if (message.reactions.isNotEmpty()) {
                    reactionContainer.visibility = View.VISIBLE
                    reactionText.text = message.reactions.joinToString(" ")
                    reactionText.setOnClickListener {
                        val userReaction = message.reactions.firstOrNull()
                        if (userReaction != null) {
                            listener.onRemoveReaction(message.messageId, userReaction)
                        }
                    }
                } else {
                    reactionContainer.visibility = View.GONE
                    reactionText.setOnClickListener(null)
                }
            }

            if ("deliveryStatus" in changes) {
                if (message.isSentByUser) {
                    statusIcon.visibility = View.VISIBLE
                    when (message.deliveryStatus) {
                        "read" -> statusIcon.setImageResource(R.drawable.read_icon)
                        "delivered" -> statusIcon.setImageResource(R.drawable.delivered_icon)
                        else -> statusIcon.setImageResource(R.drawable.sent_icon)
                    }
                }
            }

            if ("edited" in changes) {
                if (message.edited_at != null && message.edited_at != 0L) {
                    edited_tag.visibility = View.VISIBLE
                } else {
                    edited_tag.visibility = View.GONE
                }
            }

            if ("text" in changes) {
                textMessage.text = message.text
            }
        }
    }

    inner class ReceivedMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textMessage: TextView = itemView.findViewById(R.id.textMessage)
        val imageViewMessage: ImageView = itemView.findViewById(R.id.imageViewMessage)
        val videoViewMessage: ImageView = itemView.findViewById(R.id.videoViewMessage)
        val reactionContainer: LinearLayout = itemView.findViewById(R.id.reactionContainer)
        val reactionText: TextView = itemView.findViewById(R.id.reactionText)
        val msgTime: TextView = itemView.findViewById(R.id.timeTextView)
        val file_icon: ImageView = itemView.findViewById(R.id.file_icon)
        val edited_tag: TextView = itemView.findViewById(R.id.edited_tag)
        val profile_avatar: ImageView = itemView.findViewById(R.id.iv_profile_image)
        val joinButton: Button = itemView.findViewById(R.id.call_join_button)

        fun bind(message: ChatItem) {

            val isDeleted = message.isDeleted == true
            if (isDeleted) {
                profile_avatar.visibility = View.GONE
                textMessage.visibility = View.VISIBLE
                textMessage.text = message.text

                imageViewMessage.visibility = View.GONE
                videoViewMessage.visibility = View.GONE
                file_icon.visibility = View.GONE
                reactionContainer.visibility = View.GONE
                edited_tag.visibility = View.GONE

                return
            }

            profile_avatar.visibility = View.VISIBLE
            val senderuid = message.senderUid
            CometChat.getUser(senderuid, object : CometChat.CallbackListener<User>() {
                override fun onSuccess(user: User) {
                    val avatarUrl = user.avatar
                    if (!avatarUrl.isNullOrEmpty()) {
                        Picasso.get()
                            .load(avatarUrl)
                            .placeholder(R.drawable.profile)
                            .error(R.drawable.profile)
                            .into(profile_avatar)
                    } else {
                        profile_avatar.setImageResource(R.drawable.profile)
                    }
                }

                override fun onError(e: CometChatException) {
                    Log.e("AvatarLoad", "Failed to load avatar: ${e.message}")
                }
            })

            if (message.reactions.isNotEmpty()) {
                reactionContainer.visibility = View.VISIBLE
                reactionText.text = message.reactions.joinToString(" ")
                // Add click listener for reaction removal (user's own reaction)
                reactionText.setOnClickListener {
                    val userReaction = message.reactions.firstOrNull() // Simplified
                    if (userReaction != null) {
                        listener.onRemoveReaction(message.messageId!!, userReaction)
                    }
                }
            } else {
                reactionContainer.visibility = View.GONE
                reactionText.setOnClickListener(null)
            }

            // Reset all views
            joinButton.visibility = View.GONE
            textMessage.visibility = View.GONE
            imageViewMessage.visibility = View.GONE
            videoViewMessage.visibility = View.GONE

            msgTime.text = message.sentAt?.let { formatTimestamp(it) } ?: "Unknown time"
            // Show correct message type
            when (message.messageType) {
                "audio" -> {
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE

                    textMessage.visibility = View.VISIBLE
                    joinButton.visibility = View.VISIBLE
                    textMessage.text = "${message.callType?.replaceFirstChar { it.uppercase() }} Call"

                    joinButton.setOnClickListener {
                        val intent = Intent(context, CallActivity::class.java).apply {
                            putExtra(AppConstants.CALL_TYPE, "group")
                            putExtra(AppConstants.SESSION_ID, message.sessionId)
                            putExtra(AppConstants.IS_VIDEO_CALL, false)
                        }
                        context.startActivity(intent)
                    }
                }
                "video" -> {
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE

                    textMessage.visibility = View.VISIBLE
                    joinButton.visibility = View.VISIBLE
                    textMessage.text = "${message.callType?.replaceFirstChar { it.uppercase() }} Call"

                    joinButton.setOnClickListener {
                        val intent = Intent(context, CallActivity::class.java).apply {
                            putExtra(AppConstants.CALL_TYPE, "group")
                            putExtra(AppConstants.SESSION_ID, message.sessionId)
                            putExtra(AppConstants.IS_VIDEO_CALL, true)
                        }
                        context.startActivity(intent)
                    }
                }
                CometChatConstants.MESSAGE_TYPE_IMAGE -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE
                    imageViewMessage.visibility = View.VISIBLE
                    Picasso.get()
                        .load(message.mediaUrl)
                        .error(R.drawable.call_icon)
                        .into(imageViewMessage)
                }
                CometChatConstants.MESSAGE_TYPE_VIDEO -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    videoViewMessage.visibility = View.VISIBLE
                    textMessage.visibility = View.GONE
                    imageViewMessage.visibility = View.GONE

                    Glide.with(itemView.context)
                        .asBitmap()
                        .load(message.mediaUrl) // The video URL
                        .apply(RequestOptions().frame(1000000)) // Frame at 1 sec
                        .placeholder(R.drawable.video)
                        .error(R.drawable.video)
                        .into(videoViewMessage)
                }
                CometChatConstants.MESSAGE_TYPE_FILE -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.VISIBLE
                    textMessage.visibility = View.VISIBLE
                    textMessage.text = "${message.text}"
                }
                CometChatConstants.MESSAGE_TYPE_AUDIO -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.VISIBLE
                    textMessage.visibility = View.VISIBLE
                    textMessage.text = "${message.text}"
                }
                else -> {
                    joinButton.visibility = View.GONE
                    edited_tag.visibility = View.GONE
                    file_icon.visibility = View.GONE
                    textMessage.visibility = View.VISIBLE
                    textMessage.text = message.text
                }
            }

            if (message.edited_at != null && message.edited_at != 0L) {
                edited_tag.visibility = View.VISIBLE
            } else {
                edited_tag.visibility = View.GONE
            }

            videoViewMessage.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(message.mediaUrl), "video/*")
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(intent)
            }
        }

        fun bindPartial(message: ChatItem, changes: Set<String>) {
            if ("reactions" in changes) {
                if (message.reactions.isNotEmpty()) {
                    reactionContainer.visibility = View.VISIBLE
                    reactionText.text = message.reactions.joinToString(" ")
                    reactionText.setOnClickListener {
                        val userReaction = message.reactions.firstOrNull()
                        if (userReaction != null) {
                            listener.onRemoveReaction(message.messageId, userReaction)
                        }
                    }
                } else {
                    reactionContainer.visibility = View.GONE
                    reactionText.setOnClickListener(null)
                }
            }

            if ("edited" in changes) {
                if (message.edited_at != null && message.edited_at != 0L) {
                    edited_tag.visibility = View.VISIBLE
                } else {
                    edited_tag.visibility = View.GONE
                }
            }

            if ("text" in changes) {
                textMessage.text = message.text
            }
        }
    }

    inner class ActionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val actionText: TextView = view.findViewById(R.id.actionMessageText)
        fun bind(item: ChatItem) {
            actionText.text = item.text
        }
    }

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2
        private const val VIEW_TYPE_ACTION = 3
        private const val VIEW_TYPE_SENT_CALL = 4
        private const val VIEW_TYPE_RECEIVED_CALL = 5
    }
}
