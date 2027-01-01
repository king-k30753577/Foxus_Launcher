package os.student.focus.core

enum class ContentKind { CHANNEL, VIDEO, SHORT, RECOMMENDATION, UNKNOWN, NAVIGATION }

data class ObservedContent(
    val kind: ContentKind,
    val channelId: String? = null,
    val videoId: String? = null,
    val playlistId: String? = null,
    val title: String? = null,
    val isShort: Boolean = false,
)

data class YoutubeWhitelist(
    val channels: Set<String> = emptySet(),
    val videos: Set<String> = emptySet(),
    val playlists: Set<String> = emptySet(),
)

enum class FilterAction { ALLOW, COVER }

object YoutubeFilter {
    fun evaluate(observed: ObservedContent, whitelist: YoutubeWhitelist): FilterAction {
        if (observed.kind == ContentKind.NAVIGATION && !observed.isShort) return FilterAction.ALLOW
        if (observed.isShort || observed.kind == ContentKind.SHORT) return FilterAction.COVER
        val video = observed.videoId?.trim()?.takeIf { it.isNotEmpty() }
        val channel = observed.channelId?.trim()?.takeIf { it.isNotEmpty() }
        val playlist = observed.playlistId?.trim()?.takeIf { it.isNotEmpty() }
        if (video != null && video in whitelist.videos) return FilterAction.ALLOW
        if (playlist != null && playlist in whitelist.playlists) return FilterAction.ALLOW
        if (channel != null && channel in whitelist.channels) return FilterAction.ALLOW
        return FilterAction.COVER
    }

    private val videoInUrl = Regex("""(?:v=|youtu\.be/|/shorts/|/embed/)([A-Za-z0-9_-]{11})""")
    private val channelInUrl = Regex("""/channel/(UC[A-Za-z0-9_-]{22})""")
    private val playlistInUrl = Regex("""[?&]list=([A-Za-z0-9_-]+)""")
    private val bareChannel = Regex("""\b(UC[A-Za-z0-9_-]{22})\b""")

    fun parseSignals(chunks: List<String>): ObservedContent {
        val text = chunks.joinToString("\n")
        val lower = text.lowercase()
        val video = videoInUrl.find(text)?.groupValues?.getOrNull(1)
        val channel = channelInUrl.find(text)?.groupValues?.getOrNull(1)
            ?: bareChannel.find(text)?.groupValues?.getOrNull(1)
        val playlist = playlistInUrl.find(text)?.groupValues?.getOrNull(1)
        val shorts = "/shorts/" in lower || Regex("""\bshorts\b""").containsMatchIn(lower)
        val watch = video != null || "watch" in lower
        val kind = when {
            shorts -> ContentKind.SHORT
            video != null -> ContentKind.VIDEO
            channel != null && !watch -> ContentKind.CHANNEL
            watch -> ContentKind.UNKNOWN
            lower.isBlank() -> ContentKind.UNKNOWN
            else -> ContentKind.NAVIGATION
        }
        return ObservedContent(
            kind = kind,
            channelId = channel,
            videoId = video,
            playlistId = playlist,
            title = chunks.firstOrNull { it.length in 8..140 },
            isShort = shorts,
        )
    }
}
