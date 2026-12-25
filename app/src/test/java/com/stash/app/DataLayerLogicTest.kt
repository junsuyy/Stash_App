package com.stash.app

import com.stash.app.data.local.dao.CompletedTaskStamp
import com.stash.app.data.repository.StashRepository
import com.stash.app.ui.components.heatmapLevelForCount
import com.stash.app.worker.OverdueCheckWorker
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class DataLayerLogicTest {
    @Test
    fun bucketAndStreakCountConsecutiveDaysUntilTodayOrYesterday() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 25)
        val ts = listOf(
            today.minusDays(2).atTime(9, 0).toInstant(zone).toEpochMilli(),
            today.minusDays(1).atTime(10, 0).toInstant(zone).toEpochMilli(),
            today.minusDays(1).atTime(15, 0).toInstant(zone).toEpochMilli(),
            today.minusDays(4).atTime(8, 0).toInstant(zone).toEpochMilli()
        )

        val buckets = StashRepository.bucketCompletionsByDay(ts, zone)
        assertEquals(2, buckets[today.minusDays(1)])
        assertEquals(1, buckets[today.minusDays(2)])
        assertEquals(2, StashRepository.calculateStreakDays(buckets, today))
    }

    @Test
    fun streakIsZeroWhenNeitherTodayNorYesterdayHasCompletions() {
        val today = LocalDate.of(2026, 12, 25)
        val buckets = mapOf(today.minusDays(2) to 3)
        assertEquals(0, StashRepository.calculateStreakDays(buckets, today))
    }

    @Test
    fun heatmapLevelsMatchDesignSpecThresholds() {
        assertEquals(0, heatmapLevelForCount(0))
        assertEquals(1, heatmapLevelForCount(1))
        assertEquals(1, heatmapLevelForCount(2))
        assertEquals(2, heatmapLevelForCount(3))
        assertEquals(2, heatmapLevelForCount(4))
        assertEquals(3, heatmapLevelForCount(5))
        assertEquals(3, heatmapLevelForCount(6))
        assertEquals(4, heatmapLevelForCount(7))
        assertEquals(4, heatmapLevelForCount(12))
    }

    @Test
    fun overdueCompletionDaysFlagsDaysWithSevenDayOldCompletions() {
        val zone = ZoneOffset.UTC
        val dayOne = LocalDate.of(2026, 12, 20)
        val dayTwo = LocalDate.of(2026, 12, 21)
        val dayOneComplete = dayOne.atTime(10, 0).toInstant(zone).toEpochMilli()
        val dayTwoComplete = dayTwo.atTime(12, 0).toInstant(zone).toEpochMilli()

        val records = listOf(
            CompletedTaskStamp(
                createdAt = dayOneComplete - StashRepository.OVERDUE_AGE_MS,
                completedAt = dayOneComplete
            ),
            CompletedTaskStamp(
                createdAt = dayTwoComplete - (2L * 24L * 60L * 60L * 1000L),
                completedAt = dayTwoComplete
            )
        )

        val flagged = StashRepository.overdueCompletionDays(records, zone)
        assertEquals(setOf(dayOne), flagged)
    }

    @Test
    fun calculateInitialDelayMinutesTargetsSameDayOrNextDayHour() {
        val morning = LocalDateTime.of(2026, 12, 26, 7, 30)
        assertEquals(90L, OverdueCheckWorker.calculateInitialDelayMinutes(9, morning))

        val evening = LocalDateTime.of(2026, 12, 26, 10, 0)
        assertEquals(23L * 60L, OverdueCheckWorker.calculateInitialDelayMinutes(9, evening))
    }
}
