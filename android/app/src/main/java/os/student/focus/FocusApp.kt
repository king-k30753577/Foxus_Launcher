package os.student.focus

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import os.student.focus.blocking.AppBlockManager
import os.student.focus.data.FocusDatabase
import os.student.focus.data.SettingsStore
import os.student.focus.focus.FocusSessionManager
import os.student.focus.launcher.LauncherRepository
import os.student.focus.service.FocusSessionService
import os.student.focus.service.HealthWorker
import os.student.focus.theme.ThemeRepository
import java.util.concurrent.TimeUnit

class FocusApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        createChannels()
        graph.scope.launch {
            graph.blocks.load()
            graph.blocks.strictSettings = graph.settings.strictSettings.first()
            graph.sessions.refresh()
            graph.launcher.refresh()
            if (graph.sessions.status.value.active) {
                FocusSessionService.start(this@FocusApp)
            }
        }
        graph.launcher.startWatching {
            graph.scope.launch { graph.launcher.refresh() }
        }
        val work = PeriodicWorkRequestBuilder<HealthWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "focus-health",
            ExistingPeriodicWorkPolicy.UPDATE,
            work,
        )
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_FOCUS, "Focus session", NotificationManager.IMPORTANCE_LOW),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_REMIND, "Study reminders", NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    companion object {
        const val CHANNEL_FOCUS = "focus"
        const val CHANNEL_REMIND = "remind"
    }
}

class AppGraph(val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val db = FocusDatabase.get(app)
    val settings = SettingsStore(app)
    val themes = ThemeRepository(db)
    val sessions = FocusSessionManager(app, db, settings)
    val blocks = AppBlockManager(app, db, settings, sessions)
    val launcher = LauncherRepository(app, db)
}
