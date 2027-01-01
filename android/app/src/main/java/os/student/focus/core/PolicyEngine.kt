package os.student.focus.core

data class ActivePolicy(
    val focusActive: Boolean,
    val scheduleActive: Boolean,
    val blockedPackages: Set<String>,
    val allowedPackages: Set<String>,
    val blockedCategories: Set<String>,
    val strictSettings: Boolean,
)

data class BlockDecision(val block: Boolean, val reason: String)

object PolicyEngine {
    const val OUR_PACKAGE = "os.student.focus"

    val ESSENTIALS: Set<String> = setOf(
        OUR_PACKAGE,
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.phone",
        "com.android.emergency",
        "com.android.server.telecom",
        "com.android.systemui",
        "com.android.incallui",
        "com.samsung.android.incallui",
        "com.google.android.apps.safetyhub",
    )

    fun categoryMatches(appCategory: String?, blocked: Set<String>): Boolean {
        if (appCategory.isNullOrBlank() || blocked.isEmpty()) return false
        if (appCategory in blocked) return true
        if ("ENTERTAINMENT" in blocked && (appCategory == "VIDEO" || appCategory == "AUDIO")) return true
        return false
    }

    fun decide(packageName: String, category: String?, policy: ActivePolicy): BlockDecision {
        if (packageName.isBlank()) return BlockDecision(false, "empty-package")
        if (packageName in ESSENTIALS) return BlockDecision(false, "essential")
        if (packageName == "com.android.settings" || packageName == "com.android.settings.intelligence") {
            return if (policy.strictSettings && (policy.focusActive || policy.scheduleActive)) {
                BlockDecision(true, "settings-restricted")
            } else {
                BlockDecision(false, "settings-open")
            }
        }
        if (packageName in policy.blockedPackages) {
            return BlockDecision(true, "package-block")
        }
        val contextual = policy.focusActive || policy.scheduleActive
        if (!contextual) return BlockDecision(false, "inactive")
        if (packageName in policy.allowedPackages) return BlockDecision(false, "allowlist")
        if (categoryMatches(category, policy.blockedCategories)) {
            return BlockDecision(true, if (policy.focusActive) "focus-category" else "schedule-category")
        }
        return BlockDecision(false, "allowed")
    }
}
