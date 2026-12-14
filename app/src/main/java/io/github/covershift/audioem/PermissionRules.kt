package io.github.covershift.audioem

object PermissionRules {
    // Android PermissionInfo protection base mask is 0xF; upper bits are protection flags.
    fun baseName(level: Int): String = when (level and 0xF) {
        0 -> "NORMAL"
        1 -> "DANGEROUS"
        2 -> "SIGNATURE"
        3 -> "SIGNATURE_OR_SYSTEM"
        4 -> "INTERNAL"
        else -> "UNKNOWN"
    }
    fun flags(level: Int): Int = level and 0xF.inv()
    fun decision(ownerMatches: Boolean, level: Int, granted: Boolean): String = when {
        !ownerMatches -> "OWNER_MISMATCH"
        !granted -> "DENIED"
        level != 0 -> "NOT_PLAIN_NORMAL_REVIEW_REQUIRED"
        else -> "GRANTED_NORMAL_REVIEW_REQUIRED"
    }
}
