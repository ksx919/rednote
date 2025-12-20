package com.rednote.data.api

import com.rednote.data.model.BaseResponse
import com.rednote.data.model.post.CursorResult
import com.rednote.data.model.post.PostDetailVO
import com.rednote.data.model.post.PostInfo
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface PostApiService {

    @GET("posts/feed")
    suspend fun getFeed(
        @Query("lastId") cursor: String? = null,
        @Query("size") size: Int = 4
    ): BaseResponse<CursorResult<PostInfo>>

    @Multipart
    @POST("posts/publish")
    suspend fun publish(
        @Part("title") title: RequestBody,
        @Part("content") content: RequestBody,
        @Part("imgWidth") imgWidth: RequestBody,
        @Part("imgHeight") imgHeight: RequestBody,
        @Part files: List<MultipartBody.Part>
    ): BaseResponse<PostDetailVO>

    @GET("posts/{id}")
    suspend fun getDetail(
        @Path("id") id: Long
    ): BaseResponse<PostDetailVO>

    @POST("posts/like")
    suspend fun like(
        @Query("targetId") targetId: Long,
        @Query("isLike") isLike: Boolean
    ): BaseResponse<Boolean>

    @POST("posts/collect")
    suspend fun collect(
        @Query("targetId") targetId: Long,
        @Query("isCollect") isCollect: Boolean
    ): BaseResponse<Boolean>

    @GET("posts/my")
    suspend fun getMyPosts(
        @Query("lastId") lastId: Long? = null,
        @Query("size") size: Int = 10
    ): BaseResponse<CursorResult<PostInfo>>

    @GET("posts/my/liked")
    suspend fun getMyLikedPosts(
        @Query("lastId") lastId: Long? = null,
        @Query("size") size: Int = 10
    ): BaseResponse<CursorResult<PostInfo>>

    @GET("posts/my/collected")
    suspend fun getMyCollectedPosts(
        @Query("lastId") lastId: Long? = null,
        @Query("size") size: Int = 10
    ): BaseResponse<CursorResult<PostInfo>>

}
