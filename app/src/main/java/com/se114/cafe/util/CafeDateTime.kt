package com.se114.cafe.util

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal object CafeDateTime {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val clockFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val fullFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm")

    fun clock(timestamp: String): String = parse(timestamp).atZone(zone).format(clockFormatter)

    fun fullDateTime(timestamp: String): String = parse(timestamp).atZone(zone).format(fullFormatter)

    fun minutesSince(timestamp: String, now: Instant = Instant.now()): Long =
        Duration.between(parse(timestamp), now).toMinutes().coerceAtLeast(0)

    fun today(now: Instant = Instant.now()) = now.atZone(zone).toLocalDate()

    private fun parse(timestamp: String): Instant = OffsetDateTime.parse(timestamp).toInstant()
}
