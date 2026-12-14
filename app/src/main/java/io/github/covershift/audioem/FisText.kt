package io.github.covershift.audioem

import java.text.Normalizer
import java.util.Locale

object FisText {
    fun normalize(value: String): String = Normalizer.normalize(
        value.replace("ß", "SS").replace("Æ", "AE").replace("æ", "AE")
            .replace("Œ", "OE").replace("œ", "OE"), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .uppercase(Locale.ROOT)
        .replace(Regex("[^A-Z0-9 &.,'!?+/-]"), " ")
        .replace(Regex("\\s+"), " ").trim()
    fun line(value: String): String = normalize(value).take(8)
    // Provisional offline rendering only; no vehicle transport.
    fun preview(connected: Boolean, playing: Boolean, artist: String?, title: String?): Pair<String,String> {
        if (!connected) return "" to ""
        if (!playing) return "CARPLAY" to ""
        val a = line(artist.orEmpty())
        val t = line(title.orEmpty())
        return if (a.isEmpty() && t.isEmpty()) "CARPLAY" to ""
        else (a.ifEmpty { "CARPLAY" }) to t
    }
}
