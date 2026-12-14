package io.github.covershift.audioem

import org.junit.Assert.assertEquals
import org.junit.Test

class CarPlayFormatterTest {
    private val f = CarPlayFormatter()
    private val now = 50_000L
    private val track = CarPlayTrack("Canción larguísima", "Niño Álvarez")
    private fun sample(mode: CarPlayMode = CarPlayMode.PLAYING, data: CarPlayTrack? = track,
                       time: Long = now) = CarPlaySample(mode, data, time)
    private fun text(a: String, b: String = "") = FisPreview.Text(FisPreviewLines(a,b))
    @Test fun unicodeAndWidth() {
        assertEquals(text("NINO ALV", "CANCION"), f.render(sample(), now))
    }
    @Test fun missingFields() {
        assertEquals(text("CARPLAY"), f.render(sample(data = null), now))
        assertEquals(text("CARPLAY", "DEMO"), f.render(sample(data = CarPlayTrack("Demo", null)), now))
    }
    @Test fun changesReplaceOldTrack() {
        assertEquals(text("GRUPO", "PISTA"), f.render(sample(data = CarPlayTrack("Pista", "Grupo")), now))
        assertEquals(text("CARPLAY"), f.render(sample(data = null), now))
    }
    @Test fun disconnectedClears() {
        assertEquals(text(""), f.render(sample(CarPlayMode.DISCONNECTED), now))
    }
    @Test fun pauseAndStop() {
        assertEquals(text("CARPLAY", "PAUSED"), f.render(sample(CarPlayMode.PAUSED), now))
        assertEquals(text("CARPLAY"), f.render(sample(CarPlayMode.STOPPED), now))
    }
    @Test fun staleFutureAndBoundary() {
        assertEquals(text("CARPLAY"), f.render(sample(time = now-15001), now))
        assertEquals(text("CARPLAY"), f.render(sample(time = now+1), now))
        assertEquals(text("NINO ALV", "CANCION"), f.render(sample(time = now-15000), now))
    }
    @Test fun yieldsAndUnavailable() {
        assertEquals(FisPreview.Yield, f.render(sample(), now, false, true))
        assertEquals(FisPreview.Unavailable, f.render(sample(), now, false))
    }
    @Test fun unsupportedAndVeryLong() {
        assertEquals(text("CARPLAY", "AAAAAAAA"), f.render(sample(data = CarPlayTrack("a".repeat(5000), "🎵")), now))
    }
}
