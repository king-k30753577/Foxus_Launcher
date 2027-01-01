package os.student.focus.focus

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import os.student.focus.core.ClockTrust
import os.student.focus.core.SessionClock
import os.student.focus.core.SessionSnapshot
import os.student.focus.core.SessionStatus
import os.student.focus.data.FocusDatabase
import os.student.focus.data.SessionHistoryEntity
import os.student.focus.data.SettingsStore
import os.student.focus.service.LocalLog
import os.student.focus.service.SessionAlarmReceiver
import java.util.UUID

class FocusSessionManager(
    private val context: Context,
    private val db: FocusDatabase,
    private val settings: SettingsStore,
) {
    private val mutex = Mutex()
    private val _status = MutableStateFlow(SessionStatus(false, 0L, ClockTrust.SAME_BOOT, true))
    val status: StateFlow<SessionStatus> = _status
    private val _snap = MutableStateFlow<SessionSnapshot?>(null)
    val snapshot: StateFlow<SessionSnapshot?> = _snap

    suspend fun refresh() {
        val snap = settings.readSession()
        val next = SessionClock.status(snap, System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount())
        if (snap != null && snap.active && next.expired) {
            complete("expired")
            return
        }
        _snap.value = if (next.active) snap else null
        _status.value = next
    }

    suspend fun start(durationMs: Long, profileId: String) {
        mutex.withLock {
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            val snap = SessionSnapshot(
                id = UUID.randomUUID().toString(),
                durationMs = durationMs.coerceIn(60_000L, 6 * 60 * 60 * 1000L),
                startedWallMs = nowWall,
                endsWallMs = nowWall + durationMs,
                startedElapsedMs = nowElapsed,
                bootCount = bootCount(),
                profileId = profileId,
                active = true,
            )
            settings.writeSession(snap)
            db.sessions().upsert(
                SessionHistoryEntity(
                    id = snap.id,
                    startedWallMs = snap.startedWallMs,
                    endsWallMs = snap.endsWallMs,
                    durationMs = snap.durationMs,
                    profileId = profileId,
                    completed = false,
                    endedReason = "running",
                ),
            )
            scheduleAlarm(snap.endsWallMs)
            _snap.value = snap
            _status.value = SessionClock.status(snap, nowWall, nowElapsed, snap.bootCount)
        }
    }

    suspend fun complete(reason: String) {
        mutex.withLock {
            val snap = _snap.value ?: settings.readSession()
            if (snap != null) {
                db.sessions().upsert(
                    SessionHistoryEntity(
                        id = snap.id,
                        startedWallMs = snap.startedWallMs,
                        endsWallMs = System.currentTimeMillis(),
                        durationMs = snap.durationMs,
                        profileId = snap.profileId,
                        completed = reason == "expired" || reason == "completed",
                        endedReason = reason,
                    ),
                )
            }
            settings.writeSession(null)
            cancelAlarm()
            _snap.value = null
            _status.value = SessionStatus(false, 0L, ClockTrust.SAME_BOOT, true)
        }
    }

    fun bootCount(): Int = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
    }.getOrElse {
        LocalLog.e(context, "clock", "BOOT_COUNT unreadable", it)
        -1
    }

    private fun scheduleAlarm(endsWallMs: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending()
        try {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsWallMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsWallMs, pi)
            }
        } catch (t: Throwable) {
            LocalLog.e(context, "alarm", "schedule failed", t)
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsWallMs, pi) }
        }
    }

    private fun cancelAlarm() {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pending())
    }

    private fun pending(): PendingIntent {
        val intent = Intent(context, SessionAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            42,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
