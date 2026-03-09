package com.rednote.ui.main.message

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.rednote.databinding.FragmentMessageBinding
import com.rednote.ui.base.BaseFragment
import kotlinx.coroutines.launch

import com.rednote.ui.main.message.chat.ChatActivity

class MessageFragment : BaseFragment<FragmentMessageBinding, MessageViewModel>() {

    override val viewModel: MessageViewModel by viewModels()

    private val conversationAdapter = ConversationAdapter { item ->
        ChatActivity.start(requireContext(), item.userId, item.nickname)
    }

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): FragmentMessageBinding {
        return FragmentMessageBinding.inflate(inflater, container, false)
    }

    override fun initViews() {
        binding.rvConversations.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = conversationAdapter
        }
    }

    override fun initObservers() {
        lifecycleScope.launch {
            viewModel.conversationList.collect { list ->
                conversationAdapter.submitList(list)
            }
        }

        // 监听错误消息
        lifecycleScope.launch {
            viewModel.errorMessage.collect { error ->
                error?.let {
                    Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun initData() {
        // ViewModel init block 已经加载了 mock 数据
    }
}