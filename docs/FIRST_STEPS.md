# NeuroGen — First Steps Checklist
## Do this before giving rules to either agent

---

## STEP 1 — Create GitHub Repository

```
URL: github.com/VimalChaudhary07
New Repository:
  Name:       PersonalPsychologist-NeuroGen
  Visibility: Private
  Init with:  README ✅
  .gitignore: Android ✅
  Click: Create repository
```

---

## STEP 2 — Create develop Branch + Set as Default

```bash
git clone https://github.com/VimalChaudhary07/PersonalPsychologist-NeuroGen
cd PersonalPsychologist-NeuroGen
git checkout -b develop
git push origin develop
```

GitHub → Settings → Branches → Default branch → change to `develop`

---

## STEP 3 — Protect Both Branches

GitHub → Settings → Branches → Add branch ruleset

For BOTH `main` and `develop`:
- Require pull request ✅
- Require status checks to pass ✅ (add "Lint + Unit Tests" after CI is set up)
- Do not allow force pushes ✅

---

## STEP 4 — Create GitHub Labels

Delete all default labels. Create:

| Name | Color | Purpose |
|------|-------|---------|
| `ui` | #0075CA | UI Agent task |
| `backend` | #2ECC40 | Backend Agent task |
| `interface-request` | #FF851B | UI needs interface from Backend |
| `string-request` | #7FDBFF | Backend needs string from UI |
| `interface-ready` | #01FF70 | Backend published the interface |
| `blocked` | #E74C3C | Cannot proceed |
| `bug` | #D93F0B | Something broken |
| `feature` | #BFD4F2 | New feature |
| `shared` | #F0E68C | Affects model/ or interfaces/ |
| `crisis-safety` | #B60205 | Crisis detection — highest priority |
| `wearable` | #C5DEF5 | Health Connect / Watch |
| `voice` | #E4E669 | STT / TTS |
| `security` | #5319E7 | Encryption / auth |
| `help-needed` | #FBCA04 | Agent is stuck |

---

## STEP 5 — Copy Android Studio Project Into Repo

Copy your existing Android Studio project files into the cloned repo folder.
Then create the package structure:

```
app/src/main/java/com/vimalchaudhary07/neurogenai/
├── ui/
│   ├── onboarding/
│   ├── chat/
│   ├── journal/
│   ├── exercises/
│   ├── insights/
│   └── settings/
├── theme/
├── navigation/
├── viewmodel/
├── data/room/dao/ & data/room/entity/ & data/preferences/
├── domain/
├── repository/
├── llm/
├── security/
├── speech/
├── wearable/
├── notifications/
├── di/
├── util/
├── model/          ← SHARED
└── interfaces/     ← SHARED
```

Also create: `app/src/main/assets/` (for system_prompt.txt)

---

## STEP 6 — Add All Docs to Repo

```
PersonalPsychologist-NeuroGen/
├── .github/
│   ├── CODEOWNERS                 ← from this package
│   └── workflows/ci.yml           ← from this package
├── docs/
│   ├── BACKEND_AGENT_RULES.md    ← Backend Agent system prompt
│   ├── UI_AGENT_RULES.md         ← UI Agent system prompt
│   ├── SHARED_PROJECT_RULES.md
│   ├── MASTER_DEVELOPMENT_PLAN.md
│   ├── MCP_SERVERS_SETUP.md
│   └── FIRST_STEPS.md            ← this file
├── CHANGELOG.md
└── README.md
```

Commit:
```bash
git add .
git commit -m "[INIT] NeuroGen project scaffold with agent rules and docs"
git push origin develop
```

---

## STEP 7 — Set Up MCP Servers

Follow MCP_SERVERS_SETUP.md. Required servers:
1. GitHub MCP (version control for both agents)
2. JetBrains/Android Studio MCP (read project, get errors)
3. Android Device MCP (test on emulator via ADB)
4. Android Source Explorer MCP (correct Jetpack APIs)
5. Filesystem MCP (read/write project files)

---

## STEP 8 — Start Backend Agent FIRST

Give Backend Agent:
- Full contents of `BACKEND_AGENT_RULES.md` as system prompt
- Access to GitHub, Filesystem, Android Studio MCP servers

Backend Agent's FIRST tasks in order:
```
1. build.gradle setup (Hilt, Room, SQLCipher, Coroutines, MediaPipe, Health Connect)
2. Room DB schema (UserProfile, ChatSession, ChatMessage, MoodEntry)
3. SQLCipher + Android Keystore encryption
4. BiometricLockManager
5. ModelCatalogue.kt with all 8 models
6. ModelRecommendationEngine.kt
7. Publish IModelSetupViewModel + ModelSetupUiState → comment on GitHub
8. Publish IChatViewModel + ChatUiState → comment on GitHub
9. Publish IAuthViewModel + AuthUiState → comment on GitHub
```

When Backend Agent comments "Interfaces ready" on GitHub → start UI Agent.

---

## STEP 9 — Start UI Agent (After Backend Has Published Interfaces)

Give UI Agent:
- Full contents of `UI_AGENT_RULES.md` as system prompt
- Access to GitHub, Filesystem, Android Device MCP servers

UI Agent's first tasks:
```
No-dependency tasks (start immediately):
1. theme/ setup (Color.kt, Type.kt, Shape.kt with NeuroGen tokens)
2. App icon and splash screen
3. WelcomeScreen, PrivacyPledgeScreen, SetupProfileScreen

Needs backend interfaces:
4. ModelSelectionScreen (needs IModelSetupViewModel)
5. BiometricLockScreen (needs IAuthViewModel)
6. SessionHomeScreen (needs IChatViewModel)
7. ActiveChatScreen (needs IChatViewModel)
```

---

## STEP 10 — Daily Agent Routine

At the start of each session, remind your agent:
```
"Before starting:
1. git pull origin develop
2. Check GitHub Issues — any interface-requests or bugs assigned to you?
3. Address blockers first
At the end of your session:
4. git push your branch
5. Update CHANGELOG.md
6. Open PR if feature is complete"
```

---

## PROJECT SUMMARY

| Item | Value |
|------|-------|
| App name | NeuroGen |
| Full name | PersonalPsychologist — NeuroGen |
| Package | com.vimalchaudhary07.neurogenai |
| GitHub | github.com/VimalChaudhary07/PersonalPsychologist-NeuroGen |
| Owner | @VimalChaudhary07 |
| Default model | Gemma 3 4B INT4 (on 8GB+ RAM) |
| AI runtime | MediaPipe LLM Inference API |
| Min SDK | API 26 (Android 8.0) |
| Target SDK | API 35 |
