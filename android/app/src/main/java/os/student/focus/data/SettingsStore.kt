package os.student.focus.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import os.student.focus.core.SessionSnapshot

val Context.settingsDataStore by preferencesDataStore(name = "settings")

data class ShieldConfig(
    val style: String = "MATTE",
    val opacity: Float = 1f,
    val scale: Float = 1f,
    val offsetX: Int = 0,
    val offsetY: Int = 0,
    val rounded: Boolean = true,
    val coverage: String = "VIDEO",
)

data class GestureMap(
    val swipeUp: String = "drawer",
    val swipeDown: String = "dashboard",
    val swipeLeft: String = "next",
    val swipeRight: String = "prev",
    val doubleTap: String = "focus",
    val longPress: String = "edit",
    val pinch: String = "overview",
)

class SettingsStore(private val context: Context) {
    private val ds = context.settingsDataStore

    val themeId: Flow<String> = ds.data.map { it[Keys.theme] ?: "matte-graphite" }
    val layoutJson: Flow<String> = ds.data.map { it[Keys.layout].orEmpty() }
    val gestures: Flow<GestureMap> = ds.data.map { prefs ->
        GestureMap(
            swipeUp = prefs[Keys.swipeUp] ?: "drawer",
            swipeDown = prefs[Keys.swipeDown] ?: "dashboard",
            swipeLeft = prefs[Keys.swipeLeft] ?: "next",
            swipeRight = prefs[Keys.swipeRight] ?: "prev",
            doubleTap = prefs[Keys.doubleTap] ?: "focus",
            longPress = prefs[Keys.longPress] ?: "edit",
            pinch = prefs[Keys.pinch] ?: "overview",
        )
    }
    val filterYoutubeAlways: Flow<Boolean> = ds.data.map { it[Keys.filterYt] ?: false }
    val strictSettings: Flow<Boolean> = ds.data.map { it[Keys.strictSettings] ?: false }
    val managedWanted: Flow<Boolean> = ds.data.map { it[Keys.managed] ?: false }
    val webSearch: Flow<Boolean> = ds.data.map { it[Keys.webSearch] ?: false }
    val dailyGoalMin: Flow<Int> = ds.data.map { it[Keys.goal] ?: 120 }
    val examWallMs: Flow<Long> = ds.data.map { it[Keys.exam] ?: 0L }
    val breakMin: Flow<Int> = ds.data.map { it[Keys.breakMin] ?: 5 }
    val currentTask: Flow<String> = ds.data.map { it[Keys.currentTask] ?: "" }
    val shield: Flow<ShieldConfig> = ds.data.map { prefs ->
        ShieldConfig(
            style = prefs[Keys.shieldStyle] ?: "MATTE",
            opacity = (prefs[Keys.shieldOpacity] ?: 100) / 100f,
            scale = (prefs[Keys.shieldScale] ?: 100) / 100f,
            offsetX = prefs[Keys.shieldX] ?: 0,
            offsetY = prefs[Keys.shieldY] ?: 0,
            rounded = prefs[Keys.shieldRound] ?: true,
            coverage = prefs[Keys.shieldCoverage] ?: "VIDEO",
        )
    }

    suspend fun setTheme(id: String) = ds.edit { it[Keys.theme] = id }
    suspend fun setLayout(json: String) = ds.edit { it[Keys.layout] = json }
    suspend fun setGesture(which: String, action: String) = ds.edit {
        when (which) {
            "up" -> it[Keys.swipeUp] = action
            "down" -> it[Keys.swipeDown] = action
            "left" -> it[Keys.swipeLeft] = action
            "right" -> it[Keys.swipeRight] = action
            "double" -> it[Keys.doubleTap] = action
            "long" -> it[Keys.longPress] = action
            "pinch" -> it[Keys.pinch] = action
        }
    }
    suspend fun setFilterYoutubeAlways(v: Boolean) = ds.edit { it[Keys.filterYt] = v }
    suspend fun setStrictSettings(v: Boolean) = ds.edit { it[Keys.strictSettings] = v }
    suspend fun setManaged(v: Boolean) = ds.edit { it[Keys.managed] = v }
    suspend fun setWebSearch(v: Boolean) = ds.edit { it[Keys.webSearch] = v }
    suspend fun setGoal(min: Int) = ds.edit { it[Keys.goal] = min.coerceIn(15, 720) }
    suspend fun setExam(ms: Long) = ds.edit { it[Keys.exam] = ms }
    suspend fun setBreak(min: Int) = ds.edit { it[Keys.breakMin] = min.coerceIn(0, 30) }
    suspend fun setCurrentTask(title: String) = ds.edit { it[Keys.currentTask] = title }
    suspend fun setShield(config: ShieldConfig) = ds.edit {
        it[Keys.shieldStyle] = config.style
        it[Keys.shieldOpacity] = (config.opacity * 100).toInt().coerceIn(40, 100)
        it[Keys.shieldScale] = (config.scale * 100).toInt().coerceIn(70, 130)
        it[Keys.shieldX] = config.offsetX
        it[Keys.shieldY] = config.offsetY
        it[Keys.shieldRound] = config.rounded
        it[Keys.shieldCoverage] = config.coverage
    }

    suspend fun writeSession(snap: SessionSnapshot?) {
        val file = java.io.File(context.filesDir, "session_public.json")
        if (snap == null || !snap.active) {
            file.writeText("")
            ds.edit { it.remove(Keys.session) }
            return
        }
        val payload = listOf(
            snap.id,
            snap.durationMs.toString(),
            snap.startedWallMs.toString(),
            snap.endsWallMs.toString(),
            snap.startedElapsedMs.toString(),
            snap.bootCount.toString(),
            snap.profileId,
            "1",
        ).joinToString("|")
        file.writeText(payload)
        ds.edit { it[Keys.session] = payload }
    }

    fun readSession(): SessionSnapshot? {
        val raw = runCatching { java.io.File(context.filesDir, "session_public.json").readText() }.getOrNull()
            ?.takeIf { it.contains("|") } ?: return null
        val p = raw.split("|")
        if (p.size < 8) return null
        return runCatching {
            SessionSnapshot(
                id = p[0],
                durationMs = p[1].toLong(),
                startedWallMs = p[2].toLong(),
                endsWallMs = p[3].toLong(),
                startedElapsedMs = p[4].toLong(),
                bootCount = p[5].toInt(),
                profileId = p[6],
                active = p[7] == "1",
            )
        }.getOrNull()
    }

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val layout = stringPreferencesKey("layout")
        val swipeUp = stringPreferencesKey("g_up")
        val swipeDown = stringPreferencesKey("g_down")
        val swipeLeft = stringPreferencesKey("g_left")
        val swipeRight = stringPreferencesKey("g_right")
        val doubleTap = stringPreferencesKey("g_double")
        val longPress = stringPreferencesKey("g_long")
        val pinch = stringPreferencesKey("g_pinch")
        val filterYt = booleanPreferencesKey("filter_yt")
        val strictSettings = booleanPreferencesKey("strict_settings")
        val managed = booleanPreferencesKey("managed")
        val webSearch = booleanPreferencesKey("web_search")
        val goal = intPreferencesKey("goal")
        val exam = longPreferencesKey("exam")
        val breakMin = intPreferencesKey("break")
        val currentTask = stringPreferencesKey("current_task")
        val shieldStyle = stringPreferencesKey("sh_style")
        val shieldOpacity = intPreferencesKey("sh_op")
        val shieldScale = intPreferencesKey("sh_sc")
        val shieldX = intPreferencesKey("sh_x")
        val shieldY = intPreferencesKey("sh_y")
        val shieldRound = booleanPreferencesKey("sh_round")
        val shieldCoverage = stringPreferencesKey("sh_cov")
        val session = stringPreferencesKey("session")
    }
}
