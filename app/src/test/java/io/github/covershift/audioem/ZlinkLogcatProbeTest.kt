package io.github.covershift.audioem

import org.junit.Assert.*
import org.junit.Test

class ZlinkLogcatProbeTest {
    private val now = 1700000000123L
    private fun line(field: String, value: String) =
        "1700000000.123   123  456 D btopt  : $field: $value"
    private fun event(field: String, value: String) = ZlinkLogParser.parse(line(field, value))!!

    @Test fun strictAllowlistAndEpoch() {
        val title = event("MediaItemTitle", "Pista de prueba")
        assertEquals(now, title.epochMs)
        assertEquals(ZlinkLogField.TITLE, title.field)
        assertEquals("Pista de prueba", title.value)
        assertEquals(ZlinkLogField.ARTIST, event("MediaItemArtist", "Artista").field)
        assertEquals(ZlinkLogField.ALBUM, event("MediaItemAlbumTitle", "Álbum").field)
        assertNull(ZlinkLogParser.parse(line("MediaItemTitle", "x").replace("btopt", "Other")))
        assertNull(ZlinkLogParser.parse("MediaItemTitle: Inyectado"))
        val unrelated = event("OtherPrivateField", "No retener")
        assertNull(unrelated.field)
        assertNull(unrelated.value)
    }
    @Test fun nativeFileFieldsAndRootState() {
        val file = ZlinkLogParser.parseFile("AUDIOEM_FILE_LINE:[12-13 22:36:05.123]MediaItemTitle: Pista", now)!!
        assertEquals(ZlinkLogField.TITLE, file.field)
        assertEquals(ZlinkLogOrigin.FILE, file.origin)
        assertEquals("Pista", file.value)
        assertNull(ZlinkLogParser.parseFile("AUDIOEM_FILE_LINE:[12-13 22:36:05.123]Secret: x", now))
        assertNull(ZlinkLogParser.parseFile("AUDIOEM_FILE_LINE:MediaItemTitle: x", now))
        val id = ZlinkLogState.begin(false, now)
        ZlinkLogState.rootMarker(id, "AUDIOEM_ROOT:GRANTED")
        ZlinkLogState.rootMarker(id, "AUDIOEM_FILE:FOUND")
        ZlinkLogState.accept(id, file)
        assertEquals(ZlinkRootStatus.GRANTED, ZlinkLogState.snapshot().root)
        assertEquals("FOUND", ZlinkLogState.snapshot().fileStatus)
        assertEquals(1, ZlinkLogState.snapshot().fileEvents)
        assertEquals(0, ZlinkLogState.snapshot().tagEvents)
        ZlinkLogState.finish(id, ZlinkLogPhase.STOPPED)
        ZlinkLogState.clear()
    }
    @Test fun sanitizesAndBoundsFields() {
        assertEquals(256, event("MediaItemTitle", "A".repeat(300)).value!!.length)
        assertEquals("A B", event("MediaItemTitle", "A\u0000 B").value)
        assertNull(event("MediaItemArtist", "(null)").value)
        assertNull(ZlinkLogParser.parse(line("MediaItemTitle", "A".repeat(9000))))
    }
    @Test fun freshSessionAndTrackChangeNeverRetainOldArtist() {
        val id = ZlinkLogState.begin(false, now)
        ZlinkLogState.accept(id, event("MediaItemTitle", "Viejo").copy(epochMs = now - 1))
        assertEquals(0, ZlinkLogState.snapshot().tagEvents)
        ZlinkLogState.accept(id, event("MediaItemTitle", "Uno"))
        ZlinkLogState.accept(id, event("MediaItemArtist", "Artista uno"))
        ZlinkLogState.accept(id, event("MediaItemAlbumTitle", "Álbum uno"))
        assertEquals("Artista uno", ZlinkLogState.snapshot().artist)
        ZlinkLogState.accept(id, event("MediaItemTitle", "Dos"))
        assertEquals("Dos", ZlinkLogState.snapshot().title)
        assertNull(ZlinkLogState.snapshot().artist)
        assertNull(ZlinkLogState.snapshot().album)
        ZlinkLogState.finish(id, ZlinkLogPhase.STOPPED)
        ZlinkLogState.accept(id, event("MediaItemArtist", "Ignorar"))
        assertNull(ZlinkLogState.snapshot().artist)
        val next = ZlinkLogState.begin(true, now)
        ZlinkLogState.accept(id, event("MediaItemTitle", "Antiguo"))
        assertNull(ZlinkLogState.snapshot().title)
        assertTrue(next != id)
        ZlinkLogState.finish(next, ZlinkLogPhase.TIMEOUT)
        ZlinkLogState.clear()
        assertEquals(ZlinkLogPhase.IDLE, ZlinkLogState.snapshot().phase)
    }
}
