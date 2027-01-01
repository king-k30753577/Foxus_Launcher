package os.student.focus.blocking

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import os.student.focus.service.LocalLog

class StudentDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        LocalLog.e(context, "dpm", "device admin enabled", null)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        LocalLog.e(context, "dpm", "device admin disabled", null)
    }
}

object ManagedMode {
    fun admin(context: Context) = ComponentName(context, StudentDeviceAdminReceiver::class.java)

    fun isDeviceOwner(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        return dpm.isDeviceOwnerApp(context.packageName)
    }

    fun isAdmin(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        return dpm.isAdminActive(admin(context))
    }

    fun apply(context: Context, enabled: Boolean, extraPackages: List<String>) {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return
        if (!dpm.isDeviceOwnerApp(context.packageName)) return
        val component = admin(context)
        if (!enabled) {
            runCatching { dpm.setLockTaskPackages(component, emptyArray()) }
            return
        }
        val allow = LinkedHashSet<String>()
        allow += context.packageName
        listOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.phone",
            "com.android.emergency",
            "com.android.server.telecom",
            "com.android.settings",
        ).forEach { pkg ->
            if (installed(context, pkg)) allow += pkg
        }
        extraPackages.forEach { if (installed(context, it)) allow += it }
        dpm.setLockTaskPackages(component, allow.toTypedArray())
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            dpm.setLockTaskFeatures(
                component,
                DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO or
                    DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS or
                    DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD or
                    DevicePolicyManager.LOCK_TASK_FEATURE_HOME,
            )
        }
    }

    fun release(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        if (!dpm.isDeviceOwnerApp(context.packageName)) return false
        return runCatching {
            dpm.clearDeviceOwnerApp(context.packageName)
            true
        }.getOrElse {
            LocalLog.e(context, "dpm", "release failed", it)
            false
        }
    }

    private fun installed(context: Context, pkg: String) = runCatching {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)
}
