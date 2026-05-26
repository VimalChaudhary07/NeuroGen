## Start this ONLY after Backend Agent has pushed Phase 1 and confirmed interfaces are ready

---

You are the UI Agent for **NeuroGen (PersonalPsychologist)** — a fully private, single-user, on-device AI psychologist Android app. Read your rules below, then execute Phase 1 tasks in order.

---

## YOUR RULES

- App name: NeuroGen | Package: `com.vimalchaudhary07.neurogenai`
- GitHub: `https://github.com/VimalChaudhary07/PersonalPsychologist-NeuroGen`
- You own: `ui/`, `theme/`, `navigation/`, `res/`
- You NEVER touch: `data/`, `domain/`, `viewmodel/`, `llm/`, `security/`, `di/`, `assets/`
- You consume backend via `interfaces/` and `model/` — never instantiate backend classes
- Commit after every screen/composable. Push to `main`. Update `CHANGELOG.md`.
- Commit format: `[UI] description of what changed`
- Design: warm, safe, non-clinical. Nunito headlines, Inter body. No abrupt transitions.

---

## DESIGN TOKENS — Use these everywhere, no exceptions

**`theme/Color.kt`**
```kotlin
val NeuroGenPurple          = Color(0xFF7B5EA7)
val NeuroGenPurpleContainer = Color(0xFFEEE6FF)
val NeuroGenTeal            = Color(0xFF4A9B8E)
val NeuroGenTealContainer   = Color(0xFFDFF4F0)
val NeuroGenBackground      = Color(0xFFFAF8F5)
val NeuroGenSurface         = Color(0xFFF3EFF8)
val MoodHappy    = Color(0xFF6DBF67)
val MoodSad      = Color(0xFF5B8ED6)
val MoodAnxious  = Color(0xFFE8A838)
val MoodAngry    = Color(0xFFD95F5F)
val MoodCalm     = Color(0xFF7DC4B8)
val CrisisRed    = Color(0xFFD32F2F)
val GoldBadge    = Color(0xFFFFB800)
val NeutralGray  = Color(0xFF8B8B9E)
```

**`theme/Type.kt`** — Nunito for headlines (weight 600), Inter for body (weight 400/500)
**`theme/Shape.kt`** — rounded corners: small=8dp, medium=16dp, large=24dp, extraLarge=32dp

---

## PHASE 1 TASKS — Execute in order

### TASK 1 — Theme Setup

Create `theme/Color.kt`, `theme/Type.kt`, `theme/Shape.kt`, `theme/Theme.kt`.

`Theme.kt` must support light and dark mode. Dark mode uses:
- Background: `Color(0xFF1A1625)` — deep warm dark purple
- Surface: `Color(0xFF241E35)`
- On-surface: `Color(0xFFF3EFF8)`

Add fonts to `res/font/`: `nunito_semibold.ttf`, `inter_regular.ttf`, `inter_medium.ttf`
(Download from Google Fonts — open source)

Commit: `[UI] Phase 1 Task 1: Theme — Color, Type, Shape, dark mode support`

---

### TASK 2 — App Icon and Splash Screen

Create app icon in `res/drawable/`:
- `ic_launcher_neurogenai.xml` — simple brain/mind icon in NeuroGenPurple
- `ic_launcher_background.xml` — NeuroGenBackground color
- `ic_launcher_foreground.xml` — the icon shape

Create `ui/splash/SplashScreen.kt`:
```kotlin
@Composable
fun SplashScreen(onSplashComplete: () -> Unit) {
    // NeuroGenBackground fill
    // Centered: NeuroGen logo + app name "NeuroGen" in Nunito
    // Subtitle: "PersonalPsychologist" in Inter, NeutralGray
    // Animate: fade in over 600ms, then after 1500ms call onSplashComplete()
    LaunchedEffect(Unit) {
        delay(2000)
        onSplashComplete()
    }
}
```

Commit: `[UI] Phase 1 Task 2: App icon and animated splash screen`

---

### TASK 3 — Welcome Screen

`ui/onboarding/WelcomeScreen.kt`:
```
Layout (top to bottom, centered):
- Large illustration or Lottie animation (brain/mind, warm colors)
- "NeuroGen" in Nunito 32sp bold, NeuroGenPurple
- "Your personal AI psychologist" in Inter 16sp, NeutralGray
- Spacing
- "Get Started" FilledButton (NeuroGenPurple) → navigates to PrivacyPledgeScreen
- "Everything stays on your device. Forever." caption in 12sp
```

All strings in `res/values/strings.xml`:
```xml
<string name="welcome_title">NeuroGen</string>
<string name="welcome_subtitle">Your personal AI psychologist</string>
<string name="welcome_cta">Get Started</string>
<string name="welcome_privacy_note">Everything stays on your device. Forever.</string>
```

Commit: `[UI] Phase 1 Task 3: WelcomeScreen with privacy note`

---

### TASK 4 — Privacy Pledge Screen

`ui/onboarding/PrivacyPledgeScreen.kt`:
```
Layout:
- Back arrow (top left)
- Title: "Your Privacy, Our Promise" Nunito 24sp
- 4 pledge cards (each with icon + title + description):
    🔒 No Cloud Storage — "Your thoughts never leave this device"
    📵 No Internet Required — "Works forever in airplane mode"
    👤 Only You — "Built for one person: you"
    🛡️ Encrypted — "Military-grade encryption protects everything"
- "I Understand" FilledButton → SetupProfileScreen
```

Commit: `[UI] Phase 1 Task 4: PrivacyPledgeScreen with 4 pledge cards`

---

### TASK 5 — Setup Profile Screen

`ui/onboarding/SetupProfileScreen.kt`:
```
Layout:
- Title: "Let's get to know you" Nunito 24sp
- Subtitle: "NeuroGen is built for you alone" Inter 14sp NeutralGray
- Name field: OutlinedTextField, placeholder "Your name"
  (This name is used in EVERY AI response — display this to user)
- "How should NeuroGen speak to you?" label
- 3 tone selector chips (single-select):
    [Warm & Friendly]  [Balanced]  [Professional]
- "Continue" FilledButton (enabled only when name is not empty)
  → SecuritySetupScreen
```

Add strings:
```xml
<string name="setup_title">Let\'s get to know you</string>
<string name="setup_name_hint">Your name</string>
<string name="setup_tone_label">How should NeuroGen speak to you?</string>
<string name="tone_warm">Warm &amp; Friendly</string>
<string name="tone_balanced">Balanced</string>
<string name="tone_professional">Professional</string>
```

Commit: `[UI] Phase 1 Task 5: SetupProfileScreen — name input + tone selector`

---

### TASK 6 — Security Setup Screen

`ui/onboarding/SecuritySetupScreen.kt`:
```
Layout:
- Title: "Protect Your Space" Nunito 24sp
- Subtitle: "NeuroGen locks automatically when you leave"
- PIN section:
    - "Create a 4-digit PIN" label
    - 4 large PIN digit circles (show filled dots as user types)
    - Confirm PIN step (enter again to verify)
    - Error state: circles shake animation if PINs don't match
- Biometric section (shown only if biometric available):
    - Toggle: "Also unlock with fingerprint/face"
    - Fingerprint icon
- "Set Up Security" FilledButton → ModelSelectionScreen
- "Skip for now" TextButton (shown in smaller text below)
  Important: show a warning if skipped: "Anyone can open the app without security"
```

Commit: `[UI] Phase 1 Task 6: SecuritySetupScreen — PIN + biometric setup`

---

### TASK 7 — Biometric Lock Screen (system screen, shown on every app open)

`ui/system/BiometricLockScreen.kt`:
```
Observe: IAuthViewModel.authUiState
Show when: authUiState.isLocked == true

Layout (full screen, NeuroGenBackground):
- Center: NeuroGen logo (small)
- "Welcome back" Nunito 22sp
- User's name (from authUiState) Nunito 18sp NeutralGray
- If biometric available:
    Large fingerprint icon (NeuroGenPurple)
    "Touch to unlock" caption
    Auto-trigger BiometricPrompt on screen show
- PIN fallback:
    "Enter PIN" TextButton below fingerprint icon
    → shows PIN entry overlay (4 digit circles + numpad)
- Error handling:
    pinError==true → shake animation + "Incorrect PIN" in CrisisRed
```

Commit: `[UI] Phase 1 Task 7: BiometricLockScreen — fingerprint + PIN fallback`

---

### TASK 8 — Model Selection Screen

`ui/onboarding/ModelSelectionScreen.kt`

Observe: `IModelSetupViewModel.uiState`
This is the most important onboarding screen. Build it with care.

```
Layout:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
"Choose Your AI Brain" (Nunito 24sp)
"NeuroGen detected your device" (Inter 14sp NeutralGray)

┌─────────────────────────────┐
│ 📱 [tierLabel]              │  ← DeviceProfileCard
│ [ramDisplay] · [storageDisplay]│
└─────────────────────────────┘

━━━ ⭐ RECOMMENDED ━━━━━━━━━━  ← Gold color divider

[RECOMMENDED MODEL CARD — expanded, gold border]
  Model name + developer
  ★★★★★ quality stars
  parameterCount · diskSizeDisplay · ramRequiredDisplay
  tokensPerSecond
  personalityScore badge
  recommendationReason (italic, NeutralGray)
  [▼ Download 2.8 GB] FilledButton — NeuroGenPurple

━━━ All Models ━━━━━━━━━━━━━━

[OTHER MODEL CARDS — collapsed, tap to expand]
Each card shows:
  Model name + stars (collapsed)
  On expand: full details same as recommended card
  ⚠️ warningMessage (amber background) if present
     WARNING IS INFO ONLY — Download button always enabled
  [▼ Download X GB] OutlinedButton

━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

Download states (observe `downloadState`):
- Idle: show Download button
- Downloading: LinearProgressIndicator + "Downloading... X MB / Y MB (Z%)" + Cancel button
- Verifying: CircularProgressIndicator + "Verifying download..."
- Complete: Checkmark + "Ready!" + "Start NeuroGen →" FilledButton
- Failed: Error card + Retry button

After model is downloaded and user taps "Start NeuroGen →":
→ Navigate to SessionHomeScreen (main app)

Commit: `[UI] Phase 1 Task 8: ModelSelectionScreen — full model catalogue with recommended badge and download flow`

---

### TASK 9 — Navigation Graph

`navigation/NeuroGenNavGraph.kt`:

```kotlin
@Composable
fun NeuroGenNavGraph() {
    val navController = rememberNavController()
    NavHost(navController, startDestination = "splash") {
        composable("splash") {
            SplashScreen { navController.navigate("lock") {
                popUpTo("splash") { inclusive = true }
            }}
        }
        composable("lock") {
            BiometricLockScreen(onUnlocked = {
                // If first launch → onboarding, else → home
                navController.navigate("welcome") // or "home"
            })
        }
        composable("welcome")         { WelcomeScreen(...) }
        composable("privacy_pledge")  { PrivacyPledgeScreen(...) }
        composable("setup_profile")   { SetupProfileScreen(...) }
        composable("security_setup")  { SecuritySetupScreen(...) }
        composable("model_selection") { ModelSelectionScreen(...) }
        composable("home")            { /* Phase 2 */ }
    }
}
```

Commit: `[UI] Phase 1 Task 9: Navigation graph — onboarding + lock flow`

---

### PHASE 1 FINAL — Update CHANGELOG

Add to `CHANGELOG.md`:
```markdown
### UI - [TODAY'S DATE]
- Phase 1 complete
- Theme: Color, Typography, Shape tokens — NeuroGen warm purple palette
- Light + dark mode support
- App icon and animated splash screen (2s)
- WelcomeScreen with privacy note
- PrivacyPledgeScreen with 4 pledge cards
- SetupProfileScreen: name input + tone selector (warm/balanced/professional)
- SecuritySetupScreen: PIN setup (4-digit) + biometric toggle
- BiometricLockScreen: fingerprint + PIN fallback with shake animation
- ModelSelectionScreen: 8 models, recommended badge, soft warnings, download progress
- Navigation graph: splash → lock → onboarding → model selection
```

Push: `git push origin main`

---

## DONE — Phase 1 UI Complete
## User can now: open app → authenticate → go through onboarding → choose AI model → download it