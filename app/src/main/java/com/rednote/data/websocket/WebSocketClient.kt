package com.rednote.data.websocket

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.gson.Gson
import com.rednote.BuildConfig
import com.rednote.data.model.message.WebSocketMessage
import com.rednote.utils.EventBus
import com.rednote.utils.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/**
 * 全局 WebSocket 客户端
 * 生命周期跟随登录状态，不绑定任何页面
 */
class WebSocketClient private constructor() {

    companion object {
        private const val TAG = "WebSocketClient"
        private val WS_URL = BuildConfig.WS_URL

        @Volatile
        private var instance: WebSocketClient? = null

        fun getInstance(): WebSocketClient {
            return instance ?: synchronized(this) {
                instance ?: WebSocketClient().also { instance = it }
            }
        }
    }

    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var webSocket: WebSocket? = null
    private var isConnected = false
    private var connectStartTime: Long = 0

    // 重连相关
    private var reconnectAttempts = 0
    private val maxReconnectAttempts = 10
    private var isManualDisconnect = false

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    fun isConnected(): Boolean = isConnected

    fun connect() {
        Log.d(TAG, "connect() called, webSocket=$webSocket, isConnected=$isConnected")
        if (webSocket != null) {
            Log.d(TAG, "webSocket already exists, returning")
            return
        }

        isManualDisconnect = false
        connectStartTime = System.currentTimeMillis()
        val token = TokenManager.getToken()
        if (token == null) {
            Log.e(TAG, "token is null, cannot connect")
            return
        }

        val url = "$WS_URL?token=$token"
        Log.d(TAG, "Connecting to: $url")

        val request = Request.Builder().url(url).build()
        webSocket = client.newWebSocket(request, wsListener)

        // 连接超时检测
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isConnected && webSocket != null) {
                Log.e(TAG, "Connection timeout!")
                webSocket?.close(1000, "Connection timeout")
                webSocket = null
                reconnect()
            }
        }, 10000)
    }

    fun disconnect() {
        isManualDisconnect = true
        reconnectAttempts = 0
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        isConnected = false
        EventBus.updateWsConnected(false)
    }

    private fun reconnect() {
        if (isManualDisconnect || reconnectAttempts >= maxReconnectAttempts) return

        reconnectAttempts++
        val delay = (reconnectAttempts * 2000L).coerceAtMost(10000L)
        Log.d(TAG, "Reconnecting in ${delay}ms (attempt $reconnectAttempts)")

        Handler(Looper.getMainLooper()).postDelayed({
            webSocket = null
            connect()
        }, delay)
    }

    fun sendMessage(conversationId: String, content: String, senderId: Long? = null, receiverId: Long? = null) {
        val message = WebSocketMessage(
            type = WebSocketMessage.MessageType.CHAT,
            senderId = senderId,
            receiverId = receiverId,
            conversationId = conversationId,
            content = content,
            contentType = "TEXT",
            timestamp = System.currentTimeMillis()
        )
        val json = gson.toJson(message)
        Log.d(TAG, "Sending: $json")
        webSocket?.send(json)
    }

    private val wsListener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            Log.d(TAG, "onOpen")
            isConnected = true
            reconnectAttempts = 0
            EventBus.updateWsConnected(true)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            Log.d(TAG, "onMessage: $text")
            try {
                val message = gson.fromJson(text, WebSocketMessage::class.java)
                // 通过 EventBus 全局广播
                scope.launch {
                    EventBus.emitWsMessage(message)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse message", e)
            }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            Log.d(TAG, "onClosed: $code $reason")
            isConnected = false
            this@WebSocketClient.webSocket = null
            EventBus.updateWsConnected(false)
            if (!isManualDisconnect) reconnect()
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.e(TAG, "onFailure", t)
            isConnected = false
            this@WebSocketClient.webSocket = null
            EventBus.updateWsConnected(false)
            if (!isManualDisconnect) reconnect()
        }
    }
}
