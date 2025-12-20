package com.rednote.utils

import com.tencent.mmkv.MMKV
import android.util.Base64
import org.json.JSONObject

object TokenManager {

    // 获取默认的 MMKV 实例 (可增加加密密钥)
    private val kv = MMKV.defaultMMKV()

    private const val KEY_TOKEN = "jwt_token"

    /**
     * 保存 Token
     */
    fun saveToken(token: String) {
        kv.encode(KEY_TOKEN, token)
    }

    /**
     * 获取 Token
     * @return 如果没有，返回 null
     */
    fun getToken(): String? {
        return kv.decodeString(KEY_TOKEN, null)
    }

    /**
     * 是否已登录
     */
    fun isLoggedIn(): Boolean {
        val token = getToken()
        return !token.isNullOrEmpty() && !isTokenExpired(token)
    }

    private fun isTokenExpired(token: String): Boolean {
        try {
            val parts = token.split(".")
            if (parts.size != 3) return true
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP))
            val json = JSONObject(payload)
            val exp = json.optLong("exp") // expiration time in seconds
            val now = System.currentTimeMillis() / 1000
            return now >= exp
        } catch (e: Exception) {
            e.printStackTrace()
            return true
        }
    }

    /**
     * 退出登录（清除 Token）
     */
    fun clearToken() {
        kv.removeValueForKey(KEY_TOKEN)
    }
}