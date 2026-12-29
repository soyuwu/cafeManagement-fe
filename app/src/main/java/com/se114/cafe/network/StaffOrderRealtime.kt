package com.se114.cafe.network

import android.util.Log
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import okhttp3.OkHttpClient
import okhttp3.Request

internal sealed interface StaffOrderRealtimeEvent {
    data object Connected : StaffOrderRealtimeEvent
    data object Disconnected : StaffOrderRealtimeEvent
    data class OrderCreated(val orderId: Long) : StaffOrderRealtimeEvent
}

internal class StaffOrderRealtimeClient(
    client: OkHttpClient,
    request: Request
) {
    private val socket = ReconnectingWebSocket(client, request, TAG)

    internal fun events(): Flow<StaffOrderRealtimeEvent> = flow {
        socket.frames().collect { frame ->
            when (frame) {
                WebSocketFrame.Connected -> emit(StaffOrderRealtimeEvent.Connected)
                WebSocketFrame.Disconnected -> emit(StaffOrderRealtimeEvent.Disconnected)
                is WebSocketFrame.Text -> try {
                    parseStaffOrderEvent(frame.value)?.let { emit(it) }
                } catch (error: IllegalArgumentException) {
                    Log.w(TAG, "Ignoring invalid staff order event", error)
                }
            }
        }
    }

    private companion object { const val TAG = "StaffOrderRealtime" }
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
