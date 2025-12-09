package com.example.whatsapp_sdk_clone.ui.fragments

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cometchat.calls.constants.CometChatCallsConstants
import com.cometchat.calls.core.CallLogRequest
import com.cometchat.calls.core.CometChatCalls
import com.cometchat.calls.exceptions.CometChatException
import com.cometchat.calls.model.CallLog
import com.cometchat.chat.core.CometChat
import com.example.whatsapp_sdk_clone.adapters.CallLogsAdapter
import com.example.whatsapp_sdk_clone.databinding.FragmentCallBinding

class CallFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var call_adapter: CallLogsAdapter
    private val callLogs = mutableListOf<CallLog>()
    private var binding: FragmentCallBinding? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {

        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentCallBinding.inflate(inflater, container, false)
        return binding!!.root

    }

    companion object {

        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            CallFragment().apply {
                arguments = Bundle().apply {

                }
            }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = binding!!.recyclerCallList
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        call_adapter = CallLogsAdapter(callLogs)
        recyclerView.adapter = call_adapter

        fetchCallLogs()
    }

    private fun fetchCallLogs() {
        val callLogRequest = CallLogRequest.CallLogRequestBuilder()
            .setAuthToken(CometChat.getUserAuthToken())
            .setLimit(50)
            .setCallCategory(CometChatCallsConstants.CALL_CATEGORY_CALL)
            .build()

        callLogRequest.fetchNext(object : CometChatCalls.CallbackListener<List<CallLog>>() {
            @SuppressLint("NotifyDataSetChanged")
            override fun onSuccess(fetchedLogs: List<CallLog>) {
                callLogs.clear()
                callLogs.addAll(fetchedLogs)
                call_adapter.notifyDataSetChanged()
                binding?.emptyStateText?.visibility = if (callLogs.isEmpty()) View.VISIBLE else View.GONE
                binding?.progressLoader?.visibility = View.GONE
            }

            override fun onError(e: CometChatException) {
                 Log.e("CallFragment", "Error: ${e.message}")
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}