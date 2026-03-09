package com.rednote.data.model.message

import com.google.gson.annotations.SerializedName

/**
 * WebSocket 消息模型 - 匹配后端 WebSocketMessage 协议
 */
data class WebSocketMessage(
    @SerializedName("type")
    val type: MessageType = MessageType.CHAT,

    @SerializedName("senderId")
    val senderId: Long? = null,

    @SerializedName("receiverId")
    val receiverId: Long? = null,

    @SerializedName("conversationId")
    val conversationId: String? = null,

    @SerializedName("content")
    val content: String? = null,

    @SerializedName("messageId")
    val messageId: Long? = null,

    @SerializedName("contentType")
    val contentType: String = "TEXT", // TEXT, IMAGE, VIDEO, AUDIO

    @SerializedName("extraData")
    val extraData: String? = null,

    @SerializedName("replyToMessageId")
    val replyToMessageId: Long? = null,

    @SerializedName("timestamp")
    val timestamp: Long? = null,

    @SerializedName("error")
    val error: String? = null
) {
    /**
     * 消息类型枚举 - 与后端保持一致
     */
    enum class MessageType {
        // 客户端发送
        CHAT,       // 发送聊天消息
        READ,       // 标记已读
        TYPING,     // 正在输入
        HEARTBEAT,  // 心跳

        // 服务器响应
        ACK,        // 消息确认
        MESSAGE,    // 推送新消息
        ERROR,      // 错误响应
        ONLINE_STATUS  // 在线状态变更
    }
}
