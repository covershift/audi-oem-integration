# Audi OEM Integration

Experimental integration for the Audi A3 8P (red FIS) with QF001 Android head units and Raise RZ-AD51 CAN decoders.

## Goals
- Resolve the remaining 01304 radio communication fault in steering wheel module 16 by restoring verified OEM communication, not suppressing DTCs.
- Preserve steering wheel controls, reversing guidelines and normal sleep behavior.
- Explore displaying CarPlay track title and artist in the original FIS.

## Status: v0.1 — diagnostic only
No APK or CAN transmitter is implemented. Arbitrary CAN transmission through Raise and CarPlay metadata access are unverified. Do not connect experimental transmitters to a vehicle.

See [AGENTS.md](AGENTS.md), [roadmap](ROADMAP.md), and [diagnostics](diagnostics/README.md) for development and usage once added.
