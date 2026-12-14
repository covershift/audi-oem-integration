# Audi OEM Integration

Experimental background Android integration for Audi A3 8P with red FIS, QF001 head units and Raise RZ-AD51 CAN decoders.

## Scope — two goals only

1. Resolve DTC 01304 (Radio: No Signal/Communication) in steering wheel electronics module 16 (J527) by restoring the expected OEM radio communication, not by hiding or automatically clearing fault codes.
2. Display the current CarPlay track title and artist in the original radio-information area of the instrument cluster (red FIS), using available media metadata.

Steering wheel controls and dynamic reversing guidelines already work. They are regression checks, not development targets. Do not change their implementation or configuration.

## Current baseline

The factory radio has been deregistered from gateway module 19. Steering wheel controls remain functional; the remaining reported DTC is in module 16. The exact missing radio messages, usable Raise transmit interface and CarPlay metadata access are not yet verified.

## Status

Planning and read-only diagnostics. No functional emulator, APK or live CAN transmitter has been validated.

Prefer existing hardware and a reversible background Android service. Keep live vehicle communication disabled during development; validate with offline fixtures and an isolated bench first.

See [AGENTS.md](AGENTS.md) and [ROADMAP.md](ROADMAP.md).

## Installation and diagnostics
The first deliverable is a standalone offline diagnostic APK, installable without a laptop. See [on-device workflow](docs/ON_DEVICE_DIAGNOSTICS.md) and [FIS states](docs/FIS_DISPLAY_STATES.md). No release APK yet.

## Diagnostic prototype
Source code for the first read-only APK and a one-tap TXT receiver is in app/ and receiver/. See [setup](docs/PROTOTYPE_SETUP.md). This is not yet a validated release; CAN transmission is deliberately absent.
