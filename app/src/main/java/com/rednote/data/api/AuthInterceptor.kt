package com.rednote.data.api

import android.content.Intent
import com.rednote.RedNoteApp
import com.rednote.ui.login.LoginActivity
import com.rednote.utils.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        val noAuthHeader = originalRequest.header("No-Auth")
        if (noAuthHeader != null) {
            return chain.proceed(originalRequest.newBuilder().removeHeader("No-Auth").build())
        }

        val token = TokenManager.getToken()

        val newRequest = originalRequest.newBuilder()
            .addHeader("Authorization", "Bearer $token")
            // .addHeader("device-type", "android")
            .build()

        val response = chain.proceed(newRequest)

        if (response.code == 401) {
            TokenManager.clearToken()
            val context = RedNoteApp.instance
            val intent = Intent(context, LoginActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(intent)
        }

        return response
    }
}