package com.rednote.websocket

/**
 * WebSocket事件监听器
 */
interface WebSocketListener {
    /**
     * 连接成功
     */
    fun onConnected()

    /**
     * 连接断开
     */
    fun onDisconnected()

    /**
     * 收到新消息
     */
    fun onMessageReceived(message: WebSocketMessage)

    /**
     * 消息发送成功（收到ACK）
     */
    fun onMessageAck(messageId: Long)

    /**
     * 发生错误
     */
    fun onError(error: String)
}
