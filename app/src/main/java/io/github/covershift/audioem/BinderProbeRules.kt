package io.github.covershift.audioem

object BinderProbeRules {
    const val FIXTURE_DESCRIPTOR = "io.github.covershift.audioem.fixture.IMetadataProbe"
    const val TIMEOUT_MS = 6000L
    fun vendorEligible(confirmed: Boolean, owner: Boolean, plainNormal: Boolean, granted: Boolean,
                       exactService: Boolean, enabled: Boolean, exported: Boolean): Boolean =
        confirmed && owner && plainNormal && granted && exactService && enabled && exported

    // Only plausible technical descriptors, not arbitrary values or raw exception messages.
    fun safeDescriptor(value: String?): String =
        if (value != null && value.length in 1..160 &&
            value.matches(Regex("[A-Za-z_][A-Za-z0-9_.$]*"))) value else "UNAVAILABLE_OR_REDACTED"
}
