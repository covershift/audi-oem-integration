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

## One-tap diagnostic delivery (replaces Google Drive proposal)
- Add an "Enviar log" button: explicit consent to send a sanitized technical TXT snapshot, persist the pending report locally, and deliver in background when Internet returns. No file copying, Drive login, laptop, repeated authentication or URL sharing for each report. No continuous telemetry.
- Preferred architecture: a small HTTPS Cloudflare Worker + KV receiver. Provide a fixed read-only latest.txt URL for the configured diagnostic channel; retain only the latest sanitized report with a short expiry (proposed 7 days). The read URL may be public/unlisted only after the user knowingly authorizes that mode. Treat all public content as readable by anyone; include only allowlisted technical fields, no raw logs, track titles/artists, VIN, UUID, device IDs, tokens, account data, network addresses or private notifications.
- Protect writes with a revocable, installation-scoped credential provisioned once (no provider/account secrets in source or distributed APK), rate limits and bounded payload size. Do not deploy an unauthenticated public write endpoint. A one-time backend deployment and secure provisioning are prerequisites; do not imply these are done. No direct posting into ChatGPT conversations is assumed.
- Use WorkManager with network constraints, bounded backoff and idempotent report IDs. Show pending/awaiting connection, sending, sent after acknowledgement, or error. Respect vehicle sleep; resume on subsequent wake without interrupting CarPlay. Permit cancellation and deletion. Keep manual export as fallback, not a required step.
- Test using mock transport: offline queue, restart, duplicate prevention, redaction, authorization failure and expiry. Do not send real data in tests. Never upload to the public GitHub repository. No automatic follow-up analysis is assumed; a user may ask ChatGPT to read the fixed URL.

Implementation decision: use a single-channel SQLite-backed Durable Object instead of KV for atomic latest-report replacement, expiry and duplicate prevention. The receiver must be explicitly deployed and configured before use. The user has agreed to a public sanitized TXT option; default deployment still disables public reads until explicitly enabled by the operator.
