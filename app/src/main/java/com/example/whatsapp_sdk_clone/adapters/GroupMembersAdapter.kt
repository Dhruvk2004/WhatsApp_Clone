package com.example.whatsapp_sdk_clone.adapters

import android.util.Log
import android.view.*
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.data.model.GroupMemberItem
import com.example.whatsapp_sdk_clone.databinding.GroupMemberItemBinding
import com.squareup.picasso.Picasso

class GroupMembersAdapter(
    private var members: List<GroupMemberItem>,
    private val isCurrentUserAdmin: Boolean,
    private val longClickListener: (GroupMemberItem, View) -> Unit
) : RecyclerView.Adapter<GroupMembersAdapter.MemberViewHolder>() {

    inner class MemberViewHolder(private val binding: GroupMemberItemBinding) : RecyclerView.ViewHolder(binding.root) {

        init {
            if (isCurrentUserAdmin) {
                binding.root.setOnLongClickListener {
                    val position = adapterPosition
                    if (position != RecyclerView.NO_POSITION) {
                        longClickListener(members[position], it)
                    }
                    true
                }
            } else {
            }
        }

        fun bind(member: GroupMemberItem) {
            val loggedInUid = CometChat.getLoggedInUser()?.uid
            binding.textUsername.text =
                if (loggedInUid == member.uid) "${member.name} (You)" else member.name

            // Avatar
            if (!member.avatar.isNullOrEmpty()) {
                Picasso.get()
                    .load(member.avatar)
                    .placeholder(R.drawable.profile)
                    .error(R.drawable.profile)
                    .into(binding.imageAvatar)
            } else {
                binding.imageAvatar.setImageResource(R.drawable.profile)
            }

            // Online badge
            binding.onlineBadgeIcon.visibility =
                if (member.status == CometChatConstants.USER_STATUS_ONLINE) View.VISIBLE else View.GONE

            // 💡 Forcefully reset scope view each time
            if (member.scope.equals(CometChatConstants.SCOPE_PARTICIPANT, ignoreCase = true)) {
                binding.textMemberScope.visibility = View.GONE
            } else {
                binding.textMemberScope.text = member.scope.replaceFirstChar { it.uppercaseChar() }
                binding.textMemberScope.visibility = View.VISIBLE
            }
        }
    }

    fun updateMembers(newList: List<GroupMemberItem>) {
        members = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = GroupMemberItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        Log.d("AdapterLog", "Binding member: ${members[position].name}")
        holder.bind(members[position])
    }

    override fun getItemCount() = members.size
}