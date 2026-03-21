package com.example.whatsapp_sdk_clone.adapters

import android.view.*
import androidx.recyclerview.widget.RecyclerView
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.data.model.GroupItem
import com.example.whatsapp_sdk_clone.databinding.ChatItemBinding
import com.squareup.picasso.Picasso

class GroupsAdapter(
    private var groupList: List<GroupItem>,
    private val listener: OnGroupClickListener
) : RecyclerView.Adapter<GroupsAdapter.GroupViewHolder>() {

    inner class GroupViewHolder(private val binding: ChatItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(group: GroupItem) {
            binding.textUsername.text = group.name

            binding.unreadMsgCount.apply {
                if (!group.joined) {
                    visibility = View.VISIBLE
                    text = "Join"

                    // Set width programmatically
                    val params = layoutParams
                    params.width = ViewGroup.LayoutParams.WRAP_CONTENT
                    minimumWidth = (48 * context.resources.displayMetrics.density).toInt() // 48dp
                    textSize = 14f
                    layoutParams = params
                } else {
                    visibility = View.GONE
                }
            }

            if (group.joined) {
                binding.lastMessageTime.visibility = View.GONE
                binding.textLastMessage.visibility = View.VISIBLE
                binding.textLastMessage.text = group.lastMessage
                binding.unreadMsgCount.visibility = View.GONE
            } else {
                binding.lastMessageTime.visibility = View.GONE
                binding.textLastMessage.visibility = View.GONE
                binding.unreadMsgCount.visibility = View.VISIBLE
                binding.unreadMsgCount.text = "Join"
            }

            if (!group.avatar.isNullOrBlank()) {
                Picasso.get().load(group.avatar)
                    .placeholder(R.drawable.group_icon)
                    .into(binding.imageAvatar)
            } else {
                binding.imageAvatar.setImageResource(R.drawable.group_icon)
            }

            binding.root.setOnClickListener {
                if (group.joined) {
                    listener.onGroupClicked(group)
                } else {
                    listener.onJoinGroupClicked(group)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val binding = ChatItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GroupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        holder.bind(groupList[position])
    }

    override fun getItemCount(): Int = groupList.size

    fun updateGroupList(newGroups: List<GroupItem>) {
        groupList = newGroups
        notifyDataSetChanged()
    }

    interface OnGroupClickListener {
        fun onGroupClicked(group: GroupItem)
        fun onJoinGroupClicked(group: GroupItem)
    }
}