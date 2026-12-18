package io.github.covershift.audioem

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SilentWaveTest {
    @Test fun generatesThirtySecondsOfValidSilentPcm() {
        val wave = ByteArrayOutputStream()
        SilentWave.write(wave)
        val data = wave.toByteArray()
        val header = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals("RIFF", data.copyOfRange(0, 4).toString(Charsets.US_ASCII))
        assertEquals(data.size - 8, header.getInt(4))
        assertEquals(16000, header.getInt(24))
        assertEquals(960000, header.getInt(40))
        assertEquals(header.getInt(40) + 44, data.size)
        assertTrue((44 until data.size).all { data[it] == 0.toByte() })
    }
}
