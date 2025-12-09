package com.example.whatsapp_sdk_clone.adapters

import android.annotation.SuppressLint
import android.view.*
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.chat.constants.CometChatConstants
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.data.model.UserItem
import com.example.whatsapp_sdk_clone.databinding.ChatItemBinding
import com.squareup.picasso.Picasso

class UsersAdapter(
    private var userList: List<UserItem>,
    private var listener: OnUserClickListener,
    private val showLastMessage: Boolean = true
) : RecyclerView.Adapter<UsersAdapter.UserViewHolder>() {

    inner class UserViewHolder(private val binding: ChatItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(user: UserItem) {
            binding.textUsername.text = user.name

            if (user.status == CometChatConstants.USER_STATUS_ONLINE) {
                binding.onlineBadgeIcon.visibility = View.VISIBLE
            } else {
                binding.onlineBadgeIcon.visibility = View.GONE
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
                val params = binding.textUsername.layoutParams as ViewGroup.MarginLayoutParams
                params.topMargin = 0
                binding.textUsername.layoutParams = params
            } else {
                binding.textLastMessage.visibility = View.GONE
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
                listener.onUserLongClicked(it,user)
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

