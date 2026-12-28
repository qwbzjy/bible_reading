package com.wenbo.biblereading.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderSchedulerTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun nextTrigger_laterToday() {
        val now = ZonedDateTime.of(2026, 3, 10, 7, 30, 0, 0, zone)
        val next = ReminderScheduler.nextTriggerMillis(8, 0, now)
        assertEquals(now.withHour(8).withMinute(0).withSecond(0).withNano(0).toInstant().toEpochMilli(), next)
    }

    @Test
    fun nextTrigger_alreadyPassedGoesToTomorrow() {
        val now = ZonedDateTime.of(2026, 3, 10, 8, 0, 0, 0, zone)
        val next = ReminderScheduler.nextTriggerMillis(8, 0, now)
        assertEquals(now.plusDays(1).toInstant().toEpochMilli(), next)
    }

    @Test
    fun nextTrigger_customMinutes() {
        val now = ZonedDateTime.of(2026, 3, 10, 21, 15, 0, 0, zone)
        val next = ReminderScheduler.nextTriggerMillis(21, 30, now)
        assertEquals(now.withMinute(30).toInstant().toEpochMilli(), next)
    }
}
