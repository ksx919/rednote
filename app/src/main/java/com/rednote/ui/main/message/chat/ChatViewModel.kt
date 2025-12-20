package com.rednote.ui.main.message.chat

import androidx.lifecycle.viewModelScope
import com.rednote.data.model.message.MessageVO
import com.rednote.ui.base.BaseViewModel
import com.rednote.utils.UserManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class ChatViewModel : BaseViewModel() {

    private val _messageList = MutableStateFlow<List<MessageVO>>(emptyList())
    val messageList = _messageList.asStateFlow()

    private var targetUserId: Long = -1

    fun setTargetUser(userId: Long) {
        this.targetUserId = userId
        loadMockMessages()
    }

    private fun loadMockMessages() {
        // 模拟一些历史消息
        val currentUserId = UserManager.getUserId() ?: 0L
        val list = mutableListOf<MessageVO>()
        
        // 对方发的消息
        list.add(
            MessageVO(
                id = 1,
                conversationId = "mock_conv",
                senderId = targetUserId,
                senderAvatar = null, // 在 Activity 中传入或这里获取
                content = "你好！看到你发布的帖子很有意思。",
                createdAt = "10:00",
                isSelf = false
            )
        )
        // 我发的消息
        list.add(
            MessageVO(
                id = 2,
                conversationId = "mock_conv",
                senderId = currentUserId,
                senderAvatar = UserManager.getUser()?.avatarUrl,
                content = "谢谢！你也对这个感兴趣吗？",
                createdAt = "10:05",
                isSelf = true
            )
        )
         list.add(
            MessageVO(
                id = 3,
                conversationId = "mock_conv",
                senderId = targetUserId,
                senderAvatar = null,
                content = "是啊，我也在研究相关的内容，特别是 UI 设计部分。",
                createdAt = "10:06",
                isSelf = false
            )
        )

        _messageList.value = list
    }

    fun sendMessage(content: String) {
        val currentList = _messageList.value.toMutableList()
        val currentUser = UserManager.getUser()
        
        // 1. 本地立即显示
        val newMessage = MessageVO(
            id = System.currentTimeMillis(),
            conversationId = "mock_conv",
            senderId = currentUser?.id ?: 0L,
            senderAvatar = currentUser?.avatarUrl,
            content = content,
            createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
            isSelf = true
        )
        currentList.add(newMessage)
        _messageList.value = currentList

        // 2. 模拟网络请求发送 (TODO: 接真实 API)
        // 3. 模拟对方回复
        viewModelScope.launch {
            delay(1500)
            val reply = MessageVO(
                id = System.currentTimeMillis() + 1,
                conversationId = "mock_conv",
                senderId = targetUserId,
                senderAvatar = null, 
                content = "自动回复：收到你的消息了 [${content}]",
                createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                isSelf = false
            )
            val newList = _messageList.value.toMutableList()
            newList.add(reply)
            _messageList.value = newList
        }
    }
}
