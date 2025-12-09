package com.example.whatsapp_sdk_clone.ui.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.core.GroupMembersRequest
import com.cometchat.chat.core.UsersRequest
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.Action
import com.cometchat.chat.models.Group
import com.cometchat.chat.models.GroupMember
import com.cometchat.chat.models.User
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.adapters.GroupMembersAdapter
import com.example.whatsapp_sdk_clone.adapters.UsersSelectAdapter
import com.example.whatsapp_sdk_clone.data.model.GroupMemberItem
import com.example.whatsapp_sdk_clone.databinding.ActivityGroupInfoBinding
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.squareup.picasso.Picasso

class GroupInfoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupInfoBinding
    private lateinit var adapter: GroupMembersAdapter
    private val alreadyGroupMemberUids = mutableListOf<String>()
    private lateinit var usersSelectAdapter: UsersSelectAdapter
    private val memberList = mutableListOf<GroupMemberItem>()
    var guid: String = ""

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityGroupInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val groupName = intent.getStringExtra(AppConstants.GROUP_NAME) ?: "Unnamed Group"
        val groupAvatar = intent.getStringExtra(AppConstants.GROUP_AVATAR)
        guid = intent.getStringExtra(AppConstants.GROUP_UID) ?: return

        binding.tvGroupName.text = groupName
        if (!groupAvatar.isNullOrBlank()) {
            Picasso.get()
                .load(groupAvatar)
                .placeholder(R.drawable.group_icon)
                .error(R.drawable.group_icon)
                .into(binding.ivProfileImage)
        } else {
            binding.ivProfileImage.setImageResource(R.drawable.group_icon)
        }

        binding.backArrow.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.llExitGroup.setOnClickListener {
            val currentUserUid = CometChat.getLoggedInUser()?.uid
            val currentUserScope = memberList.find { it.uid == currentUserUid }?.scope

            if (currentUserScope == CometChatConstants.SCOPE_ADMIN) {
                Toast.makeText(this, "You are an admin. You cannot leave the group directly.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val dialogView = layoutInflater.inflate(R.layout.dialog_leave_group, null)

            val leaveDialog = AlertDialog.Builder(this)
                .setView(dialogView)
                .create()

            val btnCancel = dialogView.findViewById<Button>(R.id.btnCancel)
            val btnYes = dialogView.findViewById<Button>(R.id.btnYes)

            btnCancel.setOnClickListener {
                leaveDialog.dismiss()
            }

            btnYes.setOnClickListener {
                CometChat.leaveGroup(guid, object : CometChat.CallbackListener<String>() {
                    override fun onSuccess(p0: String?) {
                        Toast.makeText(this@GroupInfoActivity, "Left group successfully", Toast.LENGTH_SHORT).show()
                        finish()
                    }

                    override fun onError(e: CometChatException?) {
                        Log.e("GroupExit", "Failed to leave group: ${e?.message}")
                    }
                })
                leaveDialog.dismiss()
            }

            leaveDialog.window?.setBackgroundDrawableResource(R.drawable.dialog_bg)
            leaveDialog.show()
        }

        binding.llAddMember.setOnClickListener {
            val bottomSheet = BottomSheetDialog(this)
            val view = layoutInflater.inflate(R.layout.add_group_members, null)
            bottomSheet.setContentView(view)

            val layout_btn = view.findViewById<Button>(R.id.btn_create_group)
            layout_btn.text = "Add Members"

            layout_btn.setOnClickListener {
                val selectedUids = usersSelectAdapter.selectedUsers.toList()

                val members = selectedUids.map {
                    GroupMember(it, CometChatConstants.SCOPE_PARTICIPANT)
                }

                CometChat.addMembersToGroup(guid, members, null, object : CometChat.CallbackListener<HashMap<String, String>>() {
                    override fun onSuccess(result: HashMap<String, String>?) {
                        Log.d("AddMembers", "Success: $result")
                        fetchGroupMembers(guid)
                        bottomSheet.dismiss()
                    }

                    override fun onError(e: CometChatException?) {
                        Log.e("AddMembers", "Error: ${e?.message}")
                    }
                })
            }

            val recycler = view.findViewById<RecyclerView>(R.id.recycler_view_users)
            recycler.layoutManager = LinearLayoutManager(this)

            // Fetch all users using UserRequest
            val userRequest = UsersRequest.UsersRequestBuilder()
                .setLimit(50)
                .build()

            userRequest.fetchNext(object : CometChat.CallbackListener<List<User>>() {
                override fun onSuccess(users: List<User>) {
                    usersSelectAdapter = UsersSelectAdapter(users, alreadyGroupMemberUids)
                    recycler.adapter = usersSelectAdapter
                }

                override fun onError(e: CometChatException) {
                    Log.d("GroupInfoActivity", "Failed to fetch users: ${e.message}")
                }
            })

            bottomSheet.show()
        }

        binding.llDeleteGroup.setOnClickListener {
            Log.d("GroupInfoActiivty", "Delete Group clicked")
            val dialogBuilder = AlertDialog.Builder(this@GroupInfoActivity, R.style.CustomAlertDialog)

            // Create custom view for the dialog
            val dialogView = LayoutInflater.from(this@GroupInfoActivity)
                .inflate(R.layout.dialog_delete_group, null)

            // Set up the dialog
            val dialog = dialogBuilder
                .setView(dialogView)
                .setCancelable(true)
                .create()

            // Configure dialog window
            dialog.window?.apply {
                setBackgroundDrawableResource(R.drawable.dialog_bg)
            }

            // Find views in custom layout
            val titleText = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
            val messageText = dialogView.findViewById<TextView>(R.id.tvDialogMessage)
            val deleteButton = dialogView.findViewById<MaterialButton>(R.id.btnDelete)
            val cancelButton = dialogView.findViewById<MaterialButton>(R.id.btnCancel)
            val iconView = dialogView.findViewById<ImageView>(R.id.ivDialogIcon)

            // Set content
            titleText.text = "Delete Group"
            messageText.text = "Are you sure you want to delete this group ?"
            iconView.setImageResource(R.drawable.private_icon)

            // Handle delete button click
            deleteButton.setOnClickListener {
                val GUID = guid
                CometChat.deleteGroup(GUID, object : CometChat.CallbackListener<String>() {
                    override fun onSuccess(p0: String?) {
                        runOnUiThread {
                            dialog.dismiss()

                            // Show success message with custom styling
                            val successToast = Toast.makeText(
                                this@GroupInfoActivity,
                                "Group deleted successfully",
                                Toast.LENGTH_SHORT
                            )
                            successToast.show()

                            // Navigate with smooth transition
                            val intent = Intent(this@GroupInfoActivity, HomeActivity::class.java)
                            intent.putExtra(AppConstants.NAVIGATE_TO, "groups")
                            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            startActivity(intent)

                            finish()
                        }
                    }

                    override fun onError(p0: CometChatException?) {
                        runOnUiThread {
                            // Reset button statesAnkit
                            deleteButton.isEnabled = true
                            cancelButton.isEnabled = true
                            deleteButton.text = "Delete"

                            Log.e("GroupDelete", "Group delete failed: ${p0?.message}")

                            // Show error with custom styling
                            val errorMessage = p0?.message ?: "Unknown error occurred"
                            Toast.makeText(
                                this@GroupInfoActivity,
                                "Failed to delete group: $errorMessage",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                })
            }

            // Handle cancel button click
            cancelButton.setOnClickListener {
                dialog.dismiss()
            }

            // Show dialog with fade-in animation
            dialog.show()
        }

        binding.rvMembers.layoutManager = LinearLayoutManager(this)

        fetchGroupMembers(guid)
    }

    override fun onResume() {
        super.onResume()
        CometChat.addGroupListener(AppConstants.GROUP_LISTENER, object : CometChat.GroupListener() {
            override fun onGroupMemberScopeChanged(
                action: Action,
                updatedBy: User,
                updatedUser: User,
                scopeChangedTo: String,
                scopeChangedFrom: String,
                group: Group
            ) {
                if (group.guid == guid) {
                    val index = memberList.indexOfFirst { it.uid == updatedUser.uid }
                    if (index != -1) {
                        memberList[index] = memberList[index].copy(scope = scopeChangedTo)
                        runOnUiThread { adapter.notifyItemChanged(index) }
                    }
                }
            }

            override fun onMemberAddedToGroup(p0: Action?, p1: User?, p2: User?, p3: Group?) {
                if (p3?.guid == guid) {
                    fetchGroupMembers(guid)
                }
            }

            override fun onGroupMemberJoined(p0: Action?, p1: User?, p2: Group?) {
                super.onGroupMemberJoined(p0, p1, p2)
                if (p2?.guid == guid) {
                    fetchGroupMembers(guid)
                }
            }

            override fun onGroupMemberKicked(p0: Action?, p1: User?, p2: User?, p3: Group?) {
                if (p3?.guid == guid) {
                    fetchGroupMembers(guid)
                }
            }

            override fun onGroupMemberBanned(p0: Action?, p1: User?, p2: User?, p3: Group?) {
                if (p3?.guid == guid) {
                    fetchGroupMembers(guid)
                }
            }

            override fun onGroupMemberLeft(p0: Action?, p1: User?, p2: Group?) {
                super.onGroupMemberLeft(p0, p1, p2)
                if (p2?.guid == guid) {
                    fetchGroupMembers(guid)
                }
            }

            override fun onGroupMemberUnbanned(p0: Action?, p1: User?, p2: User?, p3: Group?) {
                if (p3?.guid == guid) {
                    fetchGroupMembers(guid)
                }
            }
        })
    }

    override fun onPause() {
        super.onPause()
        Log.d("GroupInfoActivity", "Removing Group Listener")
        CometChat.removeGroupListener("GroupInfoListener")
    }

    private fun fetchGroupMembers(guid: String) {
        val request = GroupMembersRequest.GroupMembersRequestBuilder(guid)
            .setLimit(100)
            .build()

        request.fetchNext(object : CometChat.CallbackListener<List<GroupMember>>() {
            override fun onSuccess(members: List<GroupMember>) {
                alreadyGroupMemberUids.clear()
                alreadyGroupMemberUids.addAll(members.map { it.uid })

                Log.d("Group Members", "$members")

                binding.tvMemberCount.text = "${members.size} Members"

                Log.d("Group Members fetched", members.toString())
                val updatedList = members.map {
                    GroupMemberItem(
                        uid = it.uid,
                        name = it.name ?: it.uid,
                        avatar = it.avatar,
                        scope = it.scope,
                        status = it.status ?: CometChatConstants.USER_STATUS_OFFLINE
                    )
                }

                memberList.clear()
                memberList.addAll(updatedList)

                val currentUid = CometChat.getLoggedInUser()?.uid
                val currentScope = updatedList.find { it.uid == currentUid }?.scope ?: ""
                val isAdmin = currentScope == CometChatConstants.SCOPE_ADMIN

                runOnUiThread {
                    binding.llAddMember.visibility = if (isAdmin) View.VISIBLE else View.GONE
                    binding.llDeleteGroup.visibility = if (isAdmin) View.VISIBLE else View.GONE

                    if (!isAdmin) {
                        // If not admin, adjust remaining button weights to center
                        val params1 = binding.llVoiceCall.layoutParams as LinearLayout.LayoutParams
                        val params2 = binding.llVideoCall.layoutParams as LinearLayout.LayoutParams

                        params1.weight = 1f
                        params2.weight = 1f

                        binding.llVoiceCall.layoutParams = params1
                        binding.llVideoCall.layoutParams = params2

                        // Set ll_action_buttons weightSum to 2 instead of 3
                        binding.llActionButtons.weightSum = 2f
                    } else {
                        // Reset weights to original
                        val params1 = binding.llVoiceCall.layoutParams as LinearLayout.LayoutParams
                        val params2 = binding.llVideoCall.layoutParams as LinearLayout.LayoutParams
                        val params3 = binding.llAddMember.layoutParams as LinearLayout.LayoutParams

                        params1.weight = 1f
                        params2.weight = 1f
                        params3.weight = 1f

                        binding.llVoiceCall.layoutParams = params1
                        binding.llVideoCall.layoutParams = params2
                        binding.llAddMember.layoutParams = params3

                        binding.llActionButtons.weightSum = 3f
                    }

                    adapter = GroupMembersAdapter(
                        members = memberList,
                        isCurrentUserAdmin = isAdmin,
                        longClickListener = { member, view ->
                            if (member.uid != currentUid) {
                                showScopeChangeMenu(member, view)
                            }
                        }
                    )
                    binding.rvMembers.adapter = adapter
                    adapter.notifyDataSetChanged()
                }

            }

            override fun onError(e: CometChatException) {
                Log.e("GroupInfoActivity", "Failed to fetch group members: ${e.message}")
            }
        })
    }

    private fun showScopeChangeMenu(member: GroupMemberItem, anchorView: View) {
        Log.d("GroupInfo", "Showing popup for: ${member.name}")
        val popupMenu = PopupMenu(this, anchorView)
        val menu = popupMenu.menu

        menu.add("Change Scope")
        menu.add("Kick")
        menu.add("Ban")

        popupMenu.setOnMenuItemClickListener { menuItem ->
            when (menuItem.title) {
                "Change Scope" -> showScopeSelectionDialog(member)
                "Kick" -> kickGroupMember(member)
                "Ban" -> banGroupMember(member)
            }
            true
        }

        popupMenu.show()
    }

    private fun kickGroupMember(member: GroupMemberItem) {
        CometChat.kickGroupMember(member.uid, guid, object : CometChat.CallbackListener<String>() {
            override fun onSuccess(result: String?) {
                Toast.makeText(this@GroupInfoActivity, "${member.name} has been kicked", Toast.LENGTH_SHORT).show()
                fetchGroupMembers(guid)
            }

            override fun onError(e: CometChatException?) {
                Log.e("GroupInfoActivity", "Kick failed: ${e?.message}")
                Toast.makeText(this@GroupInfoActivity, "${e?.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun banGroupMember(member: GroupMemberItem) {
        CometChat.banGroupMember(member.uid, guid, object : CometChat.CallbackListener<String>() {
            override fun onSuccess(result: String?) {
                Toast.makeText(this@GroupInfoActivity, "${member.name} has been banned", Toast.LENGTH_SHORT).show()
                fetchGroupMembers(guid)
            }

            override fun onError(e: CometChatException?) {
                Log.e("GroupInfoActivity", "Ban failed: ${e?.message}")
                Toast.makeText(this@GroupInfoActivity, "${e?.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    @SuppressLint("MissingInflatedId")
    private fun showScopeSelectionDialog(member: GroupMemberItem) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_scope_selection, null)

        val radioGroup = dialogView.findViewById<RadioGroup>(R.id.rgRoles)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancel)
        val btnConfirm = dialogView.findViewById<AppCompatButton>(R.id.btnConfirm)
        val title = dialogView.findViewById<TextView>(R.id.scope_title)

        // Set dialog title dynamically
        title.text = "Change Scope for ${member.name}"

        when (member.scope) {
            CometChatConstants.SCOPE_ADMIN -> {
                radioGroup.check(R.id.rbAdmin)
            }
            CometChatConstants.SCOPE_MODERATOR -> {
                radioGroup.check(R.id.rbModerator)
            }
            CometChatConstants.SCOPE_PARTICIPANT -> {
                radioGroup.check(R.id.rbParticipant)
            }
            else -> {
            }
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm.setOnClickListener {
            val selectedScope = when (radioGroup.checkedRadioButtonId) {
                R.id.rbAdmin -> CometChatConstants.SCOPE_ADMIN
                R.id.rbModerator -> CometChatConstants.SCOPE_MODERATOR
                R.id.rbParticipant -> CometChatConstants.SCOPE_PARTICIPANT
                else -> member.scope
            }

            updateMemberScope(member, selectedScope)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateMemberScope(member: GroupMemberItem, newScope: String) {
        CometChat.updateGroupMemberScope(
            member.uid,
            guid,
            newScope,
            object : CometChat.CallbackListener<String>() {
                override fun onSuccess(result: String?) {
                    Toast.makeText(
                        this@GroupInfoActivity,
                        "${member.name} is now $newScope",
                        Toast.LENGTH_SHORT
                    ).show()

                    Handler(Looper.getMainLooper()).postDelayed({
                        fetchGroupMembers(guid)
                    }, 1000)
                }

                override fun onError(e: CometChatException?) {
                    Log.e(
                        "ScopeUpdate",
                        "Failed: Could not change scope for member=${member.uid}, newScope=$newScope, error=${e?.message}, code=${e?.code}"
                    )
                }
            }
        )
    }
}