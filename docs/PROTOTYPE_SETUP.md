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
