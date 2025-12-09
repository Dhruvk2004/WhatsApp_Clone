package com.example.whatsapp_sdk_clone.adapters

import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.calls.constants.CometChatCallsConstants
import com.cometchat.calls.model.CallLog
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.squareup.picasso.Picasso

class CallLogsAdapter(private val callLogs: List<CallLog>) :
    RecyclerView.Adapter<CallLogsAdapter.CallLogViewHolder>() {

    inner class CallLogViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: ImageView = view.findViewById(R.id.image_avatar)
        val username: TextView = view.findViewById(R.id.text_username)
        val time: TextView = view.findViewById(R.id.text_time)
        val callTypeIcon: ImageView = view.findViewById(R.id.icon_call_type)
        val callDirectionIcon: ImageView = view.findViewById(R.id.image_call_type)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CallLogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.call_log_item, parent, false)
        return CallLogViewHolder(view)
    }

    override fun getItemCount(): Int {
        return callLogs.size
    }

    override fun onBindViewHolder(holder: CallLogViewHolder, position: Int) {
        val log = callLogs[position]
        val loggedInUserId = CometChat.getLoggedInUser()?.uid

        val initializerStr = log.initiator.toString()
        val receiverStr = log.receiver.toString()

        fun extractField(value: String, field: String): String {
            val regex = Regex("$field='(.*?)'")
            return regex.find(value)?.groupValues?.get(1) ?: AppConstants.UNKNOWN
        }

        val initiatorUid = extractField(initializerStr, AppConstants.UID)
        val initiatorName = extractField(initializerStr, AppConstants.NAME)
        val initiatorAvatar = extractField(initializerStr, AppConstants.AVATAR)

        val receiverUid = extractField(receiverStr, AppConstants.UID)
        val receiverName = extractField(receiverStr, AppConstants.NAME)
        val receiverAvatar = extractField(receiverStr, AppConstants.AVATAR)

        // Decide which user to show
        val isOutgoing = initiatorUid == loggedInUserId
        val name = if (isOutgoing) receiverName else initiatorName
        val avatar = if (isOutgoing) receiverAvatar else initiatorAvatar

        holder.username.text = name

        if (avatar.isNotBlank()) {
            Picasso.get()
                .load(avatar)
                .placeholder(R.drawable.profile)
                .error(R.drawable.profile)
                .into(holder.avatar)
        } else {
            holder.avatar.setImageResource(R.drawable.profile)
        }

        // Call direction icon
        val directionIcon = when {
            log.status == CometChatCallsConstants.CALL_STATUS_UNANSWERED -> R.drawable.missed_call
            isOutgoing -> R.drawable.outgoing_call
            else -> R.drawable.incoming_call
        }
        holder.callDirectionIcon.setImageResource(directionIcon)

        // Call type icon
        val callTypeIcon = when (log.type) {
            CometChatConstants.CALL_TYPE_VIDEO -> R.drawable.video
            CometChatConstants.CALL_TYPE_AUDIO -> R.drawable.call_icon
            else -> R.drawable.call_icon
        }
        holder.callTypeIcon.setImageResource(callTypeIcon)

        // Show duration (totalDuration)
        holder.time.text = log.totalDuration ?: AppConstants.DEFAULT_TIME
    }
}