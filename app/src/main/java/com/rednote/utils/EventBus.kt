package com.rednote.utils

import com.rednote.data.model.message.WebSocketMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

object EventBus {

    private val _refreshEvent = MutableSharedFlow<RefreshType>()
    val refreshEvent = _refreshEvent.asSharedFlow()

    suspend fun emitRefresh(type: RefreshType) {
        _refreshEvent.emit(type)
    }

    enum class RefreshType {
        HOME_TAB_CLICK,
        DISCOVERY_TAB_CLICK
    }

    // 消息事件
    private val _messageEvent = MutableSharedFlow<MessageEvent>()
    val messageEvent = _messageEvent.asSharedFlow()

    suspend fun emitMessageEvent(event: MessageEvent) {
        _messageEvent.emit(event)
    }

    sealed class MessageEvent {
        data class NewMessage(val conversationId: String) : MessageEvent()
        object ConversationListRefresh : MessageEvent()
    }

    // 未读消息总数
    private val _unreadCount = MutableSharedFlow<Int>(replay = 1)
    val unreadCount = _unreadCount.asSharedFlow()

    suspend fun emitUnreadCount(count: Int) {
        _unreadCount.emit(count)
    }

    // WebSocket 收到的原始消息（全局广播）
    private val _wsMessage = MutableSharedFlow<WebSocketMessage>()
    val wsMessage = _wsMessage.asSharedFlow()

    suspend fun emitWsMessage(message: WebSocketMessage) {
        _wsMessage.emit(message)
    }

    // WebSocket 连接状态
    private val _wsConnected = MutableStateFlow(false)
    val wsConnected = _wsConnected.asStateFlow()

    fun updateWsConnected(connected: Boolean) {
        _wsConnected.value = connected
    }
}
