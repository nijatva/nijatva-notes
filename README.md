# Notes — Nijatva

Offline Markdown notes with an optional encrypted vault.

Part of the [Nijatva](https://nijatva.github.io) suite: small, single-purpose Android apps built without Google Play Services, without accounts, without ads and without analytics.

**Page:** [nijatva.github.io/nijatva-notes](https://nijatva.github.io/nijatva-notes/)

## Status

Phase 1 scaffold: working prototype, debug-signed APK builds and installs. UI layer is framework Views in Java, not yet the Compose layer described in the spec.

## Scope

Offline Markdown notes with an optional encrypted vault.

## Permissions

`None (SAF for export)`

The manifest declares zero permissions. No `INTERNET`, no storage permission — export goes through `ACTION_CREATE_DOCUMENT`.


SAF export only. No cloud sync, no Drive backup.

Every Nijatva app has to run on AOSP without Google Play Services, which means it also runs on de-Googled ROMs and on BharOS. If a feature cannot be built without GMS, the feature changes, not the rule.

## What is implemented

- Notes list: pinned and other sections, filter chips, search, sort by edited / created / title
- Editor: Markdown source, autosave, syntax toolbar, preview
- Notebooks: create, rename, delete (notes move to Default), counts
- Recently deleted: 30-day retention, restore, delete forever, empty
- Vault: passphrase setup, per-note lock with AES-256-GCM, auto-lock on background
- Export a note as `.md` through SAF
- Appearance and Developer screens, and the whole palette, come from nijatva-core's signature kit

Not yet: import, grid view, biometric unlock, attachments, search index (FTS), Compose UI.

## Build

Standard Gradle project. One dependency, from the suite's own library.

```sh
# once, in a nijatva-core checkout
./gradlew :signature:publishToMavenLocal

# then here
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
```

Requires JDK 17 and the Android SDK with platform 34 and build-tools 34.0.0.

## Shared with the rest of the suite

`com.nijatva:signature` (from [nijatva-core](https://github.com/nijatva/nijatva-core)) supplies the Appearance screen (theme and accent), the Developer card, and the palette itself. Notes keeps no copy of that code: `Ui.apply()` reads `SignatureTheme`, and the menu opens `Signature.appearance()` and `Signature.developer()`. The theme and accent the user picks therefore read the same here as in every other Nijatva app.

## Documents

- [`docs/SPEC.md`](docs/SPEC.md) — product and technical specification

## Licence

All rights reserved until a licence is added before the first release.

## Licence

Nijatva is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of
the License, or (at your option) any later version.

It is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
[LICENSE](LICENSE) file for the full text.
