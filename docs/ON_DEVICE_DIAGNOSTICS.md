# On-device diagnostic workflow (no laptop)

## Delivery and install
Publish a signed, standalone diagnostic APK in GitHub Releases, with version, SHA-256 checksum and installation instructions. Keep a stable package ID and signing identity for updates. No APK is available yet. Download in the head unit browser over Wi-Fi before starting CarPlay; allow installation from that source only as needed. If the QF ROM blocks sideloading, document the restriction rather than attempting to bypass it.

## Offline recording
The diagnostic APK must run without network access, ADB, root, firmware changes, or CAN transmission. Provide Start recording, event markers, Stop recording, report preview, Export report, and Delete logs. Use a user-started session with a visible status and bounded persistent local storage; account for Android foreground/background restrictions and head-unit suspend. Stop safely at shutdown. A successful app install does not establish access to QF privileged services or arbitrary CAN.

Collect SDK level, ABI, app version, relevant permitted package names/versions, media-session availability, playback state, presence of title/artist, timestamps, and errors/permission denials. Offer explicitly authorized media-session access via Android's notification listener if supported; collect only media-related diagnostics, never notification contents. Use test tracks or optionally include title/artist after explicit consent. No full logcat, private identifiers, VIN, UUID, account information, credentials, tokens, location, Bluetooth addresses or raw proprietary APKs. No automatic uploads or telemetry.

## Test sequence
With vehicle parked: begin recording, connect CarPlay without playback, play a track, change track, pause, resume, disconnect CarPlay, stop recording. Where possible collect a separate sleep/wake test. The radio can remain offline throughout.

## Export and support
Export a versioned redacted JSON report plus optional readable text in a ZIP, using Android Storage Access Framework (ACTION_CREATE_DOCUMENT), with a local Downloads or USB location if available. Preview report and disclose omissions before export. Keep records across network changes/restarts. After CarPlay is disconnected, reconnect Wi-Fi/hotspot and manually attach the report to the private support conversation from the head unit browser; alternatively copy to USB and transfer to another device. Never ask for reports in public GitHub issues. Do not upload automatically or require a server. Provide a concise copyable summary as fallback.

## References
- https://developer.android.com/training/data-storage/shared/documents-files
- https://developer.android.com/reference/android/media/session/MediaSessionManager
