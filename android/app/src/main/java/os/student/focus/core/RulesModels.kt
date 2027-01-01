package os.student.focus.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

@Serializable
data class YoutubeRules(
    val channels: List<NamedId> = emptyList(),
    val videos: List<NamedId> = emptyList(),
    val playlists: List<NamedId> = emptyList(),
)

@Serializable
data class NamedId(val id: String, val label: String = "")

@Serializable
data class StudySchedule(
    val id: String,
    val days: List<Int> = listOf(1, 2, 3, 4, 5),
    val start: String = "18:00",
    val end: String = "21:00",
    val profile: String = "study",
)

@Serializable
data class FocusProfile(
    val id: String,
    val blockedCategories: List<String> = listOf("GAME", "SOCIAL", "VIDEO"),
    val blockedPackages: List<String> = emptyList(),
    val allowedPackages: List<String> = emptyList(),
)

@Serializable
data class StudentRules(
    val version: Int = 1,
    val blockedPackages: List<String> = emptyList(),
    val allowedPackages: List<String> = emptyList(),
    val blockedDomains: List<String> = emptyList(),
    val blockedCategories: List<String> = emptyList(),
    val youtube: YoutubeRules = YoutubeRules(),
    val schedules: List<StudySchedule> = emptyList(),
    val focusProfiles: List<FocusProfile> = emptyList(),
)

data class ApplyResult(val ok: Boolean, val rules: StudentRules, val error: String?)

object RulesCodec {
    val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun parse(text: String): Result<StudentRules> = runCatching {
        val rules = json.decodeFromString<StudentRules>(text)
        validate(rules).getOrThrow()
        rules
    }

    fun validate(rules: StudentRules): Result<Unit> {
        if (rules.version != 1) return Result.failure(IllegalArgumentException("Unsupported rules version ${rules.version}"))
        val ids = rules.focusProfiles.map { it.id }
        if (ids.size != ids.toSet().size) return Result.failure(IllegalArgumentException("Duplicate focus profile id"))
        rules.schedules.forEach { schedule ->
            if (schedule.days.any { it !in 1..7 }) {
                return Result.failure(IllegalArgumentException("Schedule ${schedule.id} has a day outside 1..7"))
            }
            parseTime(schedule.start) ?: return Result.failure(IllegalArgumentException("Bad start time in ${schedule.id}"))
            parseTime(schedule.end) ?: return Result.failure(IllegalArgumentException("Bad end time in ${schedule.id}"))
        }
        return Result.success(Unit)
    }

    fun parseTime(value: String): LocalTime? = runCatching { LocalTime.parse(value) }.getOrNull()

    fun whitelist(rules: StudentRules) = YoutubeWhitelist(
        channels = rules.youtube.channels.map { it.id }.toSet(),
        videos = rules.youtube.videos.map { it.id }.toSet(),
        playlists = rules.youtube.playlists.map { it.id }.toSet(),
    )

    fun profile(rules: StudentRules, id: String): FocusProfile? = rules.focusProfiles.firstOrNull { it.id == id }

    fun scheduleActive(rules: StudentRules, now: ZonedDateTime): StudySchedule? {
        val day = when (now.dayOfWeek) {
            DayOfWeek.MONDAY -> 1
            DayOfWeek.TUESDAY -> 2
            DayOfWeek.WEDNESDAY -> 3
            DayOfWeek.THURSDAY -> 4
            DayOfWeek.FRIDAY -> 5
            DayOfWeek.SATURDAY -> 6
            DayOfWeek.SUNDAY -> 7
        }
        val time = now.toLocalTime()
        return rules.schedules.firstOrNull { schedule ->
            if (day !in schedule.days) return@firstOrNull false
            val start = parseTime(schedule.start) ?: return@firstOrNull false
            val end = parseTime(schedule.end) ?: return@firstOrNull false
            if (start == end) return@firstOrNull false
            if (start < end) time >= start && time < end else time >= start || time < end
        }
    }

    fun domainHit(text: String, domains: List<String>): String? {
        val lower = text.lowercase()
        return domains.firstOrNull { domain ->
            val d = domain.trim().lowercase().removePrefix("www.")
            d.isNotEmpty() && (lower.contains("://$d") || lower.contains("://www.$d") || lower.contains(" $d/") || lower.contains(" $d"))
        }
    }
}

object RulesStore {
    private const val ACTIVE = "active.json"
    private const val BACKUP = "active.prev.json"

    fun load(dir: File): StudentRules {
        val file = File(dir, ACTIVE)
        if (!file.exists()) return StudentRules()
        return RulesCodec.parse(file.readText()).getOrElse { StudentRules() }
    }

    fun apply(dir: File, text: String): ApplyResult {
        dir.mkdirs()
        val parsed = RulesCodec.parse(text)
        val current = load(dir)
        val value = parsed.getOrElse {
            return ApplyResult(false, current, it.message ?: "invalid rules")
        }
        val active = File(dir, ACTIVE)
        if (active.exists()) {
            active.copyTo(File(dir, BACKUP), overwrite = true)
        }
        val tmp = File(dir, "$ACTIVE.tmp")
        tmp.writeText(RulesCodec.json.encodeToString(StudentRules.serializer(), value))
        if (!tmp.renameTo(active)) {
            active.writeText(tmp.readText())
            tmp.delete()
        }
        return ApplyResult(true, value, null)
    }
}
