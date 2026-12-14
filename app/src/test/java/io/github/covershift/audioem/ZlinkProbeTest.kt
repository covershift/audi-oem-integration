package io.github.covershift.audioem

import org.junit.Assert.assertEquals
import org.junit.Test

class ZlinkProbeTest {
    @Test fun allowlistedSignals() {
        assertEquals("CONNECTED", ZlinkProbe.status("CONNECTED"))
        assertEquals("MAIN_AUDIO_STOP", ZlinkProbe.status("MAIN_AUDIO_STOP"))
        assertEquals("OTHER", ZlinkProbe.status("private extra"))
        assertEquals("OTHER", ZlinkProbe.status(null))
    }
    @Test fun modesAreBounded() {
        assertEquals("carplay_wireless", ZlinkProbe.mode("carplay_wireless"))
        assertEquals("carplay_wired", ZlinkProbe.mode("carplay_wired"))
        assertEquals("UNKNOWN", ZlinkProbe.mode(null))
        assertEquals("OTHER", ZlinkProbe.mode("private extra"))
    }
}
