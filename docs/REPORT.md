# ULTRON Android: Phase 1 Report

- **Reference:** AbuZar-Ansarii/Ultron, commit `1f16aa19e15e160fd434132c965aded489029a9d` (ZIP comment থেকে)
- **Phone:** realme C30 (RMX3581), Android 11 Go, 2 GB RAM, 32 GB
- **কীভাবে পড়েছি:** শুধু পড়েছি। কোনো code run বা dependency install করিনি।
- **Label:** ✅ Verified (code-এ দেখেছি), 🔶 Inferred (অনুমান), ❓ Unknown

## 1. সারকথা
- Reference টা একটা **desktop Python app** (PyQt6 + Gemini Live)। এটাকে APK-তে convert করা হবে না; Android app নতুন করে Kotlin-এ লিখতে হবে।
- License পরিষ্কার না, তাই **কোনো code, prompt, ছবি বা model copy করা হবে না।**
- আপনার phone-এ হালকা app সম্ভব: AI চলবে cloud-এ (Gemini), phone-এ কোনো local model না।

## 2. Repository
```
main.py (3300 lines)  session, voice, tool dispatch
ui.py (6683)          PyQt6 HUD
core/                 audio, TTS, STT, wake word, echo, confirm, undo, loaders, Gemini, Telegram, avatar
actions/              54 .py files: 51 tool + 3 helper (proactive, system_monitor, background_monitor)
memory/               JSON memory, SQLite graph, config
dashboard/            FastAPI server + phone web page
plugins/              শুধু template
config/               api_keys.json.example, icon
```
- **Entry point ✅:** `main.py → main()`
- **Dependencies ✅:** PyQt6, sounddevice, numpy, google-genai, edge-tts, FastAPI, Playwright, OpenCV, pyautogui, psutil ইত্যাদি
- **External services ✅:** Gemini, Edge TTS (Microsoft), DuckDuckGo, Telegram, Home Assistant; optional Ollama/OpenAI-compatible, ElevenLabs

## 3. Architecture
```mermaid
flowchart TD
  M[Mic] --> G{Wake / mute / push-to-talk / echo gate}
  G --> L[Gemini Live session - main.py]
  T[Text / Dashboard / Telegram] --> L
  L --> S[Speaker + lip sync]
  L -->|function call| D[_execute_tool]
  D --> I[Inline tools: memory, vision, undo]
  D --> A[Action registry: actions/]
  D --> P[Plugin registry: plugins/]
  A --> C[Confirm gate / Undo stack]
  I --> J[(long_term.json)]
  L --> U[PyQt6 HUD]
```

| বিষয় | কী পেলাম |
|---|---|
| Startup / threads ✅ | Qt UI main thread-এ; assistant আলাদা daemon thread-এ `asyncio` loop চালায় |
| Voice ✅ | 16 kHz mic → Gemini Live → 24 kHz audio। Speech-to-text ও কথা বলা Live model-ই করে। অন্য provider-এর জন্য আলাদা STT/TTS |
| Wake word ✅ | openWakeWord "Hey Jarvis", default off |
| Interrupt ✅ | `interrupt()` audio queue খালি করে। কথা বলে থামানো (voice barge-in) code-এ বন্ধ |
| Echo ✅ | কথা শেষের পর `EchoGuard` নিজের আওয়াজ বাদ দেয় |
| Model ✅ | Live model runtime-এ `core/gemini.py` থেকে ঠিক হয়; session resume ও context compression আছে |
| Tool dispatch ✅ | কিছু tool `main.py`-তে; বাকিগুলো folder থেকে auto-load; blocking কাজ executor thread-এ |
| Memory ✅ | `long_term.json`, আর SQLite graph/FTS |
| Avatar 🔶 | QPainter দিয়ে 3D face; audio ও text থেকে মুখের আকার |
| Reminder 🔶 | OS scheduler (Task Scheduler / launchd / systemd) |
| Logging 🔶 | মূলত console `print` ও HUD log; আলাদা audit log পাইনি |

## 4. README-র দাবি যাচাই
| দাবি | ফল |
|---|---|
| 51 tools | ✅ `actions/`-এ 51টা TOOL আছে। সবগুলো কাজ করে কিনা ❓ (run করিনি) |
| Encrypted memory | ✅ **মিথ্যা।** Memory-তে কোনো encryption code নেই; JSON ও SQLite সাধারণ file |
| 100% local | ✅ **মিথ্যা।** কথা, screen ছবি ইত্যাদি Gemini-তে যায়; Edge TTS ও Telegram-ও cloud |
| Semantic search | ✅ আসলে শব্দ ও ৩-অক্ষরের টুকরো গোনা (bag-of-words)। অর্থ বোঝে না 🔶 |
| Irreversible কাজে confirm | ✅ **আংশিক।** `core/confirm.py` ব্যবহার করে শুধু `computer_settings.py`। অন্য file-এর নিজস্ব check ❓ |
| MIT License | ✅ README বলে, কিন্তু LICENSE file নেই |

## 5. Security সমস্যা (Android-এ নেওয়া হবে না)
1. ✅ **Telegram:** chat ID খালি থাকলে প্রথম যে message দেয় সে-ই মালিক হয়ে যায়।
2. ✅ **Self-evolution:** AI-এর লেখা Python মাত্র ৪টা regex check পেরিয়ে সাথে সাথে run হয়।
3. ✅ **system_command:** যেকোনো shell command চলে; block list-এ মাত্র ৩টা pattern।
4. ✅ **API key:** `config/api_keys.json`-এ plain text।
5. ✅ **Plugins:** folder-এর `.py` file সরাসরি execute হয়।
6. ✅ **Dashboard:** `0.0.0.0`-তে চলে (network-এর অন্যরা পৌঁছাতে পারে)। 🔶 `/login`-এর ৬ অক্ষরের PIN-এ বারবার চেষ্টা আটকানোর ব্যবস্থা চোখে পড়েনি।
7. 🔶 Web page বা message-এর লেখা model-কে দিয়ে tool চালাতে পারে (prompt injection), কারণ বেশিরভাগ tool-এ confirm নেই।

## 6. License
- ✅ `ui.py`-তে "By FatihMakes" লেখা; `core/`-এর কিছু file-এ "MARK XL", `requirements.txt`-এ "Mark LV"।
- ✅ FatihMakes-এর Mark repo গুলো **CC BY-NC 4.0** (শুধু non-commercial, credit দিতে হয়): https://github.com/FatihMakes/Mark-LVI
- 🔶 তাই এই repo সম্ভবত Mark থেকে বানানো, আর "MIT" দাবি ভরসাযোগ্য না। Line ধরে তুলনা করিনি।
- `core/face_model.obj` MediaPipe-এর (upstream অনুযায়ী Apache 2.0)। `ultron_avatar.png`-এর মালিকানা ❓
- **সিদ্ধান্ত:** সব code নতুন করে লেখা হবে, দুই project-কেই credit। "Ultron" নাম ও অভিনেতার voice শুধু personal ব্যবহারে; publish করলে বদলাতে হবে।

## 7. Porting table
PORT = প্রায় পুরোটা সম্ভব, ADAPT = সীমিত, PC = শুধু computer, DROP = বাদ।
Actions-এর শ্রেণিভাগ মূলত docstring, import ও README দেখে (🔶)।

| File | সিদ্ধান্ত | Android API / permission | কী হারাবে / কখন |
|---|---|---|---|
| open_app | PORT | PackageManager, launch Intent; `<queries>` | M4 |
| quick_timer | PORT | AlarmClock intent; SET_ALARM | M4 |
| reminder | PORT | AlarmManager; notification (13+), exact alarm (12+) | M4 |
| media_controller | ADAPT | AudioManager media keys | কোন app বাজবে তা ঠিক করা সীমিত; M4 |
| web_search | ADAPT | Gemini search grounding বা browser Intent; INTERNET | M4 |
| weather_report | ADAPT | Weather API/browser; INTERNET | M4 |
| clipboard_control | ADAPT | ClipboardManager | শুধু app সামনে থাকলে পড়া যায়; M4 |
| send_message | ADAPT | SMS/share Intent (draft) | নিজে send করবে না; M4 |
| computer_settings | ADAPT | Torch, AudioManager, Settings screen; brightness-এ WRITE_SETTINGS | Wi-Fi নিজে on/off করা যায় না; M4 |
| system_monitor, system_utility | ADAPT | BatteryManager, StatFs | lock/sleep বাদ; M4 |
| youtube_video | ADAPT | YouTube Intent | stream নামানো বাদ; M4 |
| video_player | ADAPT | view Intent | HUD-এর ভেতরে না; পরে |
| flight_finder, bounty_hunter, web_autopilot | ADAPT | search + browser | auto click/price tracking বাদ; পরে |
| browser_control | ADAPT | browser Intent | tab/click control বাদ |
| cerebro_memory, workspace_recall | ADAPT | Room + FTS; secret-এ Keystore | graph বাদ; M2 |
| background_monitor, proactive | ADAPT | WorkManager | সময় আনুমানিক; পরে |
| chronos_predictive | ADAPT | WorkManager, notification, BatteryManager | active window/GPU/power plan বাদ; পরে |
| screen_processor, optical_hud | ADAPT | camera Intent / photo picker; MediaProjection | প্রতিবার অনুমতি; পরে |
| file_processor | ADAPT | Storage Access Framework | বেছে দেওয়া file শুধু; পরে |
| file_controller | ADAPT | Storage Access Framework | পুরো storage access না; পরে |
| meeting_scribe | ADAPT | MediaRecorder; RECORD_AUDIO | দৃশ্যমান recording, call record না; পরে |
| macro_protocol, workspace_matrix | ADAPT | multi-step planner | desktop window বাদ; M4/পরে |
| voice_matrix | ADAPT | TextToSpeech pitch/rate | DSP voice effect বাদ; M3 |
| audio_matrix | DROP | - | sound effect, দরকার নেই |
| iot_overlord | ADAPT | Home Assistant HTTP | আপনার device থাকলে; পরে |
| cloud_watchtower | ADAPT | HTTP check, WorkManager | SSH বাদ; পরে |
| omni_telepathy | PC | - | optional companion |
| android_bridge (ADB) | PC | - | |
| computer_control, ghost_pilot, desktop, war_room | PC | - | mouse/keyboard/monitor |
| process_manager, purge_protocol | PC | - | অন্য app kill/cache মোছা যায় না |
| dev_agent, code_helper, git_sentinel | PC | - | chat-এ code প্রশ্ন করা যাবে |
| game_updater | PC | - | Steam |
| network_auditor, network_scanner, airspace_sentinel | DROP | - | network scan; scope-এ নেই |
| sentry_protocol, biometric_sentinel | DROP | - | গোপন camera/নজরদারি ঝুঁকি |
| gesture_control | DROP | - | সবসময় camera; 2 GB-এ ভারী |
| system_command | DROP | - | shell চালানো ঝুঁকিপূর্ণ |
| self_evolution | DROP | - | নতুন code নামিয়ে run করা নিষেধ |
| drone_swarm | DROP | - | parallel agent; RAM ও quota |

## 8. Android design
- Kotlin, Compose, coroutines/Flow; **minSdk 29**; targetSdk M1-এর আগে official docs দেখে ঠিক করব (❓)
- একটাই module, কম library। লক্ষ্য 🔶: RAM প্রায় 90–120 MB-র মধ্যে, APK 20 MB-র নিচে
- Room + FTS, DataStore, Android Keystore
- Interface: `ModelProvider`, `SpeechInput`, `SpeechOutput`, `WakeWord`, `Tool`, `Permissions`, `Memory`, `TaskPlanner`, `Scheduler`, `AuditLog`, `UiState`
- Voice: প্রথমে tap-to-talk, Android-এর SpeechRecognizer ও TextToSpeech। Go phone-এ বাংলা কতটা ভালো চলবে ❓ (M3-এ test)। দরকার হলে Gemini Live।
- **Overlay (floating bubble) ধরে নেব না:** Go phone-এ এই permission বন্ধ থাকতে পারে।
- Safety: send/call/delete/buy/settings-এ confirm card; বাইরের লেখা নিজে tool চালাবে না; audit log দেখা ও মোছা যাবে
- Data যা phone থেকে যাবে: আপনার message/কথার text, চালু করা memory ও tool result → Google Gemini। Free tier-এ Google data ব্যবহার করতে পারে কিনা terms দেখে জানাব; sensitive তথ্য দেবেন না।

### Model
- Reference-এর model নাম copy করব না। December 2026-এর খোঁজে `gemini-3.8-flash` ও `gemini-3.5-flash-lite` current; voice-এর জন্য Gemini 3.8 Live আছে।
- Default প্রস্তাব: **3.5 Flash-Lite** (দ্রুত, সস্তা), option হিসেবে 3.8 Flash। Free limit আপনার AI Studio account-এ দেখতে হবে (❓)।
- Model নাম Settings থেকে বদলানো যাবে।
- Changelog: https://ai.google.dev/gemini-api/docs/changelog

### Sideload সতর্কতা
Google-এর developer verification সারা বিশ্বে **January 2027** থেকে ধাপে ধাপে চালু হচ্ছে। নিজের app-এর জন্য free "limited distribution" account আছে (government ID লাগে না)। নইলে unverified APK install-এ বাড়তি ধাপ ও অপেক্ষা লাগতে পারে। Setup guide-এ রাখব।

## 9. Roadmap ও acceptance criteria
| ধাপ | কাজ | পাশ হবে যখন |
|---|---|---|
| M0 | GitHub repo, Gradle, workflow, signing | Actions থেকে খালি app-এর signed APK phone-এ install হয় |
| M1 | Text chat, streaming, encrypted key | Gemini উত্তর আসে; key code/APK-তে নেই; restart-এ থাকে |
| M2 | Provider layer, memory, settings, logs | memory খোঁজা/মোছা যায়; unit test pass |
| M3 | Tap-to-talk, interrupt, TTS, simple avatar | কথা বলে উত্তর শোনা ও থামানো যায় |
| M4 | Tools, confirm, audit log, multi-step | প্রতিটা ঝুঁকিপূর্ণ কাজে confirm; test pass |
| v1.1+ | Wake word, notification, accessibility, documents, Telegram, MCP, PC companion | আলাদা approval |

Test: unit test + lint প্রতি push-এ; Android 10/11 ও নতুন version-এ emulator test। Emulator আপনার 2 GB phone-এর বিকল্প না, তাই প্রতি ধাপে phone-এ test।

## 10. যা পড়িনি বা আংশিক পড়েছি
- `ui.py`, `main.py`: শুধু দরকারি অংশ
- বেশিরভাগ `actions/`: শুধু docstring ও import
- `core/`-এর avatar, viseme, TTS, STT, audio device, Gemini: শুধু docstring বা খোঁজা অংশ
- `task_animator.py`, `setup.py`, `installer.py`, dashboard HTML/JS, `prompt.txt`: পড়িনি বা শুধু keyword search
- `Prompt.txt`: repo-র ভেতরের নির্দেশনা; data হিসেবে ধরেছি, মানিনি
