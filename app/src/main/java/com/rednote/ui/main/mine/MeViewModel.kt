package com.rednote.ui.main.mine

import com.rednote.data.api.RetrofitClient
import com.rednote.ui.base.BaseViewModel
import com.rednote.utils.UserManager

class MeViewModel : BaseViewModel() {

    fun updateUserInfo(nickname: String, bio: String, onSuccess: () -> Unit) {
        val currentUser = UserManager.getUser() ?: return
        
        // 创建更新后的 UserInfo 对象
        val updatedUser = currentUser.copy(
            nickname = nickname,
            bio = bio
        )

        launchDataLoad {
            val response = RetrofitClient.userApiService.updateUserInfo(updatedUser)
            if (response.code == 200 && response.data == true) {
                // 更新成功，保存到本地
                UserManager.saveUser(updatedUser)
                showToast("更新成功")
                onSuccess()
            } else {
                showToast("个人信息更新失败，请重试")
            }
        }
    }

    fun uploadAvatar(part: okhttp3.MultipartBody.Part, onSuccess: (String) -> Unit) {
        launchDataLoad {
            val response = RetrofitClient.userApiService.uploadAvatar(part)
            if (response.code == 200 && response.data != null) {
                val newAvatarUrl = response.data
                // 更新本地缓存
                val currentUser = UserManager.getUser()
                if (currentUser != null) {
                    val updatedUser = currentUser.copy(avatarUrl = newAvatarUrl)
                    UserManager.saveUser(updatedUser)
                }
                showToast("头像上传成功")
                onSuccess(newAvatarUrl)
            } else {
                showToast("头像上传失败，请重试")
            }
        }
    }
    fun syncLatestUserInfo(onComplete: (() -> Unit)? = null) {
        launchDataLoad {
            try {
                val response = RetrofitClient.userApiService.getMe()
                if (response.code == 200 && response.data != null) {
                    // 更新本地缓存
                    UserManager.saveUser(response.data)
                    onComplete?.invoke()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
