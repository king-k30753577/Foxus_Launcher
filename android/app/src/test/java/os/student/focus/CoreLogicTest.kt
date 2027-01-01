package os.student.focus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import os.student.focus.core.ActivePolicy
import os.student.focus.core.Calculator
import os.student.focus.core.ClockTrust
import os.student.focus.core.ContentKind
import os.student.focus.core.FilterAction
import os.student.focus.core.ObservedContent
import os.student.focus.core.PolicyEngine
import os.student.focus.core.RulesCodec
import os.student.focus.core.RulesStore
import os.student.focus.core.SessionClock
import os.student.focus.core.SessionSnapshot
import os.student.focus.core.YoutubeFilter
import os.student.focus.core.YoutubeWhitelist
import os.student.focus.launcher.HomeCell
import os.student.focus.launcher.HomeLayouts
import os.student.focus.launcher.HomePage
import os.student.focus.theme.BuiltInThemes
import os.student.focus.theme.rgbChannelsEqual
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId

class CoreLogicTest {
    private fun snap() = SessionSnapshot(
        id = "s",
        durationMs = 60_000,
        startedWallMs = 1_000_000,
        endsWallMs = 1_060_000,
        startedElapsedMs = 500_000,
        bootCount = 3,
        profileId = "study",
        active = true,
    )

    @Test
    fun sameBootUsesMonotonicClock() {
        val status = SessionClock.status(snap(), nowWallMs = 1_030_000, nowElapsedMs = 530_000, currentBootCount = 3)
        assertTrue(status.active)
        assertEquals(30_000, status.remainingMs)
        assertEquals(ClockTrust.SAME_BOOT, status.trust)
    }

    @Test
    fun clockSkewUsesShorterRemaining() {
        val status = SessionClock.status(snap(), nowWallMs = 1_050_000, nowElapsedMs = 510_000, currentBootCount = 3)
        assertEquals(10_000, status.remainingMs)
        assertEquals(ClockTrust.CLOCK_SKEW, status.trust)
    }

    @Test
    fun rebootUsesWallClockAndCapsRollback() {
        val rebooted = SessionClock.status(snap(), nowWallMs = 1_030_000, nowElapsedMs = 2_000, currentBootCount = 4)
        assertEquals(ClockTrust.REBOOTED, rebooted.trust)
        assertEquals(30_000, rebooted.remainingMs)
        val rolled = SessionClock.status(snap(), nowWallMs = 900_000, nowElapsedMs = 2_000, currentBootCount = 4)
        assertEquals(ClockTrust.CLOCK_SKEW, rolled.trust)
        assertEquals(60_000, rolled.remainingMs)
    }

    @Test
    fun expiryClearsSession() {
        val status = SessionClock.status(snap(), nowWallMs = 1_060_000, nowElapsedMs = 560_000, currentBootCount = 3)
        assertFalse(status.active)
        assertTrue(status.expired)
        assertEquals(0, status.remainingMs)
    }

    @Test
    fun policyNeverBlocksEssentialsAndRespectsLists() {
        val policy = ActivePolicy(true, false, setOf("com.game.bad"), setOf("com.study.ok"), setOf("SOCIAL", "ENTERTAINMENT"), false)
        assertFalse(PolicyEngine.decide("com.android.dialer", "OTHER", policy).block)
        assertFalse(PolicyEngine.decide("com.android.settings", "OTHER", policy).block)
        assertTrue(PolicyEngine.decide("com.android.settings", "OTHER", policy.copy(strictSettings = true)).block)
        assertTrue(PolicyEngine.decide("com.game.bad", "GAME", policy).block)
        assertFalse(PolicyEngine.decide("com.study.ok", "SOCIAL", policy).block)
        assertTrue(PolicyEngine.decide("com.chat.app", "SOCIAL", policy).block)
        assertTrue(PolicyEngine.decide("com.video.app", "VIDEO", policy).block)
        assertFalse(PolicyEngine.decide("com.video.app", "VIDEO", policy.copy(focusActive = false, scheduleActive = false)).block)
        assertFalse(PolicyEngine.decide("", null, policy).block)
    }

    @Test
    fun youtubeDefaultDenyAndShortsStayCovered() {
        val list = YoutubeWhitelist(channels = setOf("UCAPPROVED"), videos = setOf("vidapproved1"), playlists = setOf("PLyes"))
        assertEquals(FilterAction.ALLOW, YoutubeFilter.evaluate(ObservedContent(ContentKind.CHANNEL, channelId = "UCAPPROVED"), list))
        assertEquals(FilterAction.ALLOW, YoutubeFilter.evaluate(ObservedContent(ContentKind.VIDEO, videoId = "vidapproved1"), list))
        assertEquals(FilterAction.ALLOW, YoutubeFilter.evaluate(ObservedContent(ContentKind.VIDEO, playlistId = "PLyes"), list))
        assertEquals(FilterAction.COVER, YoutubeFilter.evaluate(ObservedContent(ContentKind.CHANNEL, channelId = "UCNO"), list))
        assertEquals(FilterAction.COVER, YoutubeFilter.evaluate(ObservedContent(ContentKind.SHORT, channelId = "UCAPPROVED", isShort = true), list))
        assertEquals(FilterAction.COVER, YoutubeFilter.evaluate(ObservedContent(ContentKind.UNKNOWN, title = "Khan Academy calculus"), list))
        assertEquals(FilterAction.ALLOW, YoutubeFilter.evaluate(ObservedContent(ContentKind.NAVIGATION), list))
        val parsed = YoutubeFilter.parseSignals(listOf("https://www.youtube.com/shorts/abcdefghijk"))
        assertTrue(parsed.isShort)
        assertEquals(FilterAction.COVER, YoutubeFilter.evaluate(parsed, list))
    }

    @Test
    fun rulesRejectInvalidAndKeepLastGood() {
        val dir = File.createTempFile("rules", "dir")
        dir.delete()
        dir.mkdirs()
        val good = """{"version":1,"blockedPackages":["a.b"],"schedules":[],"focusProfiles":[{"id":"study","blockedCategories":["GAME"]}]}"""
        val bad = """{"version":2}"""
        assertTrue(RulesStore.apply(dir, good).ok)
        assertEquals(listOf("a.b"), RulesStore.load(dir).blockedPackages)
        val rejected = RulesStore.apply(dir, bad)
        assertFalse(rejected.ok)
        assertEquals(listOf("a.b"), rejected.rules.blockedPackages)
        assertTrue(RulesCodec.parse("{").isFailure)
        val zone = ZoneId.of("UTC")
        val evening = LocalDateTime.of(2026, 1, 5, 19, 0).atZone(zone)
        val rules = RulesCodec.parse(good).getOrThrow().copy(
            schedules = listOf(os.student.focus.core.StudySchedule("evening", listOf(1), "18:00", "21:00", "study")),
        )
        assertNotNull(RulesCodec.scheduleActive(rules, evening))
        assertNull(RulesCodec.scheduleActive(rules, evening.withHour(10)))
        dir.deleteRecursively()
    }

    @Test
    fun themesAndCalculatorAndReflow() {
        assertEquals(10, BuiltInThemes.all.size)
        assertEquals(BuiltInThemes.all.map { it.id }.toSet().size, 10)
        val gray = BuiltInThemes.byId("grayscale")!!
        assertTrue(gray.rgbChannelsEqual(gray.background))
        assertTrue(gray.monochromeIcons)
        assertEquals(4.0, Calculator.evaluate("(2+3)*4")!! / 5, 0.0)
        assertEquals(20.0, Calculator.evaluate("(2+3)*4")!!, 0.0)
        assertNull(Calculator.evaluate("2/0"))
        assertNull(Calculator.evaluate("hello"))
        val layout = HomeLayouts.blank(4, 5, 1).copy(
            pages = listOf(HomePage(listOf(HomeCell(type = "app", packageName = "a"), HomeCell(type = "app", packageName = "b")) + List(18) { HomeCell() })),
        )
        val reflowed = HomeLayouts.reflow(layout, 3, 4)
        assertEquals(3, reflowed.gridColumns)
        assertEquals(2, reflowed.pages.first().cells.count { it.type == "app" })
    }
}
