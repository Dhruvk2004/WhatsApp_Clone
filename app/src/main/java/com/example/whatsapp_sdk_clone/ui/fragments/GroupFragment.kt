package com.example.whatsapp_sdk_clone.ui.fragments

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.cometchat.chat.constants.CometChatConstants
import com.cometchat.chat.core.CometChat
import com.cometchat.chat.core.GroupsRequest
import com.cometchat.chat.exceptions.CometChatException
import com.cometchat.chat.models.BaseMessage
import com.cometchat.chat.models.CustomMessage
import com.cometchat.chat.models.Group
import com.cometchat.chat.models.MediaMessage
import com.cometchat.chat.models.TextMessage
import com.example.whatsapp_sdk_clone.R
import com.example.whatsapp_sdk_clone.ui.activities.GroupChatActivity
import com.example.whatsapp_sdk_clone.adapters.GroupsAdapter
import com.example.whatsapp_sdk_clone.data.model.GroupItem
import com.example.whatsapp_sdk_clone.databinding.FragmentGroupBinding
import com.example.whatsapp_sdk_clone.utils.AppConstants
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.UUID

class GroupFragment : Fragment() {

    private var _binding: FragmentGroupBinding? = null
    private val binding get() = _binding!!
    private lateinit var groupChatLauncher: ActivityResultLauncher<Intent>

    private lateinit var groupsAdapter: GroupsAdapter
    private val groupList = mutableListOf<GroupItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {

        }
    }

    override fun onResume() {
        super.onResume()

        CometChat.addMessageListener(AppConstants.MESSAGE_RECEIVER_LISTENER, object : CometChat.MessageListener() {
            override fun onTextMessageReceived(message: TextMessage?) {
                handleIncomingGroupMessage(message)
            }

            override fun onMediaMessageReceived(message: MediaMessage?) {
                handleIncomingGroupMessage(message)
            }

            override fun onCustomMessageReceived(message: CustomMessage?) {
                handleIncomingGroupMessage(message)
            }
        })
    }

    private fun showGroupDetailsBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.add_group_bottom_sheet, null)
        dialog.setContentView(view)

        val etGroupName = view.findViewById<EditText>(R.id.et_group_name)
        val toggleGroup = view.findViewById<MaterialButtonToggleGroup>(R.id.toggle_group_type)
        val passwordLayout = view.findViewById<TextInputLayout>(R.id.til_group_password)
        val etPassword = view.findViewById<EditText>(R.id.et_group_password)
        val btnCreateGroup = view.findViewById<Button>(R.id.btn_create_group)

        // Show/hide password field based on selection
        toggleGroup.addOnButtonCheckedListener { group, checkedId, isChecked ->
            if (isChecked) {
                when (checkedId) {
                    R.id.btn_protected -> passwordLayout.visibility = View.VISIBLE
                    else -> passwordLayout.visibility = View.GONE
                }
            }
        }

        // Handle Create Group
        btnCreateGroup.setOnClickListener {
            val groupName = etGroupName.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val groupType = when (toggleGroup.checkedButtonId) {
                R.id.btn_public -> CometChatConstants.GROUP_TYPE_PUBLIC
                R.id.btn_private -> CometChatConstants.GROUP_TYPE_PRIVATE
                R.id.btn_protected -> CometChatConstants.GROUP_TYPE_PASSWORD
                else -> ""
            }

            if (groupName.isEmpty()) {
                etGroupName.error = "Enter group name"
                return@setOnClickListener
            }

            if (groupType == CometChatConstants.GROUP_TYPE_PASSWORD && password.isEmpty()) {
                etPassword.error = "Password required for protected group"
                return@setOnClickListener
            }

            createGroup(groupName, groupType, password)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun handleIncomingGroupMessage(message: BaseMessage?) {
        if (message == null || message.receiverType != CometChatConstants.RECEIVER_TYPE_GROUP) return

        val groupId = message.receiverUid ?: return

        val lastMessageText = when (message) {
            is TextMessage -> message.text
            is MediaMessage -> when (message.type) {
                CometChatConstants.MESSAGE_TYPE_IMAGE -> "📷 Image"
                CometChatConstants.MESSAGE_TYPE_VIDEO -> "🎥 Video"
                CometChatConstants.MESSAGE_TYPE_AUDIO -> "🎧 Audio"
                CometChatConstants.MESSAGE_TYPE_FILE -> "📎 File"
                else -> "Unsupported"
            }
            else -> "Unsupported"
        }

        val index = groupList.indexOfFirst { it.guid == groupId }

        if (index != -1) {
            val updatedItem = groupList[index].copy(
                lastMessage = lastMessageText,
                unreadCount = groupList[index].unreadCount + 1
            )

            groupList.removeAt(index)
            groupList.add(0, updatedItem) // Move to top

            groupsAdapter.updateGroupList(groupList)
        } else {
            fetchGroups()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGroupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpRecyclerView()
        fetchGroups()

        binding.createGroupIcon.setOnClickListener{
            Log.d("GroupFragment", "Create Group Icon Clicked")
            showGroupDetailsBottomSheet()
        }

        groupChatLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val groupId = result.data?.getStringExtra(AppConstants.CHAT_WITH_GROUP)
                Log.d("GroupFragment", "Returned from group chat with: $groupId")
                fetchGroups() // <-- Re-fetch group conversations on return
            }
        }
    }

    private fun setUpRecyclerView() {
        groupsAdapter = GroupsAdapter(groupList, object : GroupsAdapter.OnGroupClickListener {
            override fun onGroupClicked(group: GroupItem) {
                openGroupChat(group)
            }

            override fun onJoinGroupClicked(group: GroupItem) {
                joinAndOpenGroup(group)
            }
        })

        binding.recyclerGroupList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = groupsAdapter
        }
    }

    private fun joinAndOpenGroup(group: GroupItem) {
        when (group.type) {
            CometChatConstants.GROUP_TYPE_PRIVATE -> {
                Toast.makeText(requireContext(), "Cannot join. '${group.name}' is a private group.", Toast.LENGTH_SHORT).show()
            }

            CometChatConstants.GROUP_TYPE_PASSWORD -> {
                showPasswordPrompt(group)
            }

            CometChatConstants.GROUP_TYPE_PUBLIC -> {
                joinGroupAndNavigate(group, "", {})
            }
        }
    }

    private fun showPasswordPrompt(group: GroupItem) {
        val builder = AlertDialog.Builder(requireContext(), AlertDialog.THEME_HOLO_LIGHT)

        // Create custom layout
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_password, null)

        // Find views
        val titleText = dialogView.findViewById<TextView>(R.id.dialog_title)
        val subtitleText = dialogView.findViewById<TextView>(R.id.dialog_subtitle)
        val passwordInput = dialogView.findViewById<TextInputEditText>(R.id.password_input)
        val passwordLayout = dialogView.findViewById<TextInputLayout>(R.id.password_layout)
        val joinButton = dialogView.findViewById<MaterialButton>(R.id.join_button)
        val cancelButton = dialogView.findViewById<MaterialButton>(R.id.cancel_button)

        // Set content
        titleText.text = "Join ${group.name}"
        subtitleText.text = "This group is password protected. Please enter the password to continue."

        // Configure password input
        passwordLayout.apply {
            hint = "Password"
            endIconMode = TextInputLayout.END_ICON_PASSWORD_TOGGLE
            setStartIconDrawable(R.drawable.pass_icon)
        }

        // Set up the dialog
        builder.setView(dialogView)
        builder.setCancelable(true)

        val dialog = builder.create()

        // Configure dialog window
        dialog.window?.apply {
            setBackgroundDrawableResource(R.drawable.dialog_rounded_bg)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        }

        // Button click listeners
        joinButton.setOnClickListener {
            val password = passwordInput.text.toString().trim()

            if (password.isEmpty()) {
                passwordLayout.error = "Password is required"
                passwordInput.requestFocus()
                return@setOnClickListener
            }

            // Clear any previous error
            passwordLayout.error = null

            joinGroupAndNavigate(group, password) { success ->
                if (success) {
                    dialog.dismiss()
                } else {
                    // Reset button state on failure
                    joinButton.isEnabled = true
                    joinButton.text = "Join"
                    passwordLayout.error = "Invalid password"
                    passwordInput.requestFocus()
                }
            }
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        // Handle enter key
        passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                joinButton.performClick()
                true
            } else {
                false
            }
        }

        dialog.show()

        // Request focus on password input
        passwordInput.requestFocus()
    }

    private fun joinGroupAndNavigate(
        group: GroupItem,
        password: String = "",
        onResult: (Boolean) -> Unit // ✅ add callback parameter
    ) {
        CometChat.joinGroup(
            group.guid,
            group.type,
            password,
            object : CometChat.CallbackListener<Group>() {
                override fun onSuccess(p0: Group?) {
                    Toast.makeText(requireContext(), "Joined ${group.name}", Toast.LENGTH_SHORT).show()
                    openGroupChat(group)
                    onResult(true) // ✅ notify success
                }

                override fun onError(e: CometChatException?) {
                    Log.d("GroupFragment", "Join group failed: ${e?.message}")
                    onResult(false) // ✅ notify failure
                }
            }
        )
    }

    private fun openGroupChat(group: GroupItem) {
        val intent = Intent(requireContext(), GroupChatActivity::class.java).apply {
            putExtra(AppConstants.GROUP_UID, group.guid)
            putExtra(AppConstants.GROUP_NAME, group.name)
            putExtra(AppConstants.GROUP_AVATAR, group.avatar)
        }
        groupChatLauncher.launch(intent)
    }

    private fun fetchGroups() {
        val joinedGroupGuids = mutableSetOf<String>()

        // First fetch groups the user has joined
        val joinedRequest = GroupsRequest.GroupsRequestBuilder()
            .setLimit(50)
            .joinedOnly(true)
            .build()
        

        joinedRequest.fetchNext(object : CometChat.CallbackListener<List<Group>>() {
            override fun onSuccess(joinedGroups: List<Group>) {
                val sorted_joined = joinedGroups.sortedBy { it.name?.lowercase() }
                joinedGroupGuids.addAll(sorted_joined.map { it.guid })

                // Now fetch all public/available groups
                val allRequest = GroupsRequest.GroupsRequestBuilder()
                    .setLimit(50)
                    .build()

                allRequest.fetchNext(object : CometChat.CallbackListener<List<Group>>() {
                    override fun onSuccess(allGroups: List<Group>) {
                        groupList.clear()

                        allGroups.forEach { group ->
                            val isJoined = joinedGroupGuids.contains(group.guid)
                            groupList.add(
                                GroupItem(
                                    guid = group.guid,
                                    name = group.name,
                                    avatar = group.icon,
                                    type = group.groupType,
                                    hasPassword = group.groupType == CometChatConstants.GROUP_TYPE_PASSWORD,
                                    lastMessage = if (isJoined) "Text" else "",
                                    joined = isJoined,
                                )
                            )
                        }

                        groupsAdapter.updateGroupList(groupList)
                        binding.emptyStateText.visibility = if (groupList.isEmpty()) View.VISIBLE else View.GONE
                        binding.progressLoader.visibility = View.GONE
                    }

                    override fun onError(e: CometChatException?) {
                        Log.e("GroupFragment", "All group fetch failed: ${e?.message}")
                    }
                })
            }

            override fun onError(e: CometChatException?) {
                Log.e("GroupFragment", "Joined group fetch failed: ${e?.message}")
            }
        })
    }

    private fun createGroup(name: String, type: String, password: String) {
        val guid = UUID.randomUUID().toString()
        val group = Group(guid, name, type, password)

        CometChat.createGroup(group, object : CometChat.CallbackListener<Group>() {
            override fun onSuccess(createdGroup: Group) {
                Toast.makeText(requireContext(), "Group created", Toast.LENGTH_SHORT).show()
            }

            override fun onError(e: CometChatException) {
                Toast.makeText(requireContext(), "Group not created", Toast.LENGTH_SHORT).show()
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}