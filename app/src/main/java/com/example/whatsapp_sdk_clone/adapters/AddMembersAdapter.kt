package com.example.whatsapp_sdk_clone.adapters

import android.view.*
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.databinding.UserItemLayoutBinding

class AddMembersAdapter(private val users: List<User>) : RecyclerView.Adapter<AddMembersAdapter.UserViewHolder>() {

    private val selectedUsers = mutableSetOf<User>()

    inner class UserViewHolder(val binding: UserItemLayoutBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(user: User) {
            binding.usernameText.text = user.name
            binding.checkboxSelect.isChecked = selectedUsers.contains(user)

            binding.checkboxSelect.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) selectedUsers.add(user) else selectedUsers.remove(user)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = UserItemLayoutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(users[position])
    }

    override fun getItemCount() = users.size

    fun getSelectedUsers(): List<User> = selectedUsers.toList()
}