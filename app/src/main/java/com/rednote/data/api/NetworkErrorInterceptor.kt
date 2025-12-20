package com.rednote.data.api

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.rednote.RedNoteApp
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkErrorInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        try {
            return chain.proceed(chain.request())
        } catch (e: Exception) {
            val msg = when (e) {
                is SocketTimeoutException -> "网络请求超时，请稍后重试"
                is ConnectException -> "无法连接服务器，请检查网络"
                is UnknownHostException -> "网络连接失败，请检查网络设置"
                is IOException -> "网络请求异常"
                else -> null
            }

            if (msg != null) {
                // 在主线程处理 Toast
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(RedNoteApp.instance, msg, Toast.LENGTH_SHORT).show()
                }
            }
            throw e // 继续抛出异常，以便上层代码（如 ViewModel）也能感知到错误（虽然 UI 上已经提示了）
        }
    }
}
