# Bear Notes Pro Android

First native Android implementation milestone (0.1.0).

## Architecture
- Kotlin + Jetpack Compose for the native note list, navigation, and editor shell.
- Local HTML rich-text editor asset, isolated from the native shell and loaded from app assets.
- Room / SQLite for local note persistence.
- GitHub Actions builds a debug APK on pushes to `main` or `master`.

## Build
The current debug build has been produced successfully by GitHub Actions. Open the repository's **Actions** tab, select the latest **Android debug APK** run, and download the `Bear-Notes-Pro-debug-apk` artifact.

To build locally with Android SDK 35 and JDK 17 installed:

```bash
gradle --no-daemon :app:assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Current scope
Implemented:
- Compose home screen, note cards, search filtering, create/open note flow.
- Room database, note DAO, repository, UUID note IDs, timestamps, revision field, and soft-delete query.
- Local editor page with basic WYSIWYG formatting toolbar, Markdown serialization, and plain-text multi-line paste normalization.
- JavaScript bridge for editor content changes and save on explicit save/back and editor disposal.

Not yet complete or fully verified:
- Full structured block model and lossless round-trip for tables, images, attachments, and all original block types.
- Transaction-based undo/redo and regression testing for Chinese IME composition and multi-block paste.
- Attachment import/export, full-text search, folders/tags/trash UI, backup/restore, DOCX export, and share intents.
- Automated tests, real-device installation and interaction testing, accessibility audit, release signing, and production release APK.

**Important:** the current artifact is a debug APK for early installation and acceptance testing. A successful CI build confirms compilation and artifact packaging; it does not replace real-device QA or mean the app is feature-complete.
