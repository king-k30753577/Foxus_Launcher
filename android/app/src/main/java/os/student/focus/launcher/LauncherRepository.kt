package os.student.focus.launcher

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import os.student.focus.data.AppMetaEntity
import os.student.focus.data.FocusDatabase
import os.student.focus.service.LocalLog

data class LaunchableApp(
    val packageName: String,
    val label: String,
    val category: String,
    val hidden: Boolean,
    val favorite: Boolean,
    val order: Int,
)

class LauncherRepository(
    private val context: Context,
    private val db: FocusDatabase,
) {
    private val pm: PackageManager = context.packageManager
    private val _apps = MutableStateFlow<List<LaunchableApp>>(emptyList())
    val apps: StateFlow<List<LaunchableApp>> = _apps
    private var meta: Map<String, AppMetaEntity> = emptyMap()

    fun startWatching(onChange: () -> Unit) {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return
        launcherApps.registerCallback(object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) = onChange()
            override fun onPackageAdded(packageName: String, user: android.os.UserHandle) = onChange()
            override fun onPackageChanged(packageName: String, user: android.os.UserHandle) = onChange()
            override fun onPackagesAvailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) = onChange()
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) = onChange()
        }, android.os.Handler(android.os.Looper.getMainLooper()))
    }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        meta = runCatching { db.appMeta().all().first().associateBy { it.packageName } }.getOrElse {
            LocalLog.e(context, "apps", "meta read failed", it)
            emptyMap()
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrElse {
            LocalLog.e(context, "apps", "query failed", it)
            emptyList()
        }
        val list = resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@mapNotNull null
            val m = meta[pkg]
            val rawLabel = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            LaunchableApp(
                packageName = pkg,
                label = m?.labelOverride?.takeIf { it.isNotBlank() } ?: rawLabel,
                category = m?.categoryOverride?.takeIf { it.isNotBlank() } ?: guessCategory(pkg, rawLabel, appInfo),
                hidden = m?.hidden ?: false,
                favorite = m?.favorite ?: false,
                order = m?.orderIndex ?: Int.MAX_VALUE,
            )
        }.distinctBy { it.packageName }.sortedWith(compareBy({ it.order }, { it.label.lowercase() }))
        _apps.value = list
    }

    fun launch(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun recentPackages(): List<String> {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val end = System.currentTimeMillis()
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 86_400_000L, end)
        }.getOrNull().orEmpty()
        if (stats.isEmpty()) return emptyList()
        return stats.sortedByDescending { it.lastTimeUsed }.map { it.packageName }.distinct().take(16)
    }

    suspend fun update(packageName: String, transform: (AppMetaEntity) -> AppMetaEntity) {
        val current = db.appMeta().get(packageName) ?: AppMetaEntity(packageName, null, false, false, Int.MAX_VALUE, null)
        db.appMeta().upsert(transform(current))
        refresh()
    }

    private fun guessCategory(pkg: String, label: String, info: ApplicationInfo): String {
        val mapped = when (info.category) {
            ApplicationInfo.CATEGORY_GAME -> "GAME"
            ApplicationInfo.CATEGORY_AUDIO -> "AUDIO"
            ApplicationInfo.CATEGORY_VIDEO -> "VIDEO"
            ApplicationInfo.CATEGORY_IMAGE -> "IMAGE"
            ApplicationInfo.CATEGORY_SOCIAL -> "SOCIAL"
            ApplicationInfo.CATEGORY_NEWS -> "NEWS"
            ApplicationInfo.CATEGORY_MAPS -> "MAPS"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "PRODUCTIVITY"
            else -> null
        }
        if (mapped != null) return mapped
        val hay = "$pkg ${label.lowercase()}"
        val social = listOf("instagram", "facebook", "tiktok", "snapchat", "twitter", "whatsapp", "telegram", "discord", "reddit", "musically")
        val games = listOf("game", "roblox", "minecraft", "pubg", "clash", "supercell")
        val video = listOf("youtube", "netflix", "primevideo", "hotstar", "spotify")
        return when {
            social.any { it in hay } -> "SOCIAL"
            games.any { it in hay } -> "GAME"
            video.any { it in hay } -> "VIDEO"
            else -> "OTHER"
        }
    }

    fun isInstalled(packageName: String): Boolean = runCatching {
        pm.getPackageInfo(packageName, 0)
        true
    }.getOrDefault(false)

    fun myUser() = Process.myUserHandle()
}
