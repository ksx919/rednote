package com.rednote.websocket

import android.util.Log
import com.google.gson.Gson
import com.rednote.BuildConfig
import com.rednote.utils.TokenManager
import com.rednote.utils.UserManager
import okhttp3.*
import java.util.concurrent.TimeUnit

/**
 * WebSocket管理器
 * 负责WebSocket连接、消息收发、心跳、重连等
 */
class WebSocketManager private constructor() {

    companion object {
        private const val TAG = "WebSocketManager"
        private val WS_URL = BuildConfig.WS_URL
        private const val HEARTBEAT_INTERVAL = 30000L // 30秒心跳
        private const val RECONNECT_INTERVAL = 5000L // 5秒重连

        @Volatile
        private var instance: WebSocketManager? = null

        fun getInstance(): WebSocketManager {
            return instance ?: synchronized(this) {
                instance ?: WebSocketManager().also { instance = it }
            }
        }
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private var webSocket: WebSocket? = null
    private var isConnected = false
    private val listeners = mutableListOf<WebSocketListener>()

    private var heartbeatRunnable: Runnable? = null
    private var reconnectRunnable: Runnable? = null

    /**
     * 添加监听器
     */
    fun addListener(listener: WebSocketListener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
    }

    /**
     * 移除监听器
     */
    fun removeListener(listener: WebSocketListener) {
        listeners.remove(listener)
    }

    /**
     * 连接WebSocket
     */
    fun connect() {
        if (isConnected) {
            Log.d(TAG, "Already connected")
            return
        }

        val token = TokenManager.getToken()
        if (token.isNullOrEmpty()) {
            Log.e(TAG, "Token is empty, cannot connect")
            return
        }

        val request = Request.Builder()
            .url(WS_URL)
            .addHeader("Authorization", "Bearer $token")
            .build()

        webSocket = okHttpClient.newWebSocket(request, webSocketListener)
        Log.d(TAG, "Connecting to WebSocket...")
    }

    /**
     * 断开连接
     */
    fun disconnect() {
        stopHeartbeat()
        stopReconnect()
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        isConnected = false
        Log.d(TAG, "Disconnected")
    }

    /**
     * 发送消息
     */
    fun sendMessage(message: WebSocketMessage): Boolean {
        if (!isConnected) {
            Log.e(TAG, "Not connected, cannot send message")
            return false
        }

        return try {
            val json = gson.toJson(message)
            webSocket?.send(json) ?: false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message", e)
            false
        }
    }

    /**
     * 发送聊天消息
     */
    fun sendChatMessage(
        conversationId: String,
        content: String,
        contentType: String = "TEXT",
        extraData: String? = null,
        replyToMessageId: Long? = null
    ): Boolean {
        val message = WebSocketMessage(
            type = WebSocketMessage.MessageType.CHAT,
            senderId = UserManager.getUserId(),
            conversationId = conversationId,
            content = content,
            contentType = contentType,
            extraData = extraData,
            replyToMessageId = replyToMessageId,
            timestamp = System.currentTimeMillis()
        )
        return sendMessage(message)
    }

    /**
     * 标记已读
     */
    fun markAsRead(conversationId: String): Boolean {
        val message = WebSocketMessage(
            type = WebSocketMessage.MessageType.READ,
            conversationId = conversationId,
            timestamp = System.currentTimeMillis()
        )
        return sendMessage(message)
    }

    /**
     * WebSocket事件监听器
     */
    private val webSocketListener = object : okhttp3.WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            Log.d(TAG, "WebSocket connected")
            isConnected = true
            startHeartbeat()
            stopReconnect()

            listeners.forEach { it.onConnected() }
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            Log.d(TAG, "Received message: $text")
            try {
                val message = gson.fromJson(text, WebSocketMessage::class.java)
                handleMessage(message)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse message", e)
            }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.e(TAG, "WebSocket error", t)
            isConnected = false
            stopHeartbeat()

            listeners.forEach { it.onError(t.message ?: "Unknown error") }
            listeners.forEach { it.onDisconnected() }

            // 自动重连
            startReconnect()
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            Log.d(TAG, "WebSocket closed: $code - $reason")
            isConnected = false
            stopHeartbeat()

            listeners.forEach { it.onDisconnected() }
        }
    }

    /**
     * 处理收到的消息
     */
    private fun handleMessage(message: WebSocketMessage) {
        when (message.type) {
            WebSocketMessage.MessageType.MESSAGE -> {
                // 收到新消息
                listeners.forEach { it.onMessageReceived(message) }
            }
            WebSocketMessage.MessageType.ACK -> {
                // 消息发送成功
                message.messageId?.let { messageId ->
                    listeners.forEach { it.onMessageAck(messageId) }
                }
            }
            WebSocketMessage.MessageType.ERROR -> {
                // 收到错误
                listeners.forEach { it.onError(message.error ?: "Unknown error") }
            }
            WebSocketMessage.MessageType.HEARTBEAT -> {
                // 心跳响应
                Log.d(TAG, "Heartbeat response received")
            }
            else -> {
                Log.d(TAG, "Unknown message type: ${message.type}")
            }
        }
    }

    /**
     * 启动心跳
     */
    private fun startHeartbeat() {
        stopHeartbeat()
        heartbeatRunnable = object : Runnable {
            override fun run() {
                if (isConnected) {
                    val heartbeat = WebSocketMessage(
                        type = WebSocketMessage.MessageType.HEARTBEAT,
                        timestamp = System.currentTimeMillis()
                    )
                    sendMessage(heartbeat)
                    android.os.Handler(android.os.Looper.getMainLooper())
                        .postDelayed(this, HEARTBEAT_INTERVAL)
                }
            }
        }
        android.os.Handler(android.os.Looper.getMainLooper())
            .postDelayed(heartbeatRunnable!!, HEARTBEAT_INTERVAL)
    }

    /**
     * 停止心跳
     */
    private fun stopHeartbeat() {
        heartbeatRunnable?.let {
            android.os.Handler(android.os.Looper.getMainLooper()).removeCallbacks(it)
        }
        heartbeatRunnable = null
    }

    /**
     * 启动重连
     */
    private fun startReconnect() {
        stopReconnect()
        reconnectRunnable = Runnable {
            Log.d(TAG, "Attempting to reconnect...")
            connect()
        }
        android.os.Handler(android.os.Looper.getMainLooper())
            .postDelayed(reconnectRunnable!!, RECONNECT_INTERVAL)
    }

    /**
     * 停止重连
     */
    private fun stopReconnect() {
        reconnectRunnable?.let {
            android.os.Handler(android.os.Looper.getMainLooper()).removeCallbacks(it)
        }
        reconnectRunnable = null
    }

    /**
     * 检查是否已连接
     */
    fun isConnected(): Boolean = isConnected
}
