package com.se114.cafe.network

import android.util.Log
import com.google.gson.JsonParser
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

internal sealed interface StaffOrderRealtimeEvent {
    data object Connected : StaffOrderRealtimeEvent
    data object Disconnected : StaffOrderRealtimeEvent
    data class OrderCreated(val orderId: Long) : StaffOrderRealtimeEvent
}

internal class StaffOrderRealtimeClient(
    client: OkHttpClient,
    request: Request
) {
    private val client = client.newBuilder()
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val request = request

    internal fun events(): Flow<StaffOrderRealtimeEvent> = flow {
        var reconnectDelayMillis = 1_000L
        while (currentCoroutineContext().isActive) {
            val events = Channel<StaffOrderRealtimeEvent>(Channel.UNLIMITED)
            val socket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    events.trySend(StaffOrderRealtimeEvent.Connected)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    try {
                        parseStaffOrderEvent(text)?.let(events::trySend)
                    } catch (error: IllegalArgumentException) {
                        Log.w(TAG, "Ignoring invalid staff order event", error)
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    events.trySend(StaffOrderRealtimeEvent.Disconnected)
                    events.close()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.w(TAG, "Staff order WebSocket disconnected", t)
                    events.trySend(StaffOrderRealtimeEvent.Disconnected)
                    events.close()
                }
            })

            try {
                for (event in events) {
                    if (event == StaffOrderRealtimeEvent.Connected) reconnectDelayMillis = 1_000L
                    emit(event)
                }
            } finally {
                socket.cancel()
                events.cancel()
            }

            if (currentCoroutineContext().isActive) {
                delay(reconnectDelayMillis)
                reconnectDelayMillis = (reconnectDelayMillis * 2).coerceAtMost(MAX_RECONNECT_DELAY_MILLIS)
            }
        }
    }

    private companion object {
        const val TAG = "StaffOrderRealtime"
        const val MAX_RECONNECT_DELAY_MILLIS = 30_000L
    }
}

internal fun parseStaffOrderEvent(message: String): StaffOrderRealtimeEvent? {
    val payload = try {
        JsonParser.parseString(message)
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Malformed staff order event", error)
    }
    if (!payload.isJsonObject) throw IllegalArgumentException("Staff order event must be a JSON object")

    val objectPayload = payload.asJsonObject
    val type = try {
        objectPayload.get("type")?.takeUnless { it.isJsonNull }?.asString
            ?: throw IllegalArgumentException("Staff order event is missing its type")
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Staff order event has an invalid type", error)
    }
    if (type != "order.created") return null

    val orderId = try {
        objectPayload.get("orderId")?.takeUnless { it.isJsonNull }?.asLong
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Staff order event has an invalid orderId", error)
    } ?: throw IllegalArgumentException("Staff order event is missing its orderId")
    if (orderId <= 0L) throw IllegalArgumentException("Staff order event has an invalid orderId")

    return StaffOrderRealtimeEvent.OrderCreated(orderId)
}
