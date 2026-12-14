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
