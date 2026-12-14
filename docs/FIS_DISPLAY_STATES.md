# FIS display behavior

Proposed defaults, subject to isolated bench validation. Radio presence/health communication must be independent of playback state; idle or pause is not a radio fault.

| State | Desired radio text area |
|---|---|
| CarPlay disconnected | Blank or OEM fallback |
| Connected, idle | CARPLAY / blank (configurable) |
| Playing, valid metadata | Artist / track title |
| Paused | CARPLAY / PAUSED, or short last-track hold then CARPLAY |
| Stopped or stale metadata | CARPLAY if connected; otherwise blank |
| Transport unavailable | Stop custom display attempts; log the fault; no claim that stale display can be cleared |
| OEM warning | Yield to OEM warning |

Preserve full source metadata locally only as needed; normalize display text to a conservative ASCII subset (Ñ->N, accents removed, unsupported symbols replaced or omitted). Two 8-character lines are a provisional research assumption, not a verified hardware specification. Avoid aggressive scrolling; test long titles, missing fields and Unicode. Keep existing steering controls and reverse lines unchanged.

Gateway radio registration: current baseline is disabled; evaluate both disabled and enabled on an isolated bench. Do not change live coding during diagnostic phase. Full OEM diagnostic emulation is not assumed.


## Simplified owner-requested status (0.2.0)
For the current milestone use Connected: CarPlay / Not connected only. In the provisional upper 2×8 radio lines represent them as CARPLAY / CONNECTD and CARPLAY / NOT CONN; unverified or conflicting connection signals remain UNKNOWN and must not be presented as confirmed. No music metadata requirement for this milestone. Keep CAN disabled until the exact Raise transmit capability and radio presence behavior are verified, and yield to OEM warnings.
