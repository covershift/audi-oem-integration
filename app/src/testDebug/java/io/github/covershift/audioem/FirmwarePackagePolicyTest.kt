package io.github.covershift.audioem
import org.junit.Assert.*
import org.junit.Test
class FirmwarePackagePolicyTest {
    @Test fun knownUpdaterEvenIfNotSystem() {
        assertTrue(FirmwarePackagePolicy.accepts("com.qf.upgrade", "Center", "base.apk", false))
    }
    @Test fun permitsAlternateSystemUpdater() {
        assertTrue(FirmwarePackagePolicy.accepts("com.android.update", "System update", "Update.apk", true))
    }
    @Test fun excludesUserAppsAndGooglePlay() {
        assertFalse(FirmwarePackagePolicy.accepts("com.example.ota", "Updater", "base.apk", false))
        assertFalse(FirmwarePackagePolicy.accepts("com.android.vending", "AppStore", "Phonesky.apk", true))
        assertFalse(FirmwarePackagePolicy.accepts("com.qf.musicplayer", "Music", "Music.apk", true))
    }
}
