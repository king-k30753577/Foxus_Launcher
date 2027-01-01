package os.student.focus.blocking

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import os.student.focus.core.ActivePolicy
import os.student.focus.core.BlockDecision
import os.student.focus.core.PolicyEngine
import os.student.focus.core.RulesCodec
import os.student.focus.core.StudentRules
import os.student.focus.data.BlockEventEntity
import os.student.focus.data.FocusDatabase
import os.student.focus.data.SettingsStore
import os.student.focus.focus.FocusSessionManager
import java.io.File
import java.time.ZonedDateTime

class AppBlockManager(
    private val context: Context,
    private val db: FocusDatabase,
    private val settings: SettingsStore,
    private val sessions: FocusSessionManager,
) {
    private val dir = File(context.filesDir, "rules")
    private val _rules = MutableStateFlow(StudentRules())
    val rules: StateFlow<StudentRules> = _rules
    @Volatile var strictSettings: Boolean = false

    fun load() {
        if (!File(dir, "active.json").exists()) {
            val asset = runCatching {
                context.assets.open("rules/student-rules.example.json").bufferedReader().readText()
            }.getOrNull()
            if (asset != null) {
                RulesStoreApply(dir, asset)
            }
        }
        _rules.value = os.student.focus.core.RulesStore.load(dir)
    }

    fun applyJson(text: String) = os.student.focus.core.RulesStore.apply(dir, text).also {
        if (it.ok) _rules.value = it.rules
    }

    fun exportJson(): String = RulesCodec.json.encodeToString(StudentRules.serializer(), _rules.value)

    fun update(rules: StudentRules) {
        applyJson(RulesCodec.json.encodeToString(StudentRules.serializer(), rules))
    }

    fun policy(): ActivePolicy {
        val rules = _rules.value
        val focus = sessions.status.value.active
        val schedule = RulesCodec.scheduleActive(rules, ZonedDateTime.now())
        val profile = sessions.snapshot.value?.let { RulesCodec.profile(rules, it.profileId) }
            ?: schedule?.let { RulesCodec.profile(rules, it.profile) }
            ?: rules.focusProfiles.firstOrNull()
        val categories = buildSet {
            addAll(rules.blockedCategories)
            if (focus || schedule != null) profile?.blockedCategories?.let { addAll(it) }
        }
        val blocked = buildSet {
            addAll(rules.blockedPackages)
            if (focus || schedule != null) profile?.blockedPackages?.let { addAll(it) }
        }
        val allowed = buildSet {
            addAll(rules.allowedPackages)
            profile?.allowedPackages?.let { addAll(it) }
        }
        return ActivePolicy(
            focusActive = focus,
            scheduleActive = schedule != null,
            blockedPackages = blocked,
            allowedPackages = allowed,
            blockedCategories = categories,
            strictSettings = strictSettings,
        )
    }

    fun evaluate(packageName: String, category: String?): BlockDecision =
        PolicyEngine.decide(packageName, category, policy())

    suspend fun record(packageName: String, reason: String) {
        db.blocks().insert(
            BlockEventEntity(packageName = packageName, atWallMs = System.currentTimeMillis(), reason = reason),
        )
    }

    private fun RulesStoreApply(dir: File, asset: String) {
        os.student.focus.core.RulesStore.apply(dir, asset)
    }
}
