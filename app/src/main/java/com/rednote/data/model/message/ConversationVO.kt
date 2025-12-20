package com.rednote.data.model.message

data class ConversationVO(
    val id: String,
    val userId: Long,
    val nickname: String,
    val avatarUrl: String?,
    val lastMessage: String,
    val time: String,
    val unreadCount: Int = 0
)
