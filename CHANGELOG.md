# NeuroGen Changelog
## PersonalPsychologist — NeuroGen | @VimalChaudhary07

Both agents update this file on every push to develop.

---

## [Unreleased]

### UI - 2026-05-24
- [Theme] Integrated curated HSL color tokens (NeutralGray), exact rounded corner tokens, and offline-first local Nunito/Inter font families.
- [Splash] Implemented `SplashScreen` with dynamic 600ms logo fade-in, 2000ms delay transition, and custom vector launcher assets.
- [Welcome] Created modern `WelcomeScreen` using Nunito 32sp headline, supportive subhead, and gradient background overlays.
- [PrivacyPledge] Built comprehensive `PrivacyPledgeScreen` detailing 4 local-first data/privacy cards with full back-navigation support.
- [SetupProfile] Designed interactive `SetupProfileScreen` prompting user for name and single-select conversational tone chips (Warm, Balanced, Professional).
- [SecuritySetup] Developed `SecuritySetupScreen` containing a custom 4-digit PIN pad with input dot indicators, shake anim error feedback, biometric toggles, and safety warnings.
- [BiometricLock] Built fallback `BiometricLockScreen` locking UI when `authUiState.isLocked == true`, greeting user by name, and auto-invoking biometrics.
- [ModelSelection] Developed `ModelSelectionScreen` displaying DeviceProfile, auto-expanding recommended gold badge card, collapsible list, and live download progression bars.
- [Navigation] Structured `NeuroGenNavGraph` orchestrating transitions between all Phase 1 onboarding and security screens.
- [Fix] Fixed compiler imports and missing reference paths in `ModelSelectionScreen`, `SecuritySetupScreen`, and `BiometricLockScreen`.

### Backend
<!-- Backend Agent adds entries here -->

### Backend - 2026-05-24
- [LLM] MediaPipeLlmEngine: streaming token generation via callbackFlow.
- [Crisis] CrisisDetector: 16 keyword patterns run before every LLM call.
- [Crisis] CrisisResponseProvider: hardcoded India + international helplines.
- [LLM] PromptBuilder: 8-exchange sliding window with system prompt injection.
- [Repository] ChatRepository: encrypted DB + LLM bridge.
- [Chat] ChatViewModel: crisis check, user message persistence, prompt build, LLM stream, response save, session timer, breathing break.
- [Speech] SpeechToTextEngine: offline STT with EXTRA_PREFER_OFFLINE=true.
- [Speech] TextToSpeechEngine: on-device TTS with configurable speed.
- [LLM] ModelDownloadManager: streaming download with MB progress and state Flow.
- [ModelSetup] ModelSetupViewModel: download, activation, delete, and downloaded-state wiring.
- [Interface] Published VoiceUiState for UI voice waveform and transcript binding.

### Backend - 2026-05-24
- Phase 1 complete
- [Build] Hilt, Room, SQLCipher, Coroutines, MediaPipe, Health Connect, DataStore, Security Crypto, and Biometric dependencies.
- [Database] Room schema: UserProfile, ChatSession, ChatMessage, MoodEntry, JournalEntry, WearableSnapshot.
- [Security] SQLCipher + Keystore AES-256 encryption.
- [Security] AppLockManager: biometric + PIN authentication.
- [LLM] ModelCatalogue: 8 models across 4 tiers (Lite to Flagship).
- [LLM] ModelRecommendationEngine: device RAM detection + soft warnings.
- [Interface] Published IModelSetupViewModel, IChatViewModel, IAuthViewModel.
- [Interface] Published ModelSetupUiState, ChatUiState, AuthUiState.
- [LLM] system_prompt.txt in assets.

### Backend - 2026-05-24
- [Build] Added Hilt, Room, SQLCipher, Coroutines, MediaPipe GenAI, Health Connect, and Biometric dependencies.
- [Database] Added Room schema v1 for UserProfile, ChatSession, ChatMessage, and MoodEntry.
- [Security] Added Android Keystore-backed SQLCipher passphrase management and BiometricLockManager.
- [LLM] Added full 8-model catalogue and device recommendation engine.
- [Interface] Published IModelSetupViewModel, IChatViewModel, IAuthViewModel, and shared UiState contracts.

---

## Entry Format

### UI - YYYY-MM-DD
- [Screen] What was added/changed/fixed
- Example: [ModelSelectionScreen] Added recommended badge with gold border for top model
- Example: [ActiveChatScreen] Streaming token animation now shows characters live
- Example: [Fix] Breathing circle clipping on 360dp screens

### Backend - YYYY-MM-DD
- [Component] What was added/changed/fixed
- Example: [LLM] Full 8-model catalogue with RAM/storage metadata
- Example: [Interface] Published IModelSetupViewModel — UI Agent unblocked
- Example: [Security] SQLCipher + Keystore AES-256 key derivation complete
