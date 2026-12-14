package io.github.covershift.audioem

// Untrusted diagnostic input. Only the latest allowlisted values stay in memory.
internal enum class ZlinkLogField { TITLE, ARTIST, ALBUM }
internal data class ZlinkLogEvent(val epochMs: Long, val field: ZlinkLogField?, val value: String?)
internal object ZlinkLogParser {
    private val envelope = Regex("""^(\d{9,12})\.(\d{3,9})\s+\d+\s+\d+\s+[VDIWEAF]\s+btopt\s*:\s*(.*)$""")
    private val fieldPattern = Regex("""^(MediaItemTitle|MediaItemArtist|MediaItemAlbumTitle):[ \t]*(.*)$""")
    fun parse(line: String): ZlinkLogEvent? {
        if (line.length > 8192) return null
        val m = envelope.matchEntire(line.trimEnd('\r')) ?: return null
        val seconds = m.groupValues[1].toLongOrNull() ?: return null
        val milliseconds = m.groupValues[2].take(3).toLongOrNull() ?: return null
        val epoch = seconds * 1000L + milliseconds
        val field = fieldPattern.matchEntire(m.groupValues[3]) ?: return ZlinkLogEvent(epoch, null, null)
        val key = when (field.groupValues[1]) {
            "MediaItemTitle" -> ZlinkLogField.TITLE
            "MediaItemArtist" -> ZlinkLogField.ARTIST
            "MediaItemAlbumTitle" -> ZlinkLogField.ALBUM
            else -> return null
        }
        val cleaned = field.groupValues[2].filterNot { it.isISOControl() }.take(256).trim()
        return ZlinkLogEvent(epoch, key, cleaned.takeIf { it.isNotBlank() && it != "(null)" })
    }
}
internal enum class ZlinkLogPhase { IDLE, ACTIVE, TIMEOUT, STOPPED, ENDED, ERROR }
internal data class ZlinkLogSnapshot(
    val id: Long = 0L, val phase: ZlinkLogPhase = ZlinkLogPhase.IDLE,
    val granted: Boolean? = null, val startEpoch: Long = 0L,
    val tagEvents: Int = 0, val fieldEvents: Int = 0,
    val title: String? = null, val artist: String? = null, val album: String? = null
)
internal object ZlinkLogState {
    @Volatile private var current = ZlinkLogSnapshot()
    private var nextId = 0L
    fun snapshot(): ZlinkLogSnapshot = current
    @Synchronized fun begin(granted: Boolean, now: Long): Long {
        nextId += 1
        current = ZlinkLogSnapshot(id = nextId, phase = ZlinkLogPhase.ACTIVE, granted = granted, startEpoch = now)
        return nextId
    }
    @Synchronized fun accept(id: Long, event: ZlinkLogEvent) {
        val s = current
        if (s.id != id || s.phase != ZlinkLogPhase.ACTIVE || event.epochMs < s.startEpoch) return
        var next = s.copy(tagEvents = (s.tagEvents + 1).coerceAtMost(99999))
        val field = event.field
        if (field != null) {
            next = next.copy(fieldEvents = (s.fieldEvents + 1).coerceAtMost(99999))
            next = when (field) {
                ZlinkLogField.TITLE -> {
                    // Do not show the preceding artist/album with a changed title.
                    if (s.title != null && s.title != event.value)
                        next.copy(title = event.value, artist = null, album = null)
                    else next.copy(title = event.value)
                }
                ZlinkLogField.ARTIST -> next.copy(artist = event.value)
                ZlinkLogField.ALBUM -> next.copy(album = event.value)
            }
        }
        current = next
    }
    @Synchronized fun finish(id: Long, phase: ZlinkLogPhase) {
        val s = current
        if (s.id == id && s.phase == ZlinkLogPhase.ACTIVE && phase != ZlinkLogPhase.ACTIVE)
            current = s.copy(phase = phase)
    }
    @Synchronized fun clear() {
        if (current.phase != ZlinkLogPhase.ACTIVE) current = ZlinkLogSnapshot()
    }
}
