package com.se114.cafe.network

import android.util.Log
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import okhttp3.OkHttpClient
import okhttp3.Request

internal enum class AdminDataResource(val wireValue: String) {
    CATALOG("catalog"),
    STAFF("staff"),
    REPORTS("reports")
}

internal sealed interface AdminRealtimeEvent {
    data object Connected : AdminRealtimeEvent
    data object Disconnected : AdminRealtimeEvent
    data class DataChanged(val resource: AdminDataResource) : AdminRealtimeEvent
}

internal class AdminRealtimeClient(client: OkHttpClient, request: Request) {
    private val socket = ReconnectingWebSocket(client, request, TAG)

    internal fun events(): Flow<AdminRealtimeEvent> = flow {
        socket.frames().collect { frame ->
            when (frame) {
                WebSocketFrame.Connected -> emit(AdminRealtimeEvent.Connected)
                WebSocketFrame.Disconnected -> emit(AdminRealtimeEvent.Disconnected)
                is WebSocketFrame.Text -> try {
                    parseAdminRealtimeEvent(frame.value)?.let { emit(it) }
                } catch (error: IllegalArgumentException) {
                    Log.w(TAG, "Ignoring invalid admin event", error)
                }
            }
        }
    }

    private companion object { const val TAG = "AdminRealtime" }
}

internal fun parseAdminRealtimeEvent(message: String): AdminRealtimeEvent.DataChanged? {
    val payload = try {
        JsonParser.parseString(message)
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Malformed admin event", error)
    }
    if (!payload.isJsonObject) throw IllegalArgumentException("Admin event must be a JSON object")
    val objectPayload = payload.asJsonObject
    val type = try {
        objectPayload.get("type")?.takeUnless { it.isJsonNull }?.asString
            ?: throw IllegalArgumentException("Admin event is missing its type")
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Admin event has an invalid type", error)
    }
    if (type != "admin.data.changed") return null

    val resourceName = try {
        objectPayload.get("resource")?.takeUnless { it.isJsonNull }?.asString
            ?: throw IllegalArgumentException("Admin event is missing its resource")
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Admin event has an invalid resource", error)
    }
    val resource = AdminDataResource.entries.find { it.wireValue == resourceName }
        ?: throw IllegalArgumentException("Admin event has an unknown resource")
    return AdminRealtimeEvent.DataChanged(resource)
}
