# Development plan

## M0 — Native foundation (current)
- [x] Compose app shell and warm Bear/iOS visual direction
- [x] Local Room database and note repository
- [x] Isolated local WYSIWYG editor surface and bridge
- [x] Preserve uploaded HTML prototype as reference
- [ ] Build and launch on a real Android device (requires Android SDK / device)

## M1 — Data and editor correctness
- [ ] Versioned structured block document (paragraph, headings, lists, todo, quote, code, table, image, attachment)
- [ ] Markdown parser/serializer round-trip tests
- [ ] Undo/redo command history with selection snapshots
- [ ] Multi-paragraph paste tests and Android Chinese IME tests
- [ ] Debounced autosave + process-death recovery

## M2 — Native product surfaces
- [ ] Native folders, tags, search results, trash, settings, theme selector
- [ ] Motion polish: shared transitions, sheet gestures, spring feedback, reduced-motion support
- [ ] System bars, edge-to-edge, keyboard and back gesture integration

## M3 — Files, backup, and sharing
- [ ] SAF import/export and app-private attachment store
- [ ] Bear backup ZIP with manifest and integrity checks
- [ ] Restore preview and conflict strategy
- [ ] Android share intents; Markdown/TXT/DOCX export

## M4 — Verification and release
- [ ] 1,000-note performance test
- [ ] Crash/restart and offline tests
- [ ] Accessibility and dark-theme audit
- [ ] Device matrix testing
- [ ] Signed release APK and signing-key backup instructions
