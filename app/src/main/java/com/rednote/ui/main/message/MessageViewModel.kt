package com.rednote.ui.main.message

import androidx.lifecycle.viewModelScope
import com.rednote.data.api.RetrofitClient
import com.rednote.data.model.message.ConversationResponse
import com.rednote.data.model.message.ConversationVO
import com.rednote.ui.base.BaseViewModel
import com.rednote.utils.EventBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MessageViewModel : BaseViewModel() {

    private val messageApi = RetrofitClient.messageApiService

    private val _conversationList = MutableStateFlow<List<ConversationVO>>(emptyList())
    val conversationList = _conversationList.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    init {
        loadConversations()
        observeMessageEvents()
    }

    private fun observeMessageEvents() {
        viewModelScope.launch {
            EventBus.messageEvent.collect { event ->
                when (event) {
                    is EventBus.MessageEvent.NewMessage -> {
                        // 收到新消息，刷新会话列表
                        loadConversations()
                    }
                    is EventBus.MessageEvent.ConversationListRefresh -> {
                        loadConversations()
                    }
                }
            }
        }
    }

    fun loadConversations() {
        launchDataLoad {
            val response = messageApi.getConversations()

            if (response.code == 200 && response.data != null) {
                val list = response.data.map { it.toConversationVO() }
                _conversationList.value = list
                _errorMessage.value = null

                // 计算总未读数并通知导航栏
                val totalUnread = list.sumOf { it.unreadCount }
                EventBus.emitUnreadCount(totalUnread)
            } else {
                _errorMessage.value = "加载会话列表失败: ${response.msg}"
            }
        }
    }

    private fun ConversationResponse.toConversationVO(): ConversationVO {
        return ConversationVO(
            id = conversationId,
            userId = otherUserId ?: 0L,
            nickname = otherUserNickname ?: conversationName ?: "未知用户",
            avatarUrl = otherUserAvatar ?: conversationAvatar,
            lastMessage = lastMessage ?: "",
            time = formatTime(lastMessageTime),
            unreadCount = unreadCount
        )
    }

    private fun formatTime(timeStr: String?): String {
        if (timeStr.isNullOrEmpty()) return ""

        try {
            val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val date = format.parse(timeStr) ?: return timeStr

            val now = Calendar.getInstance()
            val messageTime = Calendar.getInstance().apply { time = date }

            val diffDays = now.get(Calendar.DAY_OF_YEAR) - messageTime.get(Calendar.DAY_OF_YEAR)

            return when {
                diffDays == 0 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
                diffDays == 1 -> "昨天"
                diffDays < 7 -> SimpleDateFormat("EEEE", Locale.CHINA).format(date)
                else -> SimpleDateFormat("MM-dd", Locale.getDefault()).format(date)
            }
        } catch (e: Exception) {
            return timeStr
        }
    }
}
