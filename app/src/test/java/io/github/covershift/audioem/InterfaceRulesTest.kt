package io.github.covershift.audioem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InterfaceRulesTest {
    @Test fun exportedAndPermissionAreOnlyCandidates() {
        assertEquals("DISABLED", InterfaceRules.classify(false,true,true))
        assertEquals("NOT_EXPORTED", InterfaceRules.classify(true,false,true))
        assertEquals("PERMISSION_REQUIRED", InterfaceRules.classify(true,true,false))
        assertEquals("CANDIDATE_ONLY", InterfaceRules.classify(true,true,true))
    }
    @Test fun technicalNamesBounded() {
        assertEquals("-", InterfaceRules.safeName(null))
        assertEquals("com.qf.Service", InterfaceRules.safeName("com.qf.Service"))
        assertEquals("line?break", InterfaceRules.safeName("line\nbreak"))
        assertTrue(InterfaceRules.safeName("x".repeat(300)).length <= 160)
    }
}
