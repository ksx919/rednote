package com.rednote.data.model.message

import com.google.gson.annotations.SerializedName

/**
 * 消息响应模型 - 匹配后端 MessageVO
 */
data class MessageResponse(
    @SerializedName("id")
    val id: Long,

    @SerializedName("conversationId")
    val conversationId: String,

    @SerializedName("senderId")
    val senderId: Long,

    @SerializedName("senderNickname")
    val senderNickname: String?,

    @SerializedName("senderAvatar")
    val senderAvatar: String?,

    @SerializedName("messageType")
    val messageType: String, // TEXT, IMAGE, VIDEO, etc.

    @SerializedName("content")
    val content: String,

    @SerializedName("mediaUrl")
    val mediaUrl: String?,

    @SerializedName("createdAt")
    val createdAt: String
)
