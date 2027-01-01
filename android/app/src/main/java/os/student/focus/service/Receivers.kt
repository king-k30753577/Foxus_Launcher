package os.student.focus.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch
import os.student.focus.FocusApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? FocusApp ?: return
        val pending = goAsync()
        app.graph.scope.launch {
            try {
                app.graph.sessions.refresh()
                if (app.graph.sessions.status.value.active) {
                    FocusSessionService.start(app)
                }
            } catch (t: Throwable) {
                LocalLog.e(app, "boot", "recovery failed", t)
            } finally {
                pending.finish()
            }
        }
    }
}

class SessionAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? FocusApp ?: return
        val pending = goAsync()
        app.graph.scope.launch {
            try {
                app.graph.sessions.refresh()
                if (!app.graph.sessions.status.value.active) {
                    FocusSessionService.stop(app)
                } else {
                    FocusSessionService.start(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class HealthWorker(
    context: Context,
    params: androidx.work.WorkerParameters,
) : androidx.work.CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? FocusApp ?: return Result.success()
        val a11y = PermissionsHealth.accessibilityEnabled(app)
        val overlay = PermissionsHealth.canOverlay(app)
        val battery = PermissionsHealth.ignoringBattery(app)
        LocalLog.e(app, "health", "a11y=$a11y overlay=$overlay battery=$battery", null)
        app.graph.sessions.refresh()
        return Result.success()
    }
}
