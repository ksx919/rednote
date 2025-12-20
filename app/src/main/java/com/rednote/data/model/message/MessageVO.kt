package com.rednote.data.model.message

data class MessageVO(
    val id: Long,
    val conversationId: String,
    val senderId: Long,
    val senderAvatar: String?,
    val content: String,
    val createdAt: String,
    val isSelf: Boolean // 是否是自己发送的
)
