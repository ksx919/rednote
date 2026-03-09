package com.rednote.ui.main.message.chat

import android.content.Context
import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.rednote.databinding.ActivityChatBinding
import com.rednote.ui.base.BaseActivity
import com.rednote.utils.EventBus
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class ChatActivity : BaseActivity<ActivityChatBinding>() {

    private val viewModel: ChatViewModel by viewModels()
    private val chatAdapter = ChatAdapter()

    companion object {
        private const val EXTRA_USER_ID = "user_id"
        private const val EXTRA_NICKNAME = "nickname"

        fun start(context: Context, userId: Long, nickname: String) {
            val intent = Intent(context, ChatActivity::class.java).apply {
                putExtra(EXTRA_USER_ID, userId)
                putExtra(EXTRA_NICKNAME, nickname)
            }
            context.startActivity(intent)
        }
    }

    override fun getViewBinding(): ActivityChatBinding {
        return ActivityChatBinding.inflate(layoutInflater)
    }

    override fun initView() {
        val targetUserId = intent.getLongExtra(EXTRA_USER_ID, -1L)
        val targetNickname = intent.getStringExtra(EXTRA_NICKNAME) ?: "用户"

        binding.tvTitle.text = targetNickname
        viewModel.setTargetUser(targetUserId)

        // RecyclerView
        binding.rvChat.apply {
            layoutManager = LinearLayoutManager(this@ChatActivity)
            adapter = chatAdapter
        }

        // Back Code
        binding.btnBack.setOnClickListener { finish() }

        // Input Listener
        binding.etInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                binding.btnSend.isEnabled = !s.isNullOrEmpty()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Send Button
        binding.btnSend.setOnClickListener {
            val content = binding.etInput.text.toString().trim()
            if (content.isNotEmpty()) {
                viewModel.sendMessage(content)
                binding.etInput.setText("")
            }
        }
    }

    override fun initData() {
        lifecycleScope.launch {
            viewModel.messageList.collect { list ->
                chatAdapter.submitList(list) {
                    // 自动滚动到底部
                    if (list.isNotEmpty()) {
                        binding.rvChat.scrollToPosition(list.size - 1)
                    }
                }
            }
        }

        // 监听错误消息
        lifecycleScope.launch {
            viewModel.errorMessage.collect { error ->
                error?.let {
                    android.widget.Toast.makeText(this@ChatActivity, it, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // 返回时通知会话列表刷新（更新已读状态）
        runBlocking {
            EventBus.emitMessageEvent(EventBus.MessageEvent.ConversationListRefresh)
        }
    }
}
