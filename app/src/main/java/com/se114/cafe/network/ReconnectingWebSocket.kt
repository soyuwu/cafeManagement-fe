package com.se114.cafe.network

import android.util.Log
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

internal sealed interface WebSocketFrame {
    data object Connected : WebSocketFrame
    data object Disconnected : WebSocketFrame
    data class Text(val value: String) : WebSocketFrame
}

internal class ReconnectingWebSocket(
    client: OkHttpClient,
    private val request: Request,
    private val tag: String
) {
    private val client = client.newBuilder()
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    fun frames(): Flow<WebSocketFrame> = flow {
        var reconnectDelayMillis = INITIAL_RECONNECT_DELAY_MILLIS
        while (currentCoroutineContext().isActive) {
            val frames = Channel<WebSocketFrame>(Channel.UNLIMITED)
            val socket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    frames.trySend(WebSocketFrame.Connected)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    frames.trySend(WebSocketFrame.Text(text))
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    frames.trySend(WebSocketFrame.Disconnected)
                    frames.close()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.w(tag, "WebSocket disconnected", t)
                    frames.trySend(WebSocketFrame.Disconnected)
                    frames.close()
                }
            })

            try {
                for (frame in frames) {
                    if (frame == WebSocketFrame.Connected) reconnectDelayMillis = INITIAL_RECONNECT_DELAY_MILLIS
                    emit(frame)
                }
            } finally {
                socket.cancel()
                frames.cancel()
            }

            if (currentCoroutineContext().isActive) {
                delay(reconnectDelayMillis)
                reconnectDelayMillis = (reconnectDelayMillis * 2).coerceAtMost(MAX_RECONNECT_DELAY_MILLIS)
            }
        }
    }

    private companion object {
        const val INITIAL_RECONNECT_DELAY_MILLIS = 1_000L
        const val MAX_RECONNECT_DELAY_MILLIS = 30_000L
    }
}
