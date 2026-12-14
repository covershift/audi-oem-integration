# Instructions for Codex

## Project scope
Develop only two user-facing capabilities: restore expected Audi Concert communication to resolve 01304 in J527, and show CarPlay track/artist metadata in the red FIS radio-information area. The existing Raise steering-wheel and dynamic-reversing behavior is already working: preserve it without implementing new camera, steering or navigation features.

## Reference target
Audi A3 8P / 8PA, 2007, red FIS; Android QF001; Raise RZ-AD51; CAN-box firmware G-RZ-Audi-55-0008-N12. Treat this as a reference configuration, not proof of compatibility with other variants.

## Engineering constraints
- Start with read-only inspection of QF services, media sessions and lawful access to OEM protocol references. Distinguish documented facts, hypotheses and verified bench observations.
- Keep metadata acquisition, FIS text formatting, protocol modeling and transport separate. Prefer Kotlin for the eventual Android service; do not assume root, signature permissions or raw CAN access.
- Use a mock transport by default. No vehicle writes, automated DTC clearing, firmware flashing, coding changes, or live experimental CAN traffic. Validate on an isolated bench and require explicit review before any live integration.
- Preserve normal sleep/wake behavior; do not obscure warnings or interfere with other cluster displays.
- Public repository: no VIN, UUID, serials, private logs, proprietary APKs, credentials or personal data. Use synthetic fixtures and keep device captures local.
- Test missing/stale metadata, track changes, long/unsupported characters, pause/disconnect, service shutdown and unavailable transport. Do not claim the DTC is resolved until physically verified.
- Keep work small, reproducible and documented. No unrelated feature expansion.

## On-device workflow
- First APK must be installable directly from GitHub Releases and collect bounded, persistent, user-controlled diagnostics offline, without requiring ADB or root. Provide report preview, export and deletion; no automatic uploads. Follow docs/ON_DEVICE_DIAGNOSTICS.md.
- Follow docs/FIS_DISPLAY_STATES.md for idle, paused, disconnected, stale metadata and Unicode cases. Radio presence must not depend on active playback. Preserve existing Gateway coding as the baseline; evaluate both registration states only in isolated bench validation.

## Mandatory background operation
- Both production functions (OEM radio communication and CarPlay-to-FIS metadata) must operate without the app's Activity visible and without Internet. OEM presence is independent of playback or iPhone connection, while respecting vehicle sleep and shutdown.
- Diagnostic recording must continue when CarPlay is in the foreground, after the user explicitly starts a session. Persist bounded logs locally and allow manual stop/export later. Never keep the display awake or bring the UI to the foreground automatically.
- Use supported Android service and lifecycle mechanisms, including a foreground-service notification if required by the OS. Test boot, head-unit suspend/resume, process recreation, permissions, and vendor background restrictions; do not claim automatic startup or continuity until verified on QF001. No battery-optimization bypasses or root assumptions.

## Optional one-tap private diagnostic delivery
- Add an explicit "Enviar diagnóstico" button: consent to send a redacted, bounded snapshot of the diagnostic session, enqueue persistently offline, and upload automatically when connectivity is restored. No continuous telemetry; no sending unless user initiates a report. Preserve manual export and cancellation.
- Proposed destination: a private user-owned Google Drive folder (not public GitHub). Require one-time user authorization, narrowly scoped OAuth (drive.file where compatible), secure token storage, HTTPS, no hardcoded secrets. Validate support on QF001 and document setup. No direct posting into ChatGPT conversations is assumed. Cloud connection and authorization are not implemented yet.
- Use WorkManager with network constraints, bounded backoff and idempotent report IDs; statuses pending/awaiting network, uploading, sent only after server acknowledgement, failed/auth required. Respect head-unit sleep; retry on subsequent wake, never wake the vehicle or interrupt CarPlay. Allow preview, cancel, and delete queued logs; do not erase unsent reports on restart. Exclude personal identifiers, credentials and private notification content.
- Keep upload provider behind an interface with mock tests for offline enqueue, retry, duplicate prevention, cancellation, reboot and expired authorization. No live upload in tests. Obtain explicit user setup before any external delivery.
