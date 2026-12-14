# Roadmap

| Milestone | Deliverable | Exit criterion |
|---|---|---|
| 0.1 | Standalone offline diagnostic APK with local report export | Install without laptop; capture offline CarPlay state transitions and export a redacted report; identify permitted interfaces |
| 0.2 | OEM communication research and offline protocol model | Identify evidence for radio presence requirements and transport constraints; no live writes |
| 0.3 | Metadata bridge and FIS formatter | Synthetic track/artist tests including long text, pause and disconnect |
| 0.4 | Background Android prototype with mock transport | Lifecycle tests, fail-closed behavior, reversible installation |
| 0.5 | Isolated bench validation | Verify actual Raise capability and OEM-compatible behavior, including sleep and FIS priority |
| 1.0 | Reviewed physical validation | 01304 no longer returns in module 16, CarPlay metadata appears in radio area, no new DTCs or regression |

Existing reversing guidelines and wheel controls are not features to implement. They are acceptance checks only.

Blockers: exact J527 communication requirements, QF/Raise transmit capability, and CarPlay metadata availability. No delivery guarantee until these are resolved.
