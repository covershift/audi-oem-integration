package io.github.covershift.audioem

object InterfaceRules {
    // Manifest visibility is not proof that an interface is callable.
    fun classify(enabled: Boolean, exported: Boolean, hasPermission: Boolean): String = when {
        !enabled -> "DISABLED"
        !exported -> "NOT_EXPORTED"
        !hasPermission -> "PERMISSION_REQUIRED"
        else -> "CANDIDATE_ONLY"
    }
    fun safeName(value: String?): String {
        if (value.isNullOrBlank()) return "-"
        return value.take(160).map { if (it.isLetterOrDigit() || it in "._$;:-") it else '?' }.joinToString("")
    }
}
