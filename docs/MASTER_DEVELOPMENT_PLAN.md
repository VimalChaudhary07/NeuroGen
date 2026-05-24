# MindPal — Master Development Plan
### Version 1.0 | Single-User On-Device AI Psychologist for Android

---

## PART 1: HOW THE TWO AGENTS COMMUNICATE

This is the most important operational question. The answer is: **they never talk directly.** 
Everything goes through GitHub. Here is the exact protocol.

---

### The Communication Stack (3 Layers)

```
LAYER 1 — GitHub Issues       ← Agents report problems, request features, ask questions
LAYER 2 — Shared Code Files   ← interfaces/ and model/ directories = the "API contract"
LAYER 3 — PR Comments         ← Review feedback, blocking issues flagged on specific lines
```

---

### Scenario A: UI Agent hits a backend problem

**Example:** UI Agent is building the ActiveChatScreen and needs the LLM's streaming 
output but the ViewModel doesn't expose it yet.

```
WHAT UI AGENT DOES:
1. Stops work on that screen
2. Opens GitHub Issue titled: "[Interface Request] ChatViewModel needs streamingText StateFlow"
3. Writes in the issue:
   - Screen affected: ActiveChatScreen
   - What I need: A StateFlow<String> that emits partial tokens as they arrive from LLM
   - Expected contract:
       data class ChatUiState(
           val streamingText: String = "",
           val isStreaming: Boolean = false
       )
   - Blocked: Yes — cannot finish typing indicator without this
4. Labels issue: `interface-request`, `ui`, `backend`, `blocked`
5. Moves on to a DIFFERENT screen that is not blocked

WHAT BACKEND AGENT DOES:
1. Sees the issue (checks open issues at start of each work session)
2. Implements the StateFlow in ChatViewModel
3. Updates interfaces/IChatViewModel.kt with the new fields
4. Updates model/ChatUiState.kt with the new data class
5. Comments on the issue: "Done — ChatUiState updated. streamingText and isStreaming 
   available in IChatViewModel. Branch: backend/streaming-stateflow"
6. Closes the issue or labels it `interface-ready`

UI AGENT resumes work on ActiveChatScreen.
```

---

### Scenario B: Backend Agent needs a string/resource from UI territory

**Example:** Backend needs to know the string key for the crisis message to reference it 
in notification logic.

```
WHAT BACKEND AGENT DOES:
1. Opens GitHub Issue: "[String Request] Need string key for crisis_hotline_message"
2. Describes: I need to reference this string in NotificationBuilder for crisis alerts
3. Labels: `ui`, `string-request`

WHAT UI AGENT DOES:
1. Adds string to strings.xml: <string name="crisis_hotline_message">...</string>
2. Comments on the issue with the exact key name
3. Backend uses the key as a constant in Constants.kt
```

---

### Scenario C: A bug is in the boundary between UI and Backend

**Example:** The chat screen freezes when the LLM finishes generating. Could be a 
StateFlow not completing, or a Compose recomposition issue.

```
PROTOCOL:
1. Whoever finds it opens an Issue: "[Bug] Chat freezes after LLM response completes"
2. Describes: what they observe, what they've already ruled out on their side
3. Labels: `bug`, both `ui` and `backend`
4. Both agents comment what they see from their side
5. They narrow it down via comments until the owning agent is clear
6. That agent fixes it and closes the issue

KEY RULE: Neither agent "reaches across" to fix the other's code.
If the freeze is in the ViewModel (backend territory), Backend fixes it.
If it's in the Composable's LazyColumn (UI territory), UI fixes it.
```

---

### Scenario D: A new feature idea from either agent

**Example:** Backend Agent realizes they can inject sleep quality from Health Connect 
into the morning greeting message.

```
WHAT BACKEND AGENT DOES:
1. Opens Issue: "[Feature] Inject sleep quality into morning session greeting"
2. Describes the feature, what data they have, what UI change might be needed
3. Labels: `feature`, `backend`, `ui` (if UI work needed too)
4. If it's purely backend (no UI change): implements it, updates CHANGELOG, done
5. If UI work is needed: waits for UI Agent to comment agreement before starting
```

---

### The Daily Workflow (Both Agents Follow This)

```
START OF WORK SESSION:
1. Pull latest from develop
2. Check GitHub Issues — any new interface-requests or bugs assigned to me?
3. Address blockers first, then continue planned work

END OF WORK SESSION:
1. Push branch to GitHub
2. Open PR if feature is complete (or draft PR if still WIP)
3. Update CHANGELOG.md
4. Comment on any Issues you made progress on
```

---

### Error Communication Cheat Sheet

| Situation | Who acts | How |
|-----------|----------|-----|
| Need new data/StateFlow from backend | UI Agent | Open `interface-request` Issue |
| Need new string/drawable from UI | Backend Agent | Open `string-request` Issue |
| Found a bug, unsure whose code | Either | Open `bug` Issue, tag both |
| Build is broken by other agent's PR | Either | Comment on their PR immediately, tag as `blocking` |
| Merge conflict in `model/` or `interfaces/` | Both | Resolve together via PR comment thread |
| New feature needs both agents | Either | Open Issue, both must comment before work starts |
| Agent is stuck for more than 1 session | Either | Open Issue tagged `help-needed`, describe exactly what is stuck |

---

## PART 2: THE AI MODEL — FINAL DECISION

### The Winner: Gemma 3 4B (INT4 Quantized, Q4_K_M)

After comparing all currently available on-device models, Gemma 3 4B INT4 is the 
correct choice for a psychologist-grade conversational AI on Android. Here is the 
reasoning with no ambiguity.

---

### Why Gemma 3 4B and Not the Others

| Model | Params | Disk | RAM | Empathy/Convo Quality | Verdict |
|-------|--------|------|-----|----------------------|---------|
| **Gemma 3 4B INT4** | 4B | ~2.8 GB | ~4.5 GB | ⭐⭐⭐⭐⭐ Best in class for conversation | ✅ CHOSEN |
| Phi-4 Mini | 3.8B | ~2.3 GB | ~4 GB | ⭐⭐⭐⭐ Better at math/reasoning, weaker creative/emotional writing | Runner-up |
| Gemma 3 2B INT4 | 2B | ~1.5 GB | ~2.5 GB | ⭐⭐⭐ Acceptable, noticeably weaker nuance | Mid-range fallback |
| Gemma 3 1B INT4 | 1B | ~0.7 GB | ~1.5 GB | ⭐⭐ Too shallow for therapy-quality responses | Low-end only |
| TinyLlama 1.1B | 1.1B | ~0.7 GB | ~1.2 GB | ⭐ Not suitable | Rejected |

**Why Gemma 3 4B wins over Phi-4 Mini for this specific app:**

Phi-4 Mini was trained heavily on synthetic reasoning and math data. It is excellent 
for code and logic. But a psychologist app requires:
- Emotional nuance and tone variation (Gemma 3 wins)
- Longer natural conversational flow without feeling robotic (Gemma 3 wins)
- Multilingual support if the user's first language is not English (Gemma 3 wins — 
  supports 35+ languages vs Phi-4 Mini's weaker multilingual)
- 131K token context window (Gemma 3 4B) — critical for long therapy sessions

Phi-4 Mini is kept as Tier 2 (see below) for users who prefer it.

---

### Device Tier System (Auto-Selected on First Launch)

```kotlin
// Backend Agent implements this in llm/ModelTierSelector.kt

enum class ModelTier(val minRamMb: Int, val modelFile: String, val displayName: String) {
    LOW_END   (4096,  "gemma3-1b-q4.bin",  "Gemma 3 1B"),   // 4-6 GB RAM phones
    MID_RANGE (6144,  "gemma3-2b-q4.bin",  "Gemma 3 2B"),   // 6-8 GB RAM phones  
    FLAGSHIP  (8192,  "gemma3-4b-q4.bin",  "Gemma 3 4B"),   // 8+ GB RAM phones ← DEFAULT TARGET
    PREMIUM   (12288, "phi4-mini-q4.bin",  "Phi-4 Mini"),   // 12+ GB RAM phones (opt-in)
}
```

The app detects available RAM on first launch and auto-selects. The user can 
manually override in Settings → AI Preferences → Model Selection.

The target device for this project is a flagship (8+ GB RAM). Gemma 3 4B is the 
default. The user (you) will get the full quality model.

---

### Model Integration: MediaPipe LLM Inference API

Runtime: **Google MediaPipe LLM Inference API** (primary)
Why: Official Google SDK, no JNI setup, NPU acceleration on Snapdragon/Tensor chips, 
streaming token output, simple Android integration.

```kotlin
// Backend Agent — llm/MediaPipeLlmEngine.kt
dependencies {
    implementation("com.google.mediapipe:tasks-genai:0.10.22")
}

val options = LlmInference.LlmInferenceOptions.builder()
    .setModelPath("/data/local/tmp/gemma3-4b-q4.bin")
    .setMaxTokens(8192)        // Long sessions need this
    .setTemperature(0.75f)     // Slightly creative but consistent
    .setTopK(40)
    .build()
```

Fallback if MediaPipe doesn't support the device GPU: **llama.cpp Android JNI** 
(available as a pre-built .aar from the llama.cpp releases page).

---

### Speech Model (Voice Interaction)

For speech, two components:

**Speech-to-Text (STT):**
- Primary: Android built-in `SpeechRecognizer` with `EXTRA_PREFER_OFFLINE = true`
- This uses the on-device Whisper-derived model that ships with Android 13+
- No internet, no API key, no dependency — just works
- Supports push-to-talk (hold mic button) and continuous mode

**Text-to-Speech (TTS):**
- Primary: Android `TextToSpeech` with Neural voice (en-US-Neural-J or similar)
- Fallback: default device TTS engine
- Configurable speed (0.75x to 1.5x) in settings
- TTS is opt-in — user can prefer text-only mode

**Wake Word (optional, opt-in):**
- "Hey MindPal" — implemented via Picovoice Porcupine (on-device, free tier for 
  personal use, no network, works 100% offline)

---

## PART 3: DEVELOPMENT PLAN — COMPLETE WORK DIVISION

### Project Structure

```
mindpal/
├── app/src/main/java/com/mindpal/
│   ├── ui/                    ← 🎨 UI AGENT ONLY
│   │   ├── onboarding/
│   │   ├── chat/
│   │   ├── journal/
│   │   ├── exercises/
│   │   ├── insights/
│   │   └── settings/
│   ├── theme/                 ← 🎨 UI AGENT ONLY
│   ├── navigation/            ← 🎨 UI AGENT ONLY
│   ├── viewmodel/             ← ⚙️ BACKEND AGENT ONLY
│   ├── data/                  ← ⚙️ BACKEND AGENT ONLY
│   │   ├── room/
│   │   └── preferences/
│   ├── domain/                ← ⚙️ BACKEND AGENT ONLY
│   ├── llm/                   ← ⚙️ BACKEND AGENT ONLY
│   ├── security/              ← ⚙️ BACKEND AGENT ONLY
│   ├── speech/                ← ⚙️ BACKEND AGENT ONLY
│   ├── wearable/              ← ⚙️ BACKEND AGENT ONLY
│   ├── notifications/         ← ⚙️ BACKEND AGENT ONLY
│   ├── di/                    ← ⚙️ BACKEND AGENT ONLY
│   ├── model/                 ← 🤝 SHARED (read-only, Backend defines)
│   └── interfaces/            ← 🤝 SHARED (read-only, Backend defines)
├── .github/
│   └── CODEOWNERS             ← Enforces boundaries automatically
└── CHANGELOG.md
```

---

### PHASE 1 — Foundation (Weeks 1–3)
**Goal:** App opens, authenticates, loads the AI model, user can have their first chat.

#### Backend Agent — Phase 1 Tasks

| Task | Branch | Priority |
|------|--------|----------|
| Project setup: Hilt, Room, Coroutines, build.gradle | `backend/project-setup` | 🔴 P0 |
| Room DB schema: UserProfile, ChatSession, ChatMessage | `backend/room-schema-v1` | 🔴 P0 |
| SQLCipher + Android Keystore encryption | `backend/database-encryption` | 🔴 P0 |
| Biometric + PIN lock manager | `backend/security-lock` | 🔴 P0 |
| MediaPipe LLM integration (Gemma 3 4B) | `backend/llm-mediapipe` | 🔴 P0 |
| System prompt builder (therapist persona) | `backend/system-prompt` | 🔴 P0 |
| ChatViewModel + IChatViewModel interface | `backend/chat-viewmodel` | 🔴 P0 |
| Streaming token StateFlow | `backend/streaming-stateflow` | 🔴 P0 |
| Model download manager (progress tracking) | `backend/model-download` | 🟠 P1 |
| Single-user enforcement (UserProfile max 1 row) | `backend/single-user-guard` | 🟠 P1 |
| Crisis detection (pre-LLM keyword filter) | `backend/crisis-detector` | 🟠 P1 |

**Interfaces Backend must publish by end of Phase 1:**
```kotlin
interfaces/IChatViewModel.kt         — chat state, send message, streaming
interfaces/IAuthViewModel.kt         — lock state, biometric, PIN
interfaces/IModelSetupViewModel.kt   — download progress, model ready state
model/ChatUiState.kt
model/AuthUiState.kt
model/ModelSetupUiState.kt
```

#### UI Agent — Phase 1 Tasks

| Task | Branch | Depends On |
|------|--------|------------|
| Material 3 theme setup (colors, typography, shapes) | `ui/theme-setup` | Nothing |
| App icon, splash screen | `ui/branding` | Nothing |
| Bottom navigation scaffold | `ui/navigation-scaffold` | Nothing |
| WelcomeScreen + PrivacyPledgeScreen | `ui/onboarding-welcome` | Nothing |
| SetupProfileScreen (name, tone preference) | `ui/onboarding-profile` | Nothing |
| BiometricLockScreen | `ui/lock-screen` | `IAuthViewModel` |
| ModelDownloadScreen (progress bar) | `ui/model-download-screen` | `IModelSetupViewModel` |
| SessionHomeScreen (greeting, start session) | `ui/session-home` | `IChatViewModel` |
| ActiveChatScreen — basic version | `ui/chat-screen-v1` | `IChatViewModel` |

**Phase 1 Milestone:** User installs app → sets name + PIN → model downloads → opens 
chat → types a message → sees AI response streaming character by character.

---

### PHASE 2 — Voice + Mood + Journal (Weeks 4–6)
**Goal:** Full daily loop: voice chat, mood logging, journal writing.

#### Backend Agent — Phase 2 Tasks

| Task | Branch | Priority |
|------|--------|----------|
| SpeechRecognizer integration (offline STT) | `backend/speech-stt` | 🔴 P0 |
| TextToSpeech integration + speed control | `backend/speech-tts` | 🔴 P0 |
| MoodEntry Room entity + DAO | `backend/mood-db` | 🔴 P0 |
| MoodViewModel + IMoodViewModel interface | `backend/mood-viewmodel` | 🔴 P0 |
| JournalEntry Room entity + DAO + FTS | `backend/journal-db` | 🔴 P0 |
| JournalViewModel + IJournalViewModel | `backend/journal-viewmodel` | 🔴 P0 |
| Sliding context window (8-exchange limit) | `backend/context-window` | 🟠 P1 |
| AI journal analysis (pattern detection) | `backend/journal-ai-analysis` | 🟠 P1 |
| Session summary generation (end of session) | `backend/session-summary` | 🟠 P1 |
| Mood trend analytics (weekly/monthly) | `backend/mood-analytics` | 🟠 P1 |
| Wake word detection (Porcupine, opt-in) | `backend/wake-word` | 🟡 P2 |

**Interfaces Backend must publish by end of Phase 2:**
```kotlin
interfaces/IMoodViewModel.kt
interfaces/IJournalViewModel.kt
model/MoodUiState.kt
model/JournalUiState.kt
model/VoiceUiState.kt
```

#### UI Agent — Phase 2 Tasks

| Task | Branch | Depends On |
|------|--------|------------|
| Voice mic FAB with animated states | `ui/voice-mic-fab` | `IVoiceViewModel` |
| Waveform visualizer during recording | `ui/voice-waveform` | `VoiceUiState.amplitude` |
| Quick emotion chips in chat | `ui/chat-emotion-chips` | Nothing |
| Mood entry screen (emotion wheel + slider) | `ui/mood-entry` | `IMoodViewModel` |
| MoodDashboardScreen (bar chart, heatmap) | `ui/mood-dashboard` | `IMoodViewModel` |
| JournalListScreen | `ui/journal-list` | `IJournalViewModel` |
| JournalEntryScreen (rich text + voice) | `ui/journal-entry` | `IJournalViewModel` |
| SessionSummaryScreen | `ui/session-summary` | `IChatViewModel` |
| TTS play/pause button on AI messages | `ui/tts-controls` | `IVoiceViewModel` |

**Phase 2 Milestone:** User opens app → speaks their problem → AI responds with voice → 
user logs mood → writes journal entry → reviews mood trend chart.

---

### PHASE 3 — Wearables + Exercises + Intelligence (Weeks 7–9)
**Goal:** Smart watch integration, CBT exercises, AI gets contextually aware.

#### Backend Agent — Phase 3 Tasks

| Task | Branch | Priority |
|------|--------|----------|
| Health Connect integration | `backend/health-connect` | 🔴 P0 |
| Wearable data pipeline (HR, HRV, sleep, SpO2) | `backend/wearable-pipeline` | 🔴 P0 |
| Stress score calculator (HR + HRV + sleep) | `backend/stress-score` | 🔴 P0 |
| WearableViewModel + IWearableViewModel | `backend/wearable-viewmodel` | 🔴 P0 |
| Wearable context injection into system prompt | `backend/wearable-llm-context` | 🟠 P1 |
| ExerciseLog entity + DAO | `backend/exercise-db` | 🟠 P1 |
| ThoughtRecord entity + DAO | `backend/thoughtrecord-db` | 🟠 P1 |
| Daily reminder WorkManager job | `backend/reminders` | 🟠 P1 |
| Weekly AI insight generation | `backend/weekly-insights` | 🟠 P1 |
| Encrypted data export | `backend/data-export` | 🟡 P2 |
| Secure full data wipe | `backend/data-wipe` | 🟡 P2 |

**Interfaces Backend must publish by end of Phase 3:**
```kotlin
interfaces/IWearableViewModel.kt
interfaces/IExerciseViewModel.kt
interfaces/ISettingsViewModel.kt
model/WearableUiState.kt
model/ExerciseUiState.kt
```

#### UI Agent — Phase 3 Tasks

| Task | Branch | Depends On |
|------|--------|------------|
| WearableSettingsScreen (pair, toggle data types) | `ui/wearable-settings` | `IWearableViewModel` |
| WearableStatusCard (HR, stress ring in home) | `ui/wearable-status-card` | `IWearableViewModel` |
| Real-time HR indicator in chat | `ui/chat-hr-indicator` | `WearableUiState` |
| ExerciseLibraryScreen | `ui/exercise-library` | `IExerciseViewModel` |
| BreathingPlayerScreen (animated circle) | `ui/breathing-player` | Nothing |
| GroundingExerciseScreen (5-4-3-2-1) | `ui/grounding-exercise` | Nothing |
| ThoughtRecordScreen (CBT form) | `ui/thought-record` | `IExerciseViewModel` |
| ProfileScreen (streak, total sessions) | `ui/profile-screen` | `IProfileViewModel` |
| PrivacySettingsScreen | `ui/privacy-settings` | `ISettingsViewModel` |
| AIPreferencesScreen (model tier, tone, speed) | `ui/ai-preferences` | `ISettingsViewModel` |
| DataExportScreen + full wipe confirmation | `ui/data-management` | `ISettingsViewModel` |
| CrisisResourcesScreen (always accessible) | `ui/crisis-screen` | Nothing |
| Dark mode + accessibility pass | `ui/accessibility-pass` | All screens done |

**Phase 3 Milestone:** App detects elevated heart rate from watch during session, 
automatically shifts AI tone to calming mode, suggests breathing exercise.

---

### PHASE 4 — Polish & Beta (Weeks 10–12)
**Goal:** Production-quality. No crashes, smooth 60fps, full TalkBack support.

#### Both Agents

| Task | Owner |
|------|-------|
| ProGuard / R8 rules for all libraries | Backend |
| Memory profiling — LLM inference leak check | Backend |
| Battery optimization — WorkManager constraints | Backend |
| All screens tested at large font sizes | UI |
| All screens tested with TalkBack | UI |
| All screens tested in dark mode | UI |
| Animation smoothness pass (60fps on mid-range) | UI |
| Unit test coverage > 80% for all use cases | Backend |
| Compose UI tests for all interactive screens | UI |
| End-to-end test: full session flow | Both |
| CHANGELOG complete | Both |
| README with setup instructions | Both |

---

## PART 4: FULL FEATURE LIST (SINGLE-USER FOCUS)

### Identity Features (Single-User Design)
- On first launch: user enters their name. The app addresses them by name forever.
- No login, no account, no password recovery (PIN/biometric only)
- "This app belongs to [Name]" shown on lock screen
- If someone else picks up the phone, biometric lock protects everything
- No multi-user switching, no guest mode, no profiles
- Want to use on a different device? Install fresh on that device.

### AI Chat
- Streaming token output (feels like real-time thinking)
- Voice input: push-to-talk or continuous
- Voice output: AI speaks responses (opt-in)
- Emotion chips for quick mood tagging during chat
- Session timer visible in chat
- Long-press AI message: save as quote, copy
- Breathing break prompt after 15+ minutes of continuous chat
- Post-session summary generated by AI
- Crisis resources surfaced immediately on distress detection (non-dismissable)

### Mood & Journal
- Daily mood check-in (1–10 slider + emotion wheel: 8 core emotions)
- Voice journal entries (transcribed on-device)
- Text journal entries
- AI identifies patterns in journal entries (opt-in)
- Weekly mood bar chart + monthly heatmap calendar
- Mood streak counter
- AI weekly insight card ("You seem more anxious on Sunday evenings")

### CBT / DBT Exercises
- Breathing exercises: box breathing, 4-7-8, diaphragmatic (animated + haptic)
- 5-4-3-2-1 grounding exercise with guided prompts
- CBT thought record (situation → thought → emotion → evidence → balanced thought)
- Exercise history log

### Wearable Integration
- Supported: Wear OS, Samsung Galaxy Watch, Galaxy Ring, Fitbit, any Health Connect device
- Data collected: heart rate, HRV, SpO2, steps, sleep
- Stress score (1–10) derived from biometric data
- Injected into AI context: AI knows if you're stressed before you say a word
- Sleep quality affects morning session tone
- Elevated HR during session: AI shifts to calming mode automatically

### Voice & Speech
- Push-to-talk mic in chat
- Continuous listening mode (opt-in)
- Wake word "Hey MindPal" (opt-in, 100% on-device)
- TTS for AI responses with speed control
- Voice journal dictation

### Privacy & Security
- Biometric lock (fingerprint + face unlock)
- 4-digit PIN fallback
- Auto-lock after N minutes (configurable, default 2 min)
- Decoy mode: special PIN shows empty app
- AES-256 encryption for all data (Android Keystore)
- No INTERNET permission in manifest
- No analytics, no crash reporting, no Firebase
- Encrypted backup export (to local storage only)
- Full data wipe (3-pass overwrite)

---

## PART 5: GITHUB REPOSITORY SETUP CHECKLIST

```
□ Create repo: mindpal-android (private)
□ Add CODEOWNERS file to .github/
□ Protect branches: main, develop (require PR + CI passing)
□ Set up GitHub Actions: Android lint + unit tests on every PR
□ Create labels: ui, backend, interface-request, string-request, 
                 bug, feature, blocked, interface-ready, shared,
                 crisis-safety, wearable, voice, security, performance
□ Create Projects board: Backlog | In Progress | Review | Done
□ Add both agents as collaborators with write access
□ Initial commit: project skeleton with empty package structure
□ Pin the SHARED_PROJECT_RULES.md to repo README
```

---

## SUMMARY: THE SINGLE-SENTENCE RULES

**UI Agent:** *"I build everything the user sees — if it's not a screen, composable, 
theme, or resource file, I don't touch it."*

**Backend Agent:** *"I build everything the app thinks and remembers — if it's not 
ViewModel interfaces or model classes, I don't let the UI Agent touch it."*

**Both Agents:** *"When in doubt, open a GitHub Issue. Never reach across the boundary."*
