package io.github.covershift.audioem

import org.junit.Assert.*
import org.junit.Test

class BinderProbeRulesTest {
    @Test fun allPreconditionsRequired() {
        assertTrue(BinderProbeRules.vendorEligible(true,true,true,true,true,true,true))
        for (i in 0..6) {
            val a = BooleanArray(7) { true }
            a[i] = false
            assertFalse(BinderProbeRules.vendorEligible(a[0],a[1],a[2],a[3],a[4],a[5],a[6]))
        }
    }
    @Test fun descriptorDoesNotLeakArbitraryText() {
        assertEquals(BinderProbeRules.FIXTURE_DESCRIPTOR,BinderProbeRules.safeDescriptor(BinderProbeRules.FIXTURE_DESCRIPTOR))
        assertEquals("UNAVAILABLE_OR_REDACTED",BinderProbeRules.safeDescriptor(null))
        assertEquals("UNAVAILABLE_OR_REDACTED",BinderProbeRules.safeDescriptor("private text\n"))
        assertEquals("UNAVAILABLE_OR_REDACTED",BinderProbeRules.safeDescriptor("a".repeat(161)))
    }
}
