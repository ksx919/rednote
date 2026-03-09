package com.rednote.data.model.message

import com.google.gson.annotations.SerializedName

/**
 * 会话响应模型 - 匹配后端 ConversationVO
 */
data class ConversationResponse(
    @SerializedName("id")
    val conversationId: String,

    @SerializedName("type")
    val conversationType: String, // PRIVATE or GROUP

    @SerializedName("name")
    val conversationName: String?,

    @SerializedName("avatar")
    val conversationAvatar: String?,

    @SerializedName("otherUserId")
    val otherUserId: Long?,

    @SerializedName("otherUserNickname")
    val otherUserNickname: String?,

    @SerializedName("otherUserAvatar")
    val otherUserAvatar: String?,

    @SerializedName("lastMessageContent")
    val lastMessage: String?,

    @SerializedName("lastMessageTime")
    val lastMessageTime: String?,

    @SerializedName("unreadCount")
    val unreadCount: Int = 0
)
