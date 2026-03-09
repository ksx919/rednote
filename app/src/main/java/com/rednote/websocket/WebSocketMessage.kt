package com.rednote.websocket

import com.google.gson.annotations.SerializedName

/**
 * WebSocket消息协议
 * 与后端WebSocketMessage保持一致
 */
data class WebSocketMessage(
    @SerializedName("type")
    var type: MessageType? = null,

    @SerializedName("senderId")
    var senderId: Long? = null,

    @SerializedName("receiverId")
    var receiverId: Long? = null,

    @SerializedName("conversationId")
    var conversationId: String? = null,

    @SerializedName("content")
    var content: String? = null,

    @SerializedName("messageId")
    var messageId: Long? = null,

    @SerializedName("contentType")
    var contentType: String? = null, // TEXT, IMAGE, VIDEO, AUDIO

    @SerializedName("extraData")
    var extraData: String? = null,

    @SerializedName("replyToMessageId")
    var replyToMessageId: Long? = null,

    @SerializedName("timestamp")
    var timestamp: Long? = null,

    @SerializedName("error")
    var error: String? = null
) {
    enum class MessageType {
        // 客户端发送
        CHAT,           // 发送聊天消息
        READ,           // 标记已读
        TYPING,         // 正在输入
        HEARTBEAT,      // 心跳

        // 服务器响应
        ACK,            // 消息确认
        MESSAGE,        // 推送新消息
        ERROR,          // 错误响应
        ONLINE_STATUS   // 在线状态变更
    }
}
