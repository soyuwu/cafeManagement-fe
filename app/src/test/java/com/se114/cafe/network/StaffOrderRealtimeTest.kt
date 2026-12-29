package com.se114.cafe.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StaffOrderRealtimeTest {
    @Test fun parsesNewOrderNotification() {
        assertEquals(
            StaffOrderRealtimeEvent.OrderCreated(123L),
            parseStaffOrderEvent("""{"type":"order.created","orderId":123,"occurredAt":"2026-12-29T15:00:00Z"}""")
        )
    }

    @Test fun ignoresUnknownEventTypes() {
        assertNull(parseStaffOrderEvent("""{"type":"order.updated","orderId":123}"""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNewOrderEventWithoutId() {
        parseStaffOrderEvent("""{"type":"order.created"}""")
    }
}
