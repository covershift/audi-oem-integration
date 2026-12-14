# QF updater export (v0.2.1)
Owner-initiated, read-only diagnostic for the installed QF update application.
The existing CarPlay status prototype is retained in the project but is not the launcher in this separate debug APK.

## Why
On the reference head unit, native radio source/frequency events are generated for Raise. CarPlay transitions are observable locally, but track changes do not generate visible outgoing multimedia frames on the native trace. A text command for the exact installed decoder firmware has not been established. No vehicle transmission or firmware update is part of this build.

## Scope
- Inspect only the installed package com.qf.appstore and its base/split APK files via Android PackageManager.
- User selects a destination in the document picker; no private app data, firmware contents, logs, credentials or network access.
- No vendor activity or service is invoked. The package is for inspection only, not installation. Share only in a private channel at the owner's discretion.
- Restore or alter no vehicle configuration. Keep the existing decoder and vehicle coding unchanged.
- If unavailable, report the condition rather than bypass permissions.
- The updater may not contain the firmware or documentation; compatibility remains unverified.
