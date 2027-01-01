package os.student.focus.core

/**
 * Persistent focus time model.
 *
 * Same boot: remaining time comes from elapsedRealtime (monotonic).
 * Wall-clock expiry is stored for reboot recovery.
 * If the wall clock and the monotonic clock disagree past [skewThresholdMs],
 * the shorter remaining time wins so a user cannot extend a session by
 * setting the clock back, and a forward jump still ends the session.
 */
data class SessionSnapshot(
    val id: String,
    val durationMs: Long,
    val startedWallMs: Long,
    val endsWallMs: Long,
    val startedElapsedMs: Long,
    val bootCount: Int,
    val profileId: String,
    val active: Boolean,
)

enum class ClockTrust { SAME_BOOT, REBOOTED, CLOCK_SKEW }

data class SessionStatus(
    val active: Boolean,
    val remainingMs: Long,
    val trust: ClockTrust,
    val expired: Boolean,
)

object SessionClock {
    const val SKEW_THRESHOLD_MS = 5_000L

    fun status(
        snap: SessionSnapshot?,
        nowWallMs: Long,
        nowElapsedMs: Long,
        currentBootCount: Int,
    ): SessionStatus {
        if (snap == null || !snap.active || snap.durationMs <= 0L) {
            return SessionStatus(false, 0L, ClockTrust.SAME_BOOT, expired = true)
        }
        val rebooted = currentBootCount != snap.bootCount || nowElapsedMs + 1_000L < snap.startedElapsedMs
        if (!rebooted) {
            val endsElapsed = snap.startedElapsedMs + snap.durationMs
            val remainingMono = (endsElapsed - nowElapsedMs).coerceAtLeast(0L)
            val remainingWall = (snap.endsWallMs - nowWallMs).coerceAtLeast(0L)
            val skew = kotlin.math.abs(remainingMono - remainingWall) > SKEW_THRESHOLD_MS
            val remaining = if (skew) minOf(remainingMono, remainingWall) else remainingMono
            val expired = remaining <= 0L
            return SessionStatus(
                active = !expired,
                remainingMs = remaining,
                trust = if (skew) ClockTrust.CLOCK_SKEW else ClockTrust.SAME_BOOT,
                expired = expired,
            )
        }
        val remainingWall = snap.endsWallMs - nowWallMs
        val remaining = when {
            remainingWall <= 0L -> 0L
            remainingWall > snap.durationMs -> snap.durationMs
            else -> remainingWall
        }
        val skew = remainingWall > snap.durationMs || nowWallMs + 60_000L < snap.startedWallMs
        val expired = remaining <= 0L
        return SessionStatus(
            active = !expired,
            remainingMs = remaining,
            trust = if (skew) ClockTrust.CLOCK_SKEW else ClockTrust.REBOOTED,
            expired = expired,
        )
    }
}
