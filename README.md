# Bear Notes Pro Android

Initial Android native foundation (0.1.0).

## Architecture
- Kotlin + Jetpack Compose native app shell.
- Local HTML rich-text editor asset, isolated from the native shell.
- Room / SQLite local note persistence.
- GitHub Actions workflow for Android debug APK builds.

## Build status
This repository contains the initial implementation only. It is not a finished release.
The debug APK must be produced by a successful GitHub Actions run before it can be distributed.

## Known limitations
The first milestone does not yet provide fully tested undo/redo, lossless structured block editing, attachment persistence, backup/restore, or device-level verification. Chinese IME, multi-block paste, and editor lifecycle behavior require regression testing.

See PROJECT_PLAN.md for milestone scope.
