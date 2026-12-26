package com.stash.app

import com.stash.app.data.local.ItemType
import com.stash.app.data.local.NoteEntity
import com.stash.app.data.local.NoteMediaEntity
import com.stash.app.data.local.NoteWithDetails
import com.stash.app.data.local.dao.CompletedTaskStamp
import com.stash.app.data.prefs.AppLanguage
import com.stash.app.data.prefs.AppThemeMode
import com.stash.app.data.repository.StashRepository
import com.stash.app.ui.components.argbLongToHexLabel
import com.stash.app.ui.components.argbLongToHsvTriple
import com.stash.app.ui.components.heatmapLevelForCount
import com.stash.app.ui.components.hsvToArgbLong
import com.stash.app.ui.theme.StashDarkPalette
import com.stash.app.ui.theme.StashLightPalette
import com.stash.app.ui.theme.stringsFor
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

    @Test
    fun recentCompletedTasksKeepUnder24hAndDropAt24h() {
        val nowMs = 1_766_700_000_000L
        val under24h = nowMs - (StashRepository.RECENT_COMPLETED_WINDOW_MS - 1L)
        val recentOlder = nowMs - (2L * 60L * 60L * 1000L)
        val exact24h = nowMs - StashRepository.RECENT_COMPLETED_WINDOW_MS

        fun task(id: Long, completed: Boolean, completedAt: Long?) = NoteWithDetails(
            note = NoteEntity(
                id = id,
                type = ItemType.TASK,
                title = "Task $id",
                isCompleted = completed,
                completedAt = completedAt
            ),
            category = null,
            subTasks = emptyList()
        )

        val result = StashRepository.filterRecentCompletedTasks(
            tasks = listOf(
                task(1L, true, under24h),
                task(2L, true, recentOlder),
                task(3L, true, exact24h),
                task(4L, false, recentOlder)
            ),
            nowMs = nowMs
        )

        assertEquals(listOf(2L, 1L), result.map { it.note.id })
    }

    @Test
    fun partitionTasksWithHoldKeepsToggledTaskInPreToggleBucket() {
        val nowMs = 1_766_700_000_000L
        fun task(id: Long, completed: Boolean, completedAt: Long? = null) = NoteWithDetails(
            note = NoteEntity(
                id = id,
                type = ItemType.TASK,
                title = "Task $id",
                isCompleted = completed,
                completedAt = completedAt
            ),
            category = null,
            subTasks = emptyList()
        )

        val (pendingAfterCheck, completedAfterCheck) = StashRepository.partitionTasksWithHold(
            tasks = listOf(task(1L, completed = true, completedAt = nowMs)),
            heldBuckets = mapOf(1L to false),
            nowMs = nowMs
        )
        assertEquals(listOf(1L), pendingAfterCheck.map { it.note.id })
        assertEquals(emptyList<Long>(), completedAfterCheck.map { it.note.id })

        val (pendingAfterUncheck, completedAfterUncheck) = StashRepository.partitionTasksWithHold(
            tasks = listOf(task(2L, completed = false, completedAt = null)),
            heldBuckets = mapOf(2L to true),
            nowMs = nowMs
        )
        assertEquals(emptyList<Long>(), pendingAfterUncheck.map { it.note.id })
        assertEquals(listOf(2L), completedAfterUncheck.map { it.note.id })
    }

    @Test
    fun categoryCustomColorHsvRoundTripsWithinChannelPrecision() {
        assertEquals("#2563EB", argbLongToHexLabel(0xFF2563EBL))

        val hex = hsvToArgbLong(hue = 210f, saturation = 0.8f, value = 0.9f)
        assertEquals(0xFFL, (hex ushr 24) and 0xFFL)

        val (hue, sat, value) = argbLongToHsvTriple(hex)
        assertEquals(210f, hue, 1.5f)
        assertEquals(0.8f, sat, 0.02f)
        assertEquals(0.9f, value, 0.02f)
    }

    @Test
    fun themeAndLanguageStorageDefaultsAndRoundTrip() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorage(null))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorage("dark"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorage("system"))

        assertEquals(AppLanguage.EN, AppLanguage.fromStorage(null))
        assertEquals(AppLanguage.ID, AppLanguage.fromStorage("id"))

        assertEquals("Tasks", stringsFor(AppLanguage.EN).tasksTitle)
        assertEquals("Tugas", stringsFor(AppLanguage.ID).tasksTitle)
        assertEquals(StashLightPalette.heatmapLevels.size, StashDarkPalette.heatmapLevels.size)
    }

    @Test
    fun orderedMediaItemsSortsMultiMediaAndFallsBackToLegacyFields() {
        val multi = NoteWithDetails(
            note = NoteEntity(id = 1L, type = ItemType.IMAGE),
            category = null,
            subTasks = emptyList(),
            mediaItems = listOf(
                NoteMediaEntity(id = 2L, noteId = 1L, type = ItemType.AUDIO, filePath = "/a.m4a", sortOrder = 2),
                NoteMediaEntity(id = 1L, noteId = 1L, type = ItemType.IMAGE, filePath = "/b.jpg", sortOrder = 0)
            )
        )
        assertEquals(listOf("/b.jpg", "/a.m4a"), multi.orderedMediaItems().map { it.filePath })

        val legacy = NoteWithDetails(
            note = NoteEntity(
                id = 2L,
                type = ItemType.VIDEO,
                mediaPath = "/legacy.mp4",
                audioPath = "/legacy.m4a"
            ),
            category = null,
            subTasks = emptyList()
        )
        assertEquals(
            listOf(ItemType.VIDEO to "/legacy.mp4", ItemType.AUDIO to "/legacy.m4a"),
            legacy.orderedMediaItems().map { it.type to it.filePath }
        )
        assertEquals(5, StashRepository.MAX_MEDIA_ATTACHMENTS)
    }

    @Test
    fun endOfLocalDayMillisTargetsLastMillisecondOfDate() {
        val date = LocalDate.of(2026, 12, 27)
        val endMs = StashRepository.endOfLocalDayMillis(date, ZoneOffset.UTC)
        val nextStartMs = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals(nextStartMs - 1L, endMs)
    }
}
