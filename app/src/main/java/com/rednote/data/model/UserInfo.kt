package com.rednote.data.model

data class UserInfo(
    val id: Long,
    val email: String,
    val nickname: String,
    val avatarUrl: String,
    val bio: String,
    val followingCount: Int = 0,
    val followerCount: Int = 0
)