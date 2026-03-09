package com.rednote.data.api

import com.rednote.data.model.BaseResponse
import com.rednote.data.model.message.ConversationResponse
import com.rednote.data.model.message.MessageResponse
import retrofit2.http.*

interface MessageApiService {

    /**
     * 创建私聊会话
     */
    @POST("api/messages/conversations/private")
    suspend fun createPrivateConversation(
        @Query("targetUserId") targetUserId: Long
    ): BaseResponse<String>

    /**
     * 获取会话列表
     */
    @GET("api/messages/conversations")
    suspend fun getConversations(): BaseResponse<List<ConversationResponse>>

    /**
     * 获取消息历史
     */
    @GET("api/messages/history/{conversationId}")
    suspend fun getMessageHistory(
        @Path("conversationId") conversationId: String,
        @Query("page") page: Int = 1,
        @Query("size") size: Int = 50
    ): BaseResponse<List<MessageResponse>>

    /**
     * 标记消息已读
     */
    @POST("api/messages/read/{conversationId}")
    suspend fun markAsRead(
        @Path("conversationId") conversationId: String
    ): BaseResponse<Unit>
}
