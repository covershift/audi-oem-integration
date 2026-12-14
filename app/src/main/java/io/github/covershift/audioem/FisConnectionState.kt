package io.github.covershift.audioem

import java.util.Locale

/** Candidate property readings and untrusted broadcasts, for observation only. No transport. */
internal enum class FisConnectionEstimate { UNKNOWN, CONNECTED_EVENT, DISCONNECTED_EVENT, CANDIDATE_CONNECTED, CANDIDATE_DISCONNECTED }
internal enum class LinkValue { CARPLAY, NONE, EMPTY, OTHER, UNAVAILABLE }
internal data class FisConnectionSnapshot(
    val active: Boolean = false,
    val note: String = "Lista para iniciar",
    val property: String = "NO LEIDO",
    val classification: LinkValue = LinkValue.UNAVAILABLE,
    val estimate: FisConnectionEstimate = FisConnectionEstimate.UNKNOWN,
    val signal: String = "NONE", val mode: String = "UNKNOWN",
    val broadcasts: Int = 0, val propertyChanges: Int = 0,
    val transitions: List<String> = emptyList()
)
internal object FisLinkType {
    fun clean(value: String?): String = when {
        value == null -> "NO DISPONIBLE"
        value.isBlank() -> "(VACIO)"
        value.length <= 40 && value.all { it.isLetterOrDigit() || it in "._- " } -> value
        else -> "(OTRO VALOR)"
    }
    fun classify(value: String?): LinkValue {
        if (value == null) return LinkValue.UNAVAILABLE
        val v = value.trim().lowercase(Locale.ROOT)
        return when (v) {
            "" -> LinkValue.EMPTY
            "carplay", "carplay_wired", "carplay_wireless", "apple_carplay" -> LinkValue.CARPLAY
            "none", "disconnected", "not_connected" -> LinkValue.NONE
            else -> LinkValue.OTHER // Never guess numeric mappings.
        }
    }
}
internal object FisConnectionState {
    @Volatile private var current = FisConnectionSnapshot()
    fun snapshot() = current
    @Synchronized fun begin() {
        current = FisConnectionSnapshot(active = true, note = "Observando en segundo plano")
    }
    private fun append(s: FisConnectionSnapshot, line: String) =
        (s.transitions + line).takeLast(10)
    @Synchronized fun property(value: String?) {
        val s = current
        if (!s.active) return
        val label = FisLinkType.clean(value)
        val kind = FisLinkType.classify(value)
        if (s.property == label && s.classification == kind) return
        // A property can represent the last selected mode, not connection.
        // Treat a fresh property transition only as a candidate until physically validated.
        val estimate = when (kind) {
            LinkValue.CARPLAY -> FisConnectionEstimate.CANDIDATE_CONNECTED
            LinkValue.NONE -> FisConnectionEstimate.CANDIDATE_DISCONNECTED
            LinkValue.EMPTY -> if (s.classification == LinkValue.CARPLAY)
                FisConnectionEstimate.CANDIDATE_DISCONNECTED else FisConnectionEstimate.UNKNOWN
            else -> FisConnectionEstimate.UNKNOWN
        }
        current = s.copy(property = label, classification = kind, estimate = estimate,
            propertyChanges = (s.propertyChanges + 1).coerceAtMost(9999),
            transitions = append(s, "Propiedad: " + label))
    }
    @Synchronized fun broadcast(rawStatus: String?, rawMode: String?) {
        val s = current
        if (!s.active) return
        val signal = ZlinkProbe.status(rawStatus)
        val mode = ZlinkProbe.mode(rawMode)
        val estimate = when {
            signal == "DISCONNECT" -> FisConnectionEstimate.DISCONNECTED_EVENT
            signal == "CONNECTED" && (mode == "carplay_wired" || mode == "carplay_wireless" ||
                (mode == "UNKNOWN" && s.classification == LinkValue.CARPLAY)) ->
                FisConnectionEstimate.CONNECTED_EVENT
            signal == "CONNECTED" -> FisConnectionEstimate.UNKNOWN
            else -> s.estimate // Audio start/stop is not connection/disconnection.
        }
        current = s.copy(signal = signal, mode = mode, estimate = estimate,
            broadcasts = (s.broadcasts + 1).coerceAtMost(9999),
            transitions = append(s, "Evento: " + signal + " / " + mode))
    }
    @Synchronized fun end(note: String) { current = current.copy(active = false, note = note) }
}
