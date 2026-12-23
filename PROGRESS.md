# Progress

## Status (2026-12-23)
Code written for M0 to M4. **Never compiled or tested**: the first GitHub Actions run is the first build.

- [ ] M0: signed APK installs on realme C30
- [ ] M1: streaming chat, encrypted key
- [ ] M2: saved chat, memory search, settings, audit log
- [ ] M3: tap-to-talk, stop button, spoken replies, animated face
- [ ] M4: 16 tools with confirmations, multi-step (max 6)

## Differences from the plan
- SQLiteOpenHelper + FTS4 instead of Room; SharedPreferences instead of DataStore (simpler build).
- web_search only opens the browser; the model does not see results.
- Uses the legacy streamGenerateContent API.
- AGP 8.7.3, Kotlin 2.0.21, Gradle 8.10.2, SDK 35.
- No emulator tests. Lip sync is a simple timed mouth.

## Not included (needs separate approval)
Wake word, notification reading, accessibility, document search, Telegram, MCP, PC companion.
