# Diagnostic prototype setup

Status: source only until CI builds and checks pass. This is not a functional Concert emulator. No vehicle writes or CAN transport are present.

## Android
Minimum SDK 26 (Android 8). SDK actual unknown. Install a signed APK after build validation. GitHub Actions currently produces a development debug artifact, NOT a stable signed release. Before distribution through Releases, configure an owner-controlled signing key securely and publish a checksum. Do not change signing identities between releases.

The first time, grant the media access in Android settings, start the diagnostic, open CarPlay, play/pause/change tracks, then return and tap Send log. Recording is a user-initiated foreground service (notification visible); it does not auto-start after reboot, and survival of vendor suspend is untested. Media-session presence is not proof of CarPlay; no title or artist content is recorded. Report contains only SDK, enumerated playback states, session counts and metadata availability. Log history is bounded; no absolute timestamps or raw logs.

## Receiver
Cloudflare account and a one-time deployment are needed; no service is provisioned yet. In receiver/ use Wrangler to deploy after authenticating as the project owner. Configure a strong unique WRITE_TOKEN using Wrangler secret put (do not commit the token). Enable PUBLIC_READ only when the owner agrees to the sanitized text being public. Public URL is /latest.txt and write URL is /report at the deployed HTTPS host. Enter the latter and installation-scoped token once in the APK. Only the latest sanitized TXT is readable; expires after seven days. Uses Durable Object storage instead of KV for ordered replacement and bounded duplicate tracking. No public raw logs. Manual export remains a fallback. No automatic ChatGPT message is created.

## Known gaps
- QF001 real Android SDK, permissions, vendor restrictions and actual CarPlay media session are unverified.
- No MCU access probe or vehicle integration yet. Presence of Android media sessions alone cannot establish the metadata source.
- Delivery is not operational until receiver is deployed and app configured.
- Debug APK is not a release; build and bench tests still needed.
- Offline queue supports one pending report at a time. Additional taps while queued keep the first report. Cancel if you need to replace it. Cancellation cannot retract an already accepted report.
- Receiver's rate limit is per channel; duplicate history bounded to 100 IDs; public reads disabled by default.

## v0.1.1-dev
CI provisions Android SDK explicitly; separate receiver tests and APK signature/checksum validation. Recording detects metadata changes in memory and logs only a boolean. Upload state is observed by the UI; log length and WorkManager input are bounded. No vehicle testing or hosted receiver yet.

## v0.1.2-dev — CarPlay-specific diagnostic
Reference: QF001 Android SDK 29, ZLINK 6.1.06 QIANFENG Ultimate. The physical 0.1 test showed an unknown session without metadata; ownership was not established.
The probe filters media sessions to the exact candidate package com.zjinnova.zlink, reports other sessions only as a count, checks title/display-title and artist/album-artist presence, and listens passively for candidate ZLINK status and QF Bluetooth-music broadcasts. These are hypotheses based on other head units, not verified for this build. External broadcasts are untrusted and never trigger commands; QF_MUSIC presence alone is not evidence of CarPlay metadata. No raw extras, titles, artists or other package names are persisted. Bounded 28-event log; clear the previous log before testing. Start recording, connect CarPlay, play/change/pause/resume, disconnect, stop, export TXT. Capture remains local unless explicitly sent. No root, CAN writes or receiver deployment.
References: https://developer.android.com/reference/android/media/session/MediaController ; https://github.com/armeehn/device-reveng/blob/main/ZLINK_REWRITE.md ; https://github.com/LazarC11/TheCarLauncher .
Debug signing may differ between CI runs; if Android refuses an update, export any old report before uninstalling only the diagnostic app and installing the new APK. Never uninstall ZLINK.

## v0.1.3-dev — local interface inventory
Physical observations from 0.1.2 on the reference radio: the ZLINK candidate package is installed and owns one media session; shown samples have unknown playback, no title/artist and no received broadcast. This does not establish that all broadcasts or alternative interfaces are absent.
Use "Inspeccionar ZLINK / QF (solo lectura)" while parked with CarPlay playing (after granting media access). The button inventories declared services, receivers and providers for com.zjinnova.zlink and com.qf.framework (a QF candidate from community research). It checks enabled/exported flags and declared permissions against the diagnostic app, not actual callable IPC. Providers are inventoried but never queried. Media-session shape reports the raw playback-state integer, null vs present metadata, count and known standard key presence only, not values. Package visibility is limited to the two candidates. No binding, proprietary calls, rooting, hidden API access, APK copying, firmware changes or CAN. The separate inspector report is local-only and manually exportable; it is deliberately not added to the receiver payload. Share privately, not in the public repository. No receiver changes or deployment. Export before uninstalling the old diagnostic if debug signatures differ.
References: https://developer.android.com/reference/android/content/pm/PackageManager ; https://github.com/mason-coks/qf-headunit-notes ; https://www.zjinnova.com/android-zlink.html .

## v0.1.4-dev — permission and service resolution
Reference physical observations from 0.1.3: ZLINK 6.1.06 declares DaemonService with zjinnova.android.permission.ZLINK_SERVICE; QF framework 1.0 exposes MainService and volume.MiscService with no manifest permission in the observed inventory. One ZLINK media session returned null playback state and null metadata. A retained event reported carplay_wireless; it is an observation, not authenticated sender proof.
The app requests only the vendor-declared ZLINK_SERVICE permission through uses-permission (does not define, force or bypass it). The new "Comprobar permiso ZLINK / servicios" button reports permission owner, actual base protection type, flags and grant state; resolves the candidate action within the ZLINK package; inspects the three exact service manifests and checks declared permissions. No bind, start, vendor IPC, provider access, socket connections or command transmission. A granted normal permission or exported component is not proof of usable API or metadata. The report is local and separately exportable, never included in upload payload. Run once while parked and share privately. Existing diagnostic and receiver remain unchanged.
Community research on ZLINK 5.4.62 (different firmware) identifies a normal permission and action as hypotheses, not validated for 6.1.06. It also describes internal metadata transport on a different bench configuration; no compatible consumer contract is established here. Do not connect or send experimental traffic to unknown endpoints. Next step is documented authorized read-only metadata interface or isolated bench validation, not live vehicle calls.
References: https://developer.android.com/reference/android/content/pm/PermissionInfo ; https://developer.android.com/reference/android/content/pm/PackageManager ; https://github.com/armeehn/device-reveng/blob/main/ZLINK_REWRITE.md .
