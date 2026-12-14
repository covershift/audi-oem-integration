package io.github.covershift.audioem

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionRulesTest {
    @Test fun protectionTypeAndFlags() {
        assertEquals("NORMAL", PermissionRules.baseName(0))
        assertEquals("DANGEROUS", PermissionRules.baseName(1))
        assertEquals("SIGNATURE", PermissionRules.baseName(0x12))
        assertEquals("SIGNATURE_OR_SYSTEM", PermissionRules.baseName(3))
        assertEquals("INTERNAL", PermissionRules.baseName(4))
        assertEquals("UNKNOWN", PermissionRules.baseName(15))
        assertEquals(0x10, PermissionRules.flags(0x12))
    }
    @Test fun noPermissionAssumptions() {
        assertEquals("OWNER_MISMATCH", PermissionRules.decision(false,0,true))
        assertEquals("DENIED", PermissionRules.decision(true,0,false))
        assertEquals("NOT_PLAIN_NORMAL_REVIEW_REQUIRED", PermissionRules.decision(true,0x10,true))
        assertEquals("NOT_PLAIN_NORMAL_REVIEW_REQUIRED", PermissionRules.decision(true,2,true))
        assertEquals("GRANTED_NORMAL_REVIEW_REQUIRED", PermissionRules.decision(true,0,true))
    }
}
