package io.github.covershift.audioem
import org.junit.Assert.*
import org.junit.Test

class FisConnectionStateTest {
    @Test fun candidatePropertyNotRealConnection() {
        FisConnectionState.begin()
        FisConnectionState.property("carplay_wireless")
        assertEquals(FisConnectionEstimate.CANDIDATE_CONNECTED, FisConnectionState.snapshot().estimate)
        FisConnectionState.property("")
        assertEquals(FisConnectionEstimate.CANDIDATE_DISCONNECTED, FisConnectionState.snapshot().estimate)
        FisConnectionState.end("Fin")
    }
    @Test fun noAssumedNumericAndEmptyInitialState() {
        FisConnectionState.begin()
        FisConnectionState.property("")
        assertEquals(FisConnectionEstimate.UNKNOWN, FisConnectionState.snapshot().estimate)
        FisConnectionState.property("1")
        assertEquals(FisConnectionEstimate.UNKNOWN, FisConnectionState.snapshot().estimate)
        FisConnectionState.end("Fin")
    }
    @Test fun broadcastsAndAudioAreDistinct() {
        FisConnectionState.begin()
        FisConnectionState.broadcast("CONNECTED","carplay_wireless")
        assertEquals(FisConnectionEstimate.CONNECTED_EVENT,FisConnectionState.snapshot().estimate)
        FisConnectionState.broadcast("MAIN_AUDIO_STOP","carplay_wireless")
        assertEquals(FisConnectionEstimate.CONNECTED_EVENT,FisConnectionState.snapshot().estimate)
        FisConnectionState.broadcast("DISCONNECT",null)
        assertEquals(FisConnectionEstimate.DISCONNECTED_EVENT,FisConnectionState.snapshot().estimate)
        FisConnectionState.end("Fin")
    }
}
