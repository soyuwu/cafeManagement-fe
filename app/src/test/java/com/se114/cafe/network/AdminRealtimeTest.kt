package com.se114.cafe.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdminRealtimeTest {
    @Test fun parsesAdminDataChangeResource() {
        assertEquals(
            AdminRealtimeEvent.DataChanged(AdminDataResource.REPORTS),
            parseAdminRealtimeEvent("""{"type":"admin.data.changed","resource":"reports","occurredAt":"2026-12-29T15:00:00Z"}""")
        )
    }

    @Test fun ignoresUnknownAdminEventTypes() {
        assertNull(parseAdminRealtimeEvent("""{"type":"order.created","resource":"catalog"}"""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownAdminResources() {
        parseAdminRealtimeEvent("""{"type":"admin.data.changed","resource":"users"}""")
    }
}
