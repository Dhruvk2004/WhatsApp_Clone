package com.example.whatsapp_sdk_clone.adapters

import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.squareup.picasso.Picasso

class UsersSelectAdapter(
    private val users: List<User>,
    private val alreadyMembers: List<String> // pass existing group member UIDs here
) : RecyclerView.Adapter<UsersSelectAdapter.UserViewHolder>() {

    val selectedUsers = mutableSetOf<String>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.user_item_layout, parent, false)
        return UserViewHolder(view)
    }

    override fun getItemCount(): Int = users.size

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(users[position])
    }

    inner class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val avatar = itemView.findViewById<ImageView>(R.id.user_avatar)
        private val name = itemView.findViewById<TextView>(R.id.username_text)
        private val checkbox = itemView.findViewById<CheckBox>(R.id.checkbox_select)
        private val status = itemView.findViewById<TextView>(R.id.status_text)

        fun bind(user: User) {
            name.text = user.name

            // Load avatar
            if (!user.avatar.isNullOrEmpty()) {
                Picasso.get()
                    .load(user.avatar)
                    .placeholder(R.drawable.profile)
                    .into(avatar)
            } else {
                avatar.setImageResource(R.drawable.profile)
            }

            // Reset click listener
            itemView.setOnClickListener(null)

            if (alreadyMembers.contains(user.uid)) {
                checkbox.visibility = View.GONE
                status.visibility = View.VISIBLE
                status.text = "Already in group"
            } else {
                checkbox.visibility = View.VISIBLE
                status.visibility = View.GONE

                checkbox.setOnCheckedChangeListener(null)
                checkbox.isChecked = selectedUsers.contains(user.uid)

                // Toggle selection on row click
                itemView.setOnClickListener {
                    if (selectedUsers.contains(user.uid)) {
                        selectedUsers.remove(user.uid)
                        checkbox.isChecked = false
                    } else {
                        selectedUsers.add(user.uid)
                        checkbox.isChecked = true
                    }
                }

                // Also handle direct checkbox change
                checkbox.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) selectedUsers.add(user.uid)
                    else selectedUsers.remove(user.uid)
                }
            }
        }
    }
}