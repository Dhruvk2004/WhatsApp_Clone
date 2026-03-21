package com.example.whatsapp_sdk_clone.adapters

import android.view.*
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.chat.constants.CometChatConstants
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.data.model.UserItem
import com.example.whatsapp_sdk_clone.databinding.ChatItemBinding
import com.squareup.picasso.Picasso
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class UsersAdapter(
    private var userList: List<UserItem>,
    private var listener: OnUserClickListener,
    private val showLastMessage: Boolean = true
) : RecyclerView.Adapter<UsersAdapter.UserViewHolder>() {

    fun formatMessageTime(timestamp: Long): String {
        if (timestamp == 0L) return ""

        val messageDate = Calendar.getInstance().apply {
            timeInMillis = timestamp
        }

        val now = Calendar.getInstance()

        return when {
            isSameDay(messageDate, now) -> {
                SimpleDateFormat("hh:mm a", Locale.getDefault()).format(messageDate.time)
            }

            isYesterday(messageDate, now) -> {
                "Yesterday"
            }

            else -> {
                SimpleDateFormat("dd MMM", Locale.getDefault()).format(messageDate.time)
            }
        }
    }

    fun isSameDay(c1: Calendar, c2: Calendar): Boolean {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    fun isYesterday(messageDate: Calendar, now: Calendar): Boolean {
        val yesterday = now.clone() as Calendar
        yesterday.add(Calendar.DAY_OF_YEAR, -1)
        return isSameDay(messageDate, yesterday)
    }

    inner class UserViewHolder(private val binding: ChatItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(user: UserItem) {
            binding.textUsername.text = user.name

            binding.onlineBadgeIcon.visibility = if (user.status == CometChatConstants.USER_STATUS_ONLINE) {
                View.VISIBLE
            } else {
                View.GONE
            }

            if (user.unreadMessageCount > 0) {
                binding.unreadMsgCount.visibility = View.VISIBLE
                binding.unreadMsgCount.text = user.unreadMessageCount.toString()
            } else {
                binding.unreadMsgCount.visibility = View.GONE
            }

            if (showLastMessage) {
                binding.textLastMessage.visibility = View.VISIBLE
                binding.textLastMessage.text = user.lastMessage

                if (user.unreadMessageCount > 0) {
                    binding.lastMessageTime.visibility = View.GONE
                } else {
                    binding.lastMessageTime.text = formatMessageTime(user.lastMessageTime)
                    binding.lastMessageTime.visibility = if (user.lastMessageTime == 0L) View.GONE else View.VISIBLE
                }

                val params = binding.textUsername.layoutParams as ViewGroup.MarginLayoutParams
                params.topMargin = 0
                binding.textUsername.layoutParams = params
            } else {
                binding.textLastMessage.visibility = View.GONE
                binding.lastMessageTime.visibility = View.GONE
                val params = binding.textUsername.layoutParams as ViewGroup.MarginLayoutParams
                val scale = binding.root.context.resources.displayMetrics.density
                params.topMargin = (10 * scale + 0.5f).toInt()
                binding.textUsername.layoutParams = params
            }

            if (!user.avatar.isNullOrBlank()) {
                Picasso.get()
                    .load(user.avatar)
                    .placeholder(R.drawable.profile)
                    .error(R.drawable.call_icon)
                    .into(binding.imageAvatar)
            } else {
                binding.imageAvatar.setImageResource(R.drawable.profile)
            }

            binding.root.setOnClickListener {
                listener.onUserClicked(user)
            }
            binding.root.setOnLongClickListener {
                listener.onUserLongClicked(it, user)
                true
            }
        }

    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ChatItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(userList[position])
    }

    override fun getItemCount(): Int = userList.size

    fun updateUserList(newUsers: List<UserItem>) {
        userList = newUsers
        notifyDataSetChanged()
    }

    interface OnUserClickListener {
        fun onUserClicked(user: UserItem)
        fun onUserLongClicked(view: View, user: UserItem)
    }

}

