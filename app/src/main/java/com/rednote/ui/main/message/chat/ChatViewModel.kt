package com.rednote.ui.main.message.chat

import android.util.Log
import androidx.lifecycle.viewModelScope
import com.rednote.data.api.RetrofitClient
import com.rednote.data.model.message.MessageResponse
import com.rednote.data.model.message.MessageVO
import com.rednote.data.model.message.WebSocketMessage
import com.rednote.data.websocket.WebSocketClient
import com.rednote.ui.base.BaseViewModel
import com.rednote.utils.EventBus
import com.rednote.utils.UserManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ChatViewModel : BaseViewModel() {

    private val messageApi = RetrofitClient.messageApiService
    private val wsClient = WebSocketClient.getInstance()

    private val _messageList = MutableStateFlow<List<MessageVO>>(emptyList())
    val messageList = _messageList.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private var targetUserId: Long = -1
    private var conversationId: String = ""
    private val currentUserId: Long
        get() = UserManager.getUserId() ?: 0L

    init {
        observeWsMessages()
        observeWsConnection()
    }

    /**
     * 监听 WebSocket 全局消息，过滤出当前会话的消息
     */
    private fun observeWsMessages() {
        viewModelScope.launch {
            EventBus.wsMessage.collect { message ->
                if (message.type == WebSocketMessage.MessageType.MESSAGE
                    && message.conversationId == conversationId
                ) {
                    // 收到对方发来的新消息
                    val vo = MessageVO(
                        id = message.messageId ?: System.currentTimeMillis(),
                        conversationId = message.conversationId ?: "",
                        senderId = message.senderId ?: 0L,
                        senderAvatar = null, // 对方头像后续可从缓存获取
                        content = message.content ?: "",
                        createdAt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                        isSelf = false
                    )
                    val currentList = _messageList.value.toMutableList()
                    currentList.add(vo)
                    _messageList.value = currentList

                    // 标记已读
                    try { messageApi.markAsRead(conversationId) } catch (_: Exception) {}

                    // 通知会话列表刷新
                    EventBus.emitMessageEvent(EventBus.MessageEvent.NewMessage(conversationId))
                }
            }
        }
    }

    /**
     * 监听连接状态
     */
    private fun observeWsConnection() {
        viewModelScope.launch {
            EventBus.wsConnected.collect { connected ->
                if (!connected) {
                    _errorMessage.value = "连接已断开，正在重连..."
                } else {
                    _errorMessage.value = null
                }
            }
        }
    }

    fun setTargetUser(userId: Long) {
        this.targetUserId = userId
        this.conversationId = generateConversationId(currentUserId, userId)
        loadMessageHistory()
    }

    private fun generateConversationId(userId1: Long, userId2: Long): String {
        val smallerId = minOf(userId1, userId2)
        val largerId = maxOf(userId1, userId2)
        return "${smallerId}_${largerId}"
    }

    private fun loadMessageHistory() {
        viewModelScope.launch {
            try {
                val response = messageApi.getMessageHistory(conversationId)
                if (response.code == 200 && response.data != null) {
                    _messageList.value = response.data.map { it.toMessageVO() }
                    messageApi.markAsRead(conversationId)
                } else {
                    _errorMessage.value = "加载消息失败: ${response.msg}"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = "网络错误，请检查网络连接"
            }
        }
    }

    private fun MessageResponse.toMessageVO(): MessageVO {
        val isSelf = senderId == currentUserId
        return MessageVO(
            id = id,
            conversationId = conversationId,
            senderId = senderId,
            senderAvatar = if (isSelf) UserManager.getUser()?.avatarUrl else senderAvatar,
            content = content,
            createdAt = formatTime(createdAt),
            isSelf = isSelf
        )
    }

    private fun formatTime(timeStr: String): String {
        try {
            val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val date = format.parse(timeStr) ?: return timeStr
            return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        } catch (e: Exception) {
            return timeStr
        }
    }

    fun sendMessage(content: String) {
        val currentUser = UserManager.getUser()

        // 1. 本地立即显示
        val newMessage = MessageVO(
            id = System.currentTimeMillis(),
            conversationId = conversationId,
            senderId = currentUser?.id ?: 0L,
            senderAvatar = currentUser?.avatarUrl,
            content = content,
            createdAt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
            isSelf = true
        )
        val currentList = _messageList.value.toMutableList()
        currentList.add(newMessage)
        _messageList.value = currentList

        // 2. 通过 WebSocket 发送
        if (!wsClient.isConnected()) {
            _errorMessage.value = "连接已断开，消息发送失败"
            return
        }
        wsClient.sendMessage(conversationId, content, currentUserId, targetUserId)
    }
}
