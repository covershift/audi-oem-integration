# CarPlay metadata boundary — 0.1.6-dev

Static inspection of an authorized local vendor APK confirmed native CarPlay
item and playback callback symbols and a corresponding consumer library. This
is evidence of internal processing, not an external API or permission grant.
No vendor binary, private capture, identifier or proprietary source is included.

The independent Kotlin source contract uses typed, in-memory snapshots. It is
not an AIDL definition or native ABI. The only implementation used by this UI
is a synthetic source. No vendor library is loaded; no service, socket or CAN
connection is opened by the preview. The existing isolated Binder bench stays
separate. The existing diagnostic recording and receiver behavior are unchanged.

The preview demonstrates provisional two-line eight-character text, track
replacement, missing metadata, pause, stop, disconnect, stale/future timestamps,
OEM warning priority and unavailable transport. The 15-second freshness window
and display width are engineering assumptions to validate on a bench; they do
not establish a real refresh cadence or FIS hardware capability.

Next gate: obtain a documented or otherwise authorized external metadata
contract and establish read-only behavior on an isolated bench. Then validate
background source lifecycle and an independent FIS transport. No connection
to internal vendor endpoints or live CAN should be added on the basis of
symbol names alone. OEM radio presence and the 01304 diagnosis remain separate.
