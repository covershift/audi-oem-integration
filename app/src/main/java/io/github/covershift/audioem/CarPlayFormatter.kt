package io.github.covershift.audioem

import java.text.Normalizer
import java.util.Locale

// A source boundary, not a vendor ABI. No vendor calls or CAN transport.
internal enum class CarPlayMode { DISCONNECTED, IDLE, PLAYING, PAUSED, STOPPED }
internal data class CarPlayTrack(val title: String?, val artist: String?)
internal data class CarPlaySample(
    val mode: CarPlayMode,
    val track: CarPlayTrack?,
    val observedAtMs: Long
)
internal fun interface CarPlaySource {
    fun snapshot(): CarPlaySample
}
internal data class FisPreviewLines(val top: String, val bottom: String)
internal sealed interface FisPreview {
    data class Text(val value: FisPreviewLines) : FisPreview
    data object Yield : FisPreview
    data object Unavailable : FisPreview
}
internal class CarPlayFormatter(
    private val width: Int = 8,
    private val staleMs: Long = 15_000
) {
    init { require(width in 1..32); require(staleMs in 1..300_000) }
    private fun line(value: String?): String {
        // Bound input before normalization; conservative ASCII, provisional width.
        val decomposed = Normalizer.normalize(value.orEmpty().take(512), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{M}+"), "")
            .uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z0-9 .,'!?&+/-]"), " ")
            .replace(Regex(" +"), " ").trim().take(width).trimEnd()
    }
    fun render(sample: CarPlaySample, nowMs: Long, transportAvailable: Boolean = true,
               oemWarning: Boolean = false): FisPreview {
        if (oemWarning) return FisPreview.Yield
        if (!transportAvailable) return FisPreview.Unavailable
        fun text(a: String, b: String = "") = FisPreview.Text(FisPreviewLines(line(a), line(b)))
        if (sample.mode == CarPlayMode.DISCONNECTED) return text("")
        val fresh = sample.observedAtMs >= 0 && nowMs >= sample.observedAtMs &&
            nowMs - sample.observedAtMs <= staleMs
        if (!fresh) return text("CARPLAY")
        return when (sample.mode) {
            CarPlayMode.PLAYING -> {
                val artist = line(sample.track?.artist)
                val title = line(sample.track?.title)
                if (artist.isEmpty() && title.isEmpty()) text("CARPLAY")
                else text(artist.ifEmpty { "CARPLAY" }, title)
            }
            CarPlayMode.PAUSED -> text("CARPLAY", "PAUSED")
            CarPlayMode.IDLE, CarPlayMode.STOPPED -> text("CARPLAY")
            CarPlayMode.DISCONNECTED -> text("")
        }
    }
}
